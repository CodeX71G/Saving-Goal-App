package com.practice.goaltracker.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * One money movement for a goal.
 *
 * [amountMinor] is positive for a deposit and negative for a withdrawal, in minor units.
 * [createdAt] and [updatedAt] are epoch milliseconds. [deleted] is a soft delete.
 */
@Entity(
    tableName = "entries",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("goalId"), Index("date")],
)
data class EntryEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    val amountMinor: Long,
    val date: LocalDate,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    @ColumnInfo(defaultValue = "0") val deleted: Boolean = false,
)
