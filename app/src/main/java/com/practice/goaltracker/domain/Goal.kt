package com.practice.goaltracker.domain

import java.time.LocalDate

/**
 * A goal as the screens see it. Pure Kotlin, no Room or Android types.
 *
 * Money is in minor units (cents). [savedMinor] is the sum of the goal's entries, filled in by
 * the repository, never stored. [jarTint] is the name of a `JarTintKey` (Sage, Sand, Sky, Blush).
 */
data class Goal(
    val id: String,
    val name: String,
    val targetMinor: Long,
    val savedMinor: Long,
    val startDate: LocalDate,
    /** Null means no deadline: the goal is only an amount, saved at the user's own pace. */
    val endDate: LocalDate?,
    val jarTint: String,
    val completedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val note: String? = null,
    val pinned: Boolean = false,
    val archived: Boolean = false,
) {
    val isCompleted: Boolean get() = completedAt != null
}

/** One deposit (positive [amountMinor]) or withdrawal (negative) of a goal. */
data class Entry(
    val id: String,
    val goalId: String,
    val amountMinor: Long,
    val date: LocalDate,
    val note: String?,
    val createdAt: Long,
)

/** What the user types when creating or editing a goal. */
data class GoalDraft(
    val name: String,
    val targetMinor: Long,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val jarTint: String,
    val note: String? = null,
)
