package com.practice.goaltracker.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * One savings goal (one jar).
 *
 * - [id] is a UUID string so a goal keeps the same id after a backup restore on another phone.
 * - Money is a [Long] in minor units (cents), never a Double.
 * - [jarTint] holds the name of a `JarTintKey` (Sage, Sand, Sky, Blush). It is kept as text so the
 *   data layer does not depend on the UI theme.
 * - [completedAt], [createdAt] and [updatedAt] are epoch milliseconds.
 * - [deleted] is a soft delete: Undo is one update, and a backup can carry the deletion.
 * - The saved amount is not stored here. It is the sum of this goal's entries.
 */
@Entity(
    tableName = "goals",
    indices = [Index(value = ["deleted", "completedAt"])],
)
data class GoalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val targetMinor: Long,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val jarTint: String,
    val completedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
    @ColumnInfo(defaultValue = "0") val deleted: Boolean = false,
    /** Why the user keeps this goal (optional). */
    val note: String? = null,
    /** Position in the Goals list: lower comes first. New goals get the lowest value, so they sit on top. */
    @ColumnInfo(defaultValue = "0") val sortOrder: Long = 0L,
    /** Pinned goals stay on top of the list. */
    @ColumnInfo(defaultValue = "0") val pinned: Boolean = false,
    /** Archived goals leave the main list and show under the Archived tab. */
    @ColumnInfo(defaultValue = "0") val archived: Boolean = false,
    /**
     * True when the goal has no deadline. [endDate] stays non-null in the table (it holds the start
     * date then), so no table rebuild is needed.
     */
    @ColumnInfo(defaultValue = "0") val noDeadline: Boolean = false,
)
