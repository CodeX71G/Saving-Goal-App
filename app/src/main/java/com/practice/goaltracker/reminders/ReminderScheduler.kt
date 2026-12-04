package com.practice.goaltracker.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.practice.goaltracker.MainActivity
import java.util.concurrent.TimeUnit
import com.practice.goaltracker.domain.ReminderPlanner
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Sets one alarm for the next reminder time. WorkManager is not used for the real reminders:
 * it is allowed to run late (minutes to hours under Doze and battery limits), an alarm is not.
 * When the alarm fires, [ReminderReceiver] posts the reminders and sets the next day's alarm.
 */
class ReminderScheduler(context: Context) {

    private val appContext = context.applicationContext
    private val alarms = appContext.getSystemService(AlarmManager::class.java)

    /** True when the phone lets this app set exact alarms (always before Android 12). */
    fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()

    /** Turns the daily alarm on or off to match the saved setting. Safe to call any time. */
    fun sync(enabled: Boolean, time: LocalTime = ReminderPlanner.REMINDER_TIME, reschedule: Boolean = false) {
        // The old WorkManager job (earlier versions) is gone for good.
        val work = WorkManager.getInstance(appContext)
        work.cancelUniqueWork(OLD_WORK_NAME)
        if (enabled) {
            scheduleNext(time)
            // Safety net: about once an hour re-arm the alarm and post a missed reminder.
            work.enqueueUniquePeriodicWork(
                WATCHDOG_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<ReminderWatchdogWorker>(1, TimeUnit.HOURS).build(),
            )
        } else {
            cancel()
            work.cancelUniqueWork(WATCHDOG_NAME)
        }
    }

    /** Sets the alarm for the next occurrence of [time] (today if still ahead, else tomorrow). */
    fun scheduleNext(time: LocalTime) {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(time)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val triggerAt = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pending = pendingIntent()
        // An alarm-clock alarm is the most dependable kind: Android never delays it for Doze or
        // battery saving, and it needs no special permission. Tapping its icon opens the app.
        val open = PendingIntent.getActivity(
            appContext,
            0,
            Intent(appContext, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        alarms.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, open), pending)
    }

    private fun cancel() {
        alarms.cancel(pendingIntent())
    }

    private fun pendingIntent(): PendingIntent = PendingIntent.getBroadcast(
        appContext,
        REQUEST_CODE,
        Intent(appContext, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_FIRE),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Posts a test notification right now. */
    fun sendTest() {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInputData(workDataOf(ReminderWorker.KEY_TEST to true))
            .build()
        WorkManager.getInstance(appContext).enqueue(request)
    }

    private companion object {
        const val OLD_WORK_NAME = "daily_reminder"
        const val WATCHDOG_NAME = "reminder_watchdog"
        const val REQUEST_CODE = 4101
    }
}
