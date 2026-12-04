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

    /** Turns the daily alarm on or off to match the saved setting. Safe to call any time. */
    fun sync(enabled: Boolean, time: LocalTime = ReminderPlanner.REMINDER_TIME, reschedule: Boolean = false) {
        // The old WorkManager job (earlier versions) is gone for good.
        val work = WorkManager.getInstance(appContext)
        work.cancelUniqueWork(OLD_WORK_NAME)
        if (enabled) {
            runCatching { scheduleNext(time) }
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
        // Exact alarms need SCHEDULE_EXACT_ALARM on Android 12+. It is granted by itself on
        // Android 12 and 13, but not on 14+, and the app never asks for it. Without it the alarm
        // is a "while idle" one: no permission, still fires in Doze, at most a few minutes late.
        // Calling an exact method without the permission throws, which once broke reminders.
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
        val backup = pendingIntent(BACKUP_REQUEST_CODE)
        runCatching {
            if (exact) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
                alarms.cancel(backup)
            } else {
                // A plain "while idle" alarm may come up to an hour late (Android 12+). So two
                // alarms, no permission needed for either: a 10 minute window that is on time
                // while the phone is in use, and the "while idle" one for when it sleeps.
                // Whichever comes first posts; the other finds it already done.
                alarms.setWindow(AlarmManager.RTC_WAKEUP, triggerAt, WINDOW_MILLIS, pending)
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, backup)
            }
        }.onFailure {
            runCatching { alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending) }
        }
    }

    private fun cancel() {
        alarms.cancel(pendingIntent())
        alarms.cancel(pendingIntent(BACKUP_REQUEST_CODE))
    }

    /** Call when the user turns reminders on or picks a time, so only later times count as missed. */
    fun markArmed() = ReminderState.markArmed(appContext)

    private fun pendingIntent(requestCode: Int = REQUEST_CODE): PendingIntent = PendingIntent.getBroadcast(
        appContext,
        requestCode,
        Intent(appContext, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_FIRE),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Posts a test notification right now (directly, no background job that could wait). */
    fun sendTest(): Boolean = ReminderNotifier.showTest(appContext)

    private companion object {
        const val OLD_WORK_NAME = "daily_reminder"
        const val WATCHDOG_NAME = "reminder_watchdog"
        const val REQUEST_CODE = 4101
        const val BACKUP_REQUEST_CODE = 4102
        const val WINDOW_MILLIS = 10 * 60 * 1000L
    }
}
