package com.practice.goaltracker.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface EntryDao {

    /** History of one goal, newest first. */
    @Query(
        """
        SELECT * FROM entries
        WHERE goalId = :goalId AND deleted = 0
        ORDER BY date DESC, createdAt DESC
        """
    )
    fun observeForGoal(goalId: String): Flow<List<EntryEntity>>

    /** Entries of goals that are not deleted, between two dates inclusive (Insights, Calendar). */
    @Query(
        """
        SELECT e.* FROM entries e
        INNER JOIN goals g ON g.id = e.goalId
        WHERE e.deleted = 0 AND g.deleted = 0 AND e.date BETWEEN :from AND :to
        ORDER BY e.date ASC, e.createdAt ASC
        """
    )
    fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<EntryEntity>>

    /** Saved amount of every goal that has at least one entry. */
    @Query(
        """
        SELECT goalId, SUM(amountMinor) AS savedMinor FROM entries
        WHERE deleted = 0
        GROUP BY goalId
        """
    )
    fun observeSavedPerGoal(): Flow<List<GoalSaved>>

    /** Saved amount of one goal, 0 when it has no entries. */
    @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM entries WHERE goalId = :goalId AND deleted = 0")
    fun observeSaved(goalId: String): Flow<Long>

    @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM entries WHERE goalId = :goalId AND deleted = 0")
    suspend fun getSaved(goalId: String): Long

    @Query("SELECT * FROM entries WHERE id = :id")
    suspend fun getById(id: String): EntryEntity?

    @Upsert
    suspend fun upsert(entry: EntryEntity)

    @Query("UPDATE entries SET deleted = :deleted, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setDeleted(id: String, deleted: Boolean, updatedAt: Long)

    /** Every row, deleted ones too. Used later by backup. */
    @Query("SELECT * FROM entries")
    suspend fun getAllIncludingDeleted(): List<EntryEntity>
}
