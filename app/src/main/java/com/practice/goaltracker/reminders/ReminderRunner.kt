package com.practice.goaltracker.reminders

import android.content.Context
import com.practice.goaltracker.GoalTrackerApp
import com.practice.goaltracker.domain.ReminderPlanner
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

/** Works out what is due today and posts it. Used by the alarm receiver and the watchdog. */
object ReminderRunner {

    /** A missed reminder is still posted if it is at most this late. */
    private val LATE_LIMIT: Duration = Duration.ofHours(8)

    /** Posts today's reminder once: the goals that are due, or the plain daily one. */
    suspend fun postDueToday(context: Context) {
        val container = (context.applicationContext as GoalTrackerApp).container
        val settings = container.settingsRepository.settings.first()
        if (!settings.remindersEnabled) return
        if (ReminderState.postedToday(context, settings.reminderTime)) return

        val today = LocalDate.now()
        val goals = container.goalRepository.observeActiveGoals().first()
        val deposited = container.goalRepository.observeEntriesBetween(today, today).first()
            .map { it.goalId }
            .toSet()
        val due = ReminderPlanner.plan(goals, deposited, today, includeToday = true)
            .filter { it.date == today }
        // Every day gets a reminder: the goals that are due, otherwise the plain daily one.
        val posted = if (due.isNotEmpty()) ReminderNotifier.showDue(context, due) else ReminderNotifier.showDaily(context)
        // Marked only when something really reached the phone, so a blocked try is retried later.
        if (posted) ReminderState.markPostedToday(context, settings.reminderTime)
    }

    /** If today's reminder time has passed (by up to 8 hours) and nothing was posted, post it now. */
    suspend fun catchUp(context: Context) {
        val container = (context.applicationContext as GoalTrackerApp).container
        val settings = container.settingsRepository.settings.first()
        if (!settings.remindersEnabled || ReminderState.postedToday(context, settings.reminderTime)) return
        val now = LocalDateTime.now()
        val due = now.toLocalDate().atTime(settings.reminderTime)
        // Only a reminder that was really set before its time counts as missed. Turning reminders
        // on (or picking a time) after today's time has passed waits for tomorrow, instead of
        // popping up the next time the app is opened.
        val dueMillis = due.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (ReminderState.armedAt(context) > dueMillis) return
        if (!now.isBefore(due) && Duration.between(due, now) <= LATE_LIMIT) postDueToday(context)
    }
}
