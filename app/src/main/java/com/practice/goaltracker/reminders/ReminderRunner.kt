package com.practice.goaltracker.reminders

import android.content.Context
import com.practice.goaltracker.GoalTrackerApp
import com.practice.goaltracker.domain.ReminderPlanner
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/** Works out what is due today and posts it. Used by the alarm receiver. */
object ReminderRunner {

    suspend fun postDueToday(context: Context) {
        val container = (context.applicationContext as GoalTrackerApp).container
        if (!container.settingsRepository.settings.first().remindersEnabled) return

        val today = LocalDate.now()
        val goals = container.goalRepository.observeActiveGoals().first()
        val deposited = container.goalRepository.observeEntriesBetween(today, today).first()
            .map { it.goalId }
            .toSet()
        val due = ReminderPlanner.plan(goals, deposited, today, includeToday = true)
            .filter { it.date == today }
        ReminderNotifier.showDue(context, due)
    }
}
