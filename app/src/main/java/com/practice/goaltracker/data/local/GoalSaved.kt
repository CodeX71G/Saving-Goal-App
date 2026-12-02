package com.practice.goaltracker.data.local

/** Saved amount of one goal: the sum of its non-deleted entries, in minor units. */
data class GoalSaved(
    val goalId: String,
    val savedMinor: Long,
)
