package com.practice.goaltracker.domain

import java.time.LocalDate
import java.time.LocalTime

enum class ReminderKind { Deadline, Deposit }

/** One reminder that will fire on [date] for [goal]. */
data class Reminder(val goal: Goal, val kind: ReminderKind, val date: LocalDate)

/**
 * Decides which reminders exist. Pure Kotlin, no Android types, so the Reminders list and the
 * daily job always agree.
 *
 * - Deadline: the day before a goal ends and on the day it ends.
 * - Deposit: today only, for a goal that is Behind and has no deposit yet today.
 */
object ReminderPlanner {

    /** Time of day every reminder is sent. */
    val REMINDER_TIME: LocalTime = LocalTime.of(20, 0)

    /** How far ahead the Reminders list looks. */
    const val HORIZON_DAYS = 14L

    fun plan(
        goals: List<Goal>,
        depositedToday: Set<String>,
        today: LocalDate,
        includeToday: Boolean,
    ): List<Reminder> {
        val first = if (includeToday) today else today.plusDays(1)
        val last = today.plusDays(HORIZON_DAYS)
        val result = mutableListOf<Reminder>()
        for (goal in goals) {
            if (goal.isCompleted) continue
            val progress = GoalProgress.of(goal, today)
            if (progress.isReached) continue

            // A goal with no deadline has nothing to remind about.
            val end = goal.endDate ?: continue

            for (date in listOf(end.minusDays(1), end)) {
                if (!date.isBefore(first) && !date.isAfter(last)) {
                    result.add(Reminder(goal, ReminderKind.Deadline, date))
                }
            }

            val running = !goal.startDate.isAfter(today) && !end.isBefore(today)
            if (includeToday && running && progress.status == GoalStatus.Behind && goal.id !in depositedToday) {
                result.add(Reminder(goal, ReminderKind.Deposit, today))
            }
        }
        return result.sortedWith(
            compareBy<Reminder>({ it.date }, { it.kind.ordinal }, { it.goal.name.lowercase() }),
        )
    }
}
