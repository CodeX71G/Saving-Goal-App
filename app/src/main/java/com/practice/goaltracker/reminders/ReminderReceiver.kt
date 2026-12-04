package com.practice.goaltracker.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.practice.goaltracker.GoalTrackerApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Receives the daily alarm, posts what is due, and sets tomorrow's alarm.
 * Also re-sets the alarm after a reboot, an app update, a time or time zone change, or when
 * the exact-alarm permission is granted (alarms are lost in all of these).
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as GoalTrackerApp
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                val settings = app.container.settingsRepository.settings.first()
                if (intent.action == ACTION_FIRE) {
                    ReminderRunner.postDueToday(context)
                } else {
                    // After a reboot or an update the alarm is rebuilt; a missed one is posted late.
                    ReminderRunner.catchUp(context)
                }
                // Always set the next one, so the chain never breaks.
                app.container.reminderScheduler.sync(settings.remindersEnabled, settings.reminderTime)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_FIRE = "com.practice.goaltracker.action.REMINDER_FIRE"
    }
}
