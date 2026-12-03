package com.practice.goaltracker.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {

    /** Goals still being saved for, nearest deadline first. */
    @Query(
        """
        SELECT * FROM goals
        WHERE deleted = 0 AND completedAt IS NULL AND archived = 0
        ORDER BY pinned DESC, sortOrder ASC, endDate ASC, createdAt ASC
        """
    )
    fun observeActive(): Flow<List<GoalEntity>>

    /** Goals that reached their target, most recently completed first. */
    @Query(
        """
        SELECT * FROM goals
        WHERE deleted = 0 AND completedAt IS NOT NULL AND archived = 0
        ORDER BY completedAt DESC
        """
    )
    fun observeCompleted(): Flow<List<GoalEntity>>

    /** Goals the user archived, newest change first. */
    @Query("SELECT * FROM goals WHERE deleted = 0 AND archived = 1 ORDER BY updatedAt DESC")
    fun observeArchived(): Flow<List<GoalEntity>>

    @Query("UPDATE goals SET pinned = :pinned, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean, updatedAt: Long)

    @Query("UPDATE goals SET archived = :archived, pinned = 0, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean, updatedAt: Long)

    /** Every goal that is not deleted (for Insights and Calendar). */
    @Query("SELECT * FROM goals WHERE deleted = 0 ORDER BY endDate ASC")
    fun observeAll(): Flow<List<GoalEntity>>

    /** One goal, or null if it does not exist or is deleted. */
    @Query("SELECT * FROM goals WHERE id = :id AND deleted = 0")
    fun observeById(id: String): Flow<GoalEntity?>

    /** One goal by id, including a soft-deleted one (needed for Undo). */
    @Query("SELECT * FROM goals WHERE id = :id")
    suspend fun getById(id: String): GoalEntity?

    /** Insert a new goal or replace the one with the same id. */
    @Upsert
    suspend fun upsert(goal: GoalEntity)

    @Query("UPDATE goals SET deleted = :deleted, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setDeleted(id: String, deleted: Boolean, updatedAt: Long)

    @Query("UPDATE goals SET completedAt = :completedAt, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setCompletedAt(id: String, completedAt: Long?, updatedAt: Long)

    /** Lowest list position in use, or null with no goals. A new goal goes one below it. */
    @Query("SELECT MIN(sortOrder) FROM goals")
    suspend fun minSortOrder(): Long?

    @Query("UPDATE goals SET sortOrder = :sortOrder, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setSortOrder(id: String, sortOrder: Long, updatedAt: Long)

    /** Every row, deleted ones too. Used later by backup. */
    @Query("SELECT * FROM goals")
    suspend fun getAllIncludingDeleted(): List<GoalEntity>
}
