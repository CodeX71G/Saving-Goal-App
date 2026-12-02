package com.practice.goaltracker.reminders

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.practice.goaltracker.domain.ReminderPlanner
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/** Starts and stops the daily reminder job in WorkManager. */
class ReminderScheduler(context: Context) {

    private val appContext = context.applicationContext

    /**
     * Turns the daily job on or off to match the saved setting.
     * [reschedule] = true when the time changed, so the job restarts at the new time.
     */
    fun sync(enabled: Boolean, time: LocalTime = ReminderPlanner.REMINDER_TIME, reschedule: Boolean = false) {
        val workManager = WorkManager.getInstance(appContext)
        if (enabled) {
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(millisUntilNextReminder(time), TimeUnit.MILLISECONDS)
                .build()
            // KEEP: opening the app again must not push the next run back.
            val policy = if (reschedule) {
                ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE
            } else {
                ExistingPeriodicWorkPolicy.KEEP
            }
            workManager.enqueueUniquePeriodicWork(UNIQUE_NAME, policy, request)
        } else {
            workManager.cancelUniqueWork(UNIQUE_NAME)
        }
    }

    /** Runs the reminder job once, right now, and always posts a test notification. */
    fun sendTest() {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInputData(workDataOf(ReminderWorker.KEY_TEST to true))
            .build()
        WorkManager.getInstance(appContext).enqueue(request)
    }

    private fun millisUntilNextReminder(time: LocalTime): Long {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(time)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next).toMillis()
    }

    private companion object {
        const val UNIQUE_NAME = "daily_reminder"
    }
}
