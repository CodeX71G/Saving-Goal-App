package com.practice.goaltracker.data.repository

import com.practice.goaltracker.domain.Entry
import com.practice.goaltracker.domain.Goal
import com.practice.goaltracker.domain.GoalDraft
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * The only door to goal data. Screens and ViewModels use this and never touch Room directly,
 * so a later backup feature can sit beside it without changing any screen.
 */
interface GoalRepository {

    /** Goals still being saved for, nearest deadline first. */
    fun observeActiveGoals(): Flow<List<Goal>>

    /** Goals that reached their target, most recently completed first. */
    fun observeCompletedGoals(): Flow<List<Goal>>

    /** Goals the user archived. */
    fun observeArchivedGoals(): Flow<List<Goal>>

    suspend fun setPinned(id: String, pinned: Boolean)

    suspend fun setArchived(id: String, archived: Boolean)

    /** Every goal that is not deleted, active and completed. */
    fun observeAllGoals(): Flow<List<Goal>>

    /** One goal, or null once it is deleted. */
    fun observeGoal(id: String): Flow<Goal?>

    /** History of one goal, newest first. */
    fun observeEntries(goalId: String): Flow<List<Entry>>

    /** Entries of all goals between two dates, inclusive. */
    fun observeEntriesBetween(from: LocalDate, to: LocalDate): Flow<List<Entry>>

    /** Saves a new goal and returns its id. */
    suspend fun createGoal(draft: GoalDraft): String

    /**
     * Changes a goal's name, target, dates or tint.
     * Returns true when the new target makes the goal complete just now.
     */
    suspend fun updateGoal(id: String, draft: GoalDraft): Boolean

    /** Saves the order of the Goals list: [orderedIds] first to last. */
    suspend fun reorderGoals(orderedIds: List<String>)

    /** Soft delete. [restoreGoal] undoes it. */
    suspend fun deleteGoal(id: String)

    suspend fun restoreGoal(id: String)

    /**
     * Adds a deposit (positive) or withdrawal (negative).
     * The result says if this entry made the goal reach its target just now.
     */
    suspend fun addEntry(goalId: String, amountMinor: Long, date: LocalDate, note: String?): AddEntryResult

    /** Soft delete. [restoreEntry] undoes it. */
    /** Changes the amount (signed) and note of an entry. */
    suspend fun updateEntry(id: String, amountMinor: Long, note: String?)

    suspend fun deleteEntry(id: String)

    suspend fun restoreEntry(id: String)
}

data class AddEntryResult(
    val entryId: String,
    /** True only on the entry that moved the goal to Completed; the Done screen shows then. */
    val justCompleted: Boolean,
)
