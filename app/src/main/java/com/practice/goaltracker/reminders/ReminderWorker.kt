package com.practice.goaltracker.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.practice.goaltracker.GoalTrackerApp
import com.practice.goaltracker.domain.ReminderPlanner
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/** Runs once a day at the reminder time and posts what is due today. */
class ReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (inputData.getBoolean(KEY_TEST, false)) {
            ReminderNotifier.showTest(applicationContext)
            return Result.success()
        }

        val container = (applicationContext as GoalTrackerApp).container
        if (!container.settingsRepository.settings.first().remindersEnabled) return Result.success()

        val today = LocalDate.now()
        val goals = container.goalRepository.observeActiveGoals().first()
        val deposited = container.goalRepository.observeEntriesBetween(today, today).first()
            .map { it.goalId }
            .toSet()
        val due = ReminderPlanner.plan(goals, deposited, today, includeToday = true)
            .filter { it.date == today }
        ReminderNotifier.showDue(applicationContext, due)
        return Result.success()
    }

    companion object {
        const val KEY_TEST = "test"
    }
}
