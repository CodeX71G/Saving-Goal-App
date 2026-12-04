package com.practice.goaltracker.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Behind / On track / Ahead, compared with the straight line from start to end. */
enum class GoalStatus { Behind, OnTrack, Ahead }

/**
 * All the numbers a screen needs for one goal on one day. Pure Kotlin, no Android types.
 * Build it with [GoalProgress.of]; pass `today` in so tests never depend on the clock.
 */
data class GoalProgress(
    val savedMinor: Long,
    val targetMinor: Long,
    /** Saved divided by target, 0f..1f. Used for the jar fill and the progress line. */
    val fraction: Float,
    /** Whole percent, 0..100. */
    val percent: Int,
    /** Where the line should be today, in minor units. */
    val expectedMinor: Long,
    /** Days passed divided by total days, 0f..1f. Position of the today marker. */
    val todayFraction: Float,
    val status: GoalStatus,
    /** Days from today to the end date, never below 0. */
    val daysLeft: Int,
    /** True once the end date is behind us and the target is not reached. */
    val isOverdue: Boolean,
    val isReached: Boolean,
    /** False for a goal with no end date: no days left, no today line, no Ahead or Behind. */
    val hasDeadline: Boolean = true,
) {
    companion object {
        /** Saved within this share of the target from the expected line counts as On track. */
        const val ON_TRACK_BAND = 0.01

        fun of(
            savedMinor: Long,
            targetMinor: Long,
            startDate: LocalDate,
            endDate: LocalDate?,
            today: LocalDate,
        ): GoalProgress {
            val target = targetMinor.coerceAtLeast(0L)
            val saved = savedMinor.coerceAtLeast(0L)

            val fraction = if (target == 0L) 0.0 else (saved.toDouble() / target).coerceIn(0.0, 1.0)

            val reached = target > 0L && saved >= target

            if (endDate == null) {
                return GoalProgress(
                    savedMinor = saved,
                    targetMinor = target,
                    fraction = fraction.toFloat(),
                    percent = Math.floor(fraction * 100).toInt(),
                    expectedMinor = 0L,
                    todayFraction = 0f,
                    status = GoalStatus.OnTrack,
                    daysLeft = 0,
                    isOverdue = false,
                    isReached = reached,
                    hasDeadline = false,
                )
            }

            val totalDays = ChronoUnit.DAYS.between(startDate, endDate).coerceAtLeast(1L)
            val daysPassed = ChronoUnit.DAYS.between(startDate, today).coerceIn(0L, totalDays)
            val todayFraction = daysPassed.toDouble() / totalDays
            val expected = Math.round(target.toDouble() * daysPassed / totalDays)

            val band = target * ON_TRACK_BAND
            val status = when {
                saved > expected + band -> GoalStatus.Ahead
                saved < expected - band -> GoalStatus.Behind
                else -> GoalStatus.OnTrack
            }

            val daysLeft = ChronoUnit.DAYS.between(today, endDate).coerceAtLeast(0L)

            return GoalProgress(
                savedMinor = saved,
                targetMinor = target,
                fraction = fraction.toFloat(),
                percent = Math.floor(fraction * 100).toInt(),
                expectedMinor = expected,
                todayFraction = todayFraction.toFloat(),
                status = status,
                daysLeft = daysLeft.toInt(),
                isOverdue = !reached && today.isAfter(endDate),
                isReached = reached,
            )
        }

        fun of(goal: Goal, today: LocalDate): GoalProgress =
            of(goal.savedMinor, goal.targetMinor, goal.startDate, goal.endDate, today)
    }
}
