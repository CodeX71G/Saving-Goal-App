package com.practice.goaltracker.data.repository

import androidx.room.withTransaction
import com.practice.goaltracker.data.local.EntryDao
import com.practice.goaltracker.data.local.EntryEntity
import com.practice.goaltracker.data.local.GoalDao
import com.practice.goaltracker.data.local.GoalDatabase
import com.practice.goaltracker.data.local.GoalEntity
import com.practice.goaltracker.data.local.GoalSaved
import com.practice.goaltracker.domain.Entry
import com.practice.goaltracker.domain.Goal
import com.practice.goaltracker.domain.GoalDraft
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID

/**
 * [GoalRepository] backed by Room.
 *
 * Every write sets `updatedAt`, so a later backup can tell which copy of a row is newer.
 * A goal is marked complete (or reopened) inside the same transaction as the write that
 * changed its saved amount or target, so the two can never disagree.
 */
class RoomGoalRepository(
    private val database: GoalDatabase,
    private val now: () -> Long = System::currentTimeMillis,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) : GoalRepository {

    private val goalDao: GoalDao = database.goalDao()
    private val entryDao: EntryDao = database.entryDao()

    override fun observeActiveGoals(): Flow<List<Goal>> = goalDao.observeActive().withSaved()

    override fun observeCompletedGoals(): Flow<List<Goal>> = goalDao.observeCompleted().withSaved()

    override fun observeArchivedGoals(): Flow<List<Goal>> = goalDao.observeArchived().withSaved()

    override suspend fun setPinned(id: String, pinned: Boolean) = goalDao.setPinned(id, pinned, now())

    override suspend fun setArchived(id: String, archived: Boolean) = goalDao.setArchived(id, archived, now())

    override fun observeAllGoals(): Flow<List<Goal>> = goalDao.observeAll().withSaved()

    override fun observeGoal(id: String): Flow<Goal?> =
        combine(goalDao.observeById(id), entryDao.observeSaved(id)) { goal, saved ->
            goal?.toGoal(saved)
        }

    override fun observeEntries(goalId: String): Flow<List<Entry>> =
        entryDao.observeForGoal(goalId).map { list -> list.map { it.toEntry() } }

    override fun observeEntriesBetween(from: LocalDate, to: LocalDate): Flow<List<Entry>> =
        entryDao.observeBetween(from, to).map { list -> list.map { it.toEntry() } }

    override suspend fun createGoal(draft: GoalDraft): String {
        draft.check()
        val time = now()
        val id = newId()
        goalDao.upsert(
            GoalEntity(
                id = id,
                name = draft.name.trim(),
                targetMinor = draft.targetMinor,
                startDate = draft.startDate,
                endDate = draft.endDate ?: draft.startDate,
                noDeadline = draft.endDate == null,
                jarTint = draft.jarTint,
                createdAt = time,
                updatedAt = time,
                note = draft.note?.trim()?.takeIf { it.isNotEmpty() },
                // One below the lowest, so a new goal sits on top of the list.
                sortOrder = (goalDao.minSortOrder() ?: 0L) - 1L,
            )
        )
        return id
    }

    override suspend fun updateGoal(id: String, draft: GoalDraft): Boolean {
        draft.check()
        return database.withTransaction {
            val current = goalDao.getById(id) ?: return@withTransaction false
            val time = now()
            goalDao.upsert(
                current.copy(
                    name = draft.name.trim(),
                    targetMinor = draft.targetMinor,
                    startDate = draft.startDate,
                    endDate = draft.endDate ?: draft.startDate,
                    noDeadline = draft.endDate == null,
                    jarTint = draft.jarTint,
                    note = draft.note?.trim()?.takeIf { it.isNotEmpty() },
                    updatedAt = time,
                )
            )
            syncCompletion(id, time)
        }
    }

    override suspend fun reorderGoals(orderedIds: List<String>) {
        database.withTransaction {
            val time = now()
            orderedIds.forEachIndexed { index, id -> goalDao.setSortOrder(id, index.toLong(), time) }
        }
    }

    override suspend fun deleteGoal(id: String) = goalDao.setDeleted(id, deleted = true, updatedAt = now())

    override suspend fun restoreGoal(id: String) = goalDao.setDeleted(id, deleted = false, updatedAt = now())

    override suspend fun addEntry(
        goalId: String,
        amountMinor: Long,
        date: LocalDate,
        note: String?,
    ): AddEntryResult {
        require(amountMinor != 0L) { "Amount must not be zero" }
        return database.withTransaction {
            val time = now()
            val id = newId()
            entryDao.upsert(
                EntryEntity(
                    id = id,
                    goalId = goalId,
                    amountMinor = amountMinor,
                    date = date,
                    note = note?.trim()?.takeIf { it.isNotEmpty() },
                    createdAt = time,
                    updatedAt = time,
                )
            )
            AddEntryResult(entryId = id, justCompleted = syncCompletion(goalId, time))
        }
    }

    override suspend fun updateEntry(id: String, amountMinor: Long, note: String?) {
        require(amountMinor != 0L) { "Amount must not be zero" }
        database.withTransaction {
            val entry = entryDao.getById(id) ?: return@withTransaction
            val time = now()
            entryDao.upsert(
                entry.copy(
                    amountMinor = amountMinor,
                    note = note?.trim()?.takeIf { it.isNotEmpty() },
                    updatedAt = time,
                ),
            )
            syncCompletion(entry.goalId, time)
        }
    }

    override suspend fun deleteEntry(id: String) = setEntryDeleted(id, deleted = true)

    override suspend fun restoreEntry(id: String) = setEntryDeleted(id, deleted = false)

    private suspend fun setEntryDeleted(id: String, deleted: Boolean) {
        database.withTransaction {
            val entry = entryDao.getById(id) ?: return@withTransaction
            val time = now()
            entryDao.setDeleted(id, deleted, time)
            syncCompletion(entry.goalId, time)
        }
    }

    /**
     * Marks the goal complete when saved reaches the target, or reopens it when a withdrawal or a
     * higher target takes it back below. Returns true only when it became complete in this call.
     */
    private suspend fun syncCompletion(goalId: String, time: Long): Boolean {
        val goal = goalDao.getById(goalId) ?: return false
        val reached = entryDao.getSaved(goalId) >= goal.targetMinor
        return when {
            reached && goal.completedAt == null -> {
                goalDao.setCompletedAt(goalId, completedAt = time, updatedAt = time)
                true
            }
            !reached && goal.completedAt != null -> {
                goalDao.setCompletedAt(goalId, completedAt = null, updatedAt = time)
                false
            }
            else -> false
        }
    }

    private fun Flow<List<GoalEntity>>.withSaved(): Flow<List<Goal>> =
        combine(this, entryDao.observeSavedPerGoal()) { goals, saved ->
            val byGoal = saved.associate(GoalSaved::toPair)
            goals.map { it.toGoal(byGoal[it.id] ?: 0L) }
        }
}

private fun GoalDraft.check() {
    require(name.isNotBlank()) { "Name must not be blank" }
    require(targetMinor > 0) { "Target must be above zero" }
    require(endDate == null || !endDate.isBefore(startDate)) { "End date must not be before start date" }
}

private fun GoalSaved.toPair(): Pair<String, Long> = goalId to savedMinor

private fun GoalEntity.toGoal(savedMinor: Long) = Goal(
    id = id,
    name = name,
    targetMinor = targetMinor,
    savedMinor = savedMinor,
    startDate = startDate,
    endDate = if (noDeadline) null else endDate,
    jarTint = jarTint,
    completedAt = completedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
    note = note,
    pinned = pinned,
    archived = archived,
)

private fun EntryEntity.toEntry() = Entry(
    id = id,
    goalId = goalId,
    amountMinor = amountMinor,
    date = date,
    note = note,
    createdAt = createdAt,
)
