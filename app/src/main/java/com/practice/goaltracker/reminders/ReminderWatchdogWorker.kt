package com.practice.goaltracker.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.practice.goaltracker.GoalTrackerApp
import kotlinx.coroutines.flow.first

/**
 * Safety net that runs about once an hour. If the phone dropped the exact alarm (battery saver,
 * a task killer, a missed boot), this sets it again and posts a reminder that is a few hours late
 * instead of none at all.
 */
class ReminderWatchdogWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as GoalTrackerApp).container
        val settings = container.settingsRepository.settings.first()
        if (settings.remindersEnabled) {
            container.reminderScheduler.scheduleNext(settings.reminderTime)
            ReminderRunner.catchUp(applicationContext)
        }
        return Result.success()
    }
}
