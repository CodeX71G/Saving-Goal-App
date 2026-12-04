package com.practice.goaltracker.reminders

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.practice.goaltracker.MainActivity
import com.practice.goaltracker.R
import com.practice.goaltracker.domain.Reminder
import com.practice.goaltracker.domain.ReminderKind

/** Builds and posts the reminder notifications. Does nothing when notifications are off. */
object ReminderNotifier {

    private const val CHANNEL_ID = "reminders_high"
    private const val OLD_CHANNEL_ID = "reminders"
    private const val TEST_ID = 1
    private const val DAILY_ID = 2
    private const val MAX_SHOWN = 5
    private val BrandColor = 0xFF1F5F4A.toInt()

    /** Returns true when at least one notification was posted. */
    fun showDue(context: Context, due: List<Reminder>): Boolean {
        var any = false
        due.take(MAX_SHOWN).forEach { reminder ->
            val text = when (reminder.kind) {
                ReminderKind.Deadline -> context.getString(
                    if (reminder.date == reminder.goal.endDate) R.string.notif_deadline_today
                    else R.string.notif_deadline_tomorrow,
                )
                ReminderKind.Deposit -> context.getString(R.string.notif_deposit_today)
            }
            if (post(context, "${reminder.goal.id}-${reminder.kind}".hashCode(), reminder.goal.name, text)) any = true
        }
        return any
    }

    /** The plain daily reminder, when no goal has anything specific due. */
    fun showDaily(context: Context): Boolean =
        post(
            context,
            DAILY_ID,
            context.getString(R.string.app_name),
            context.getString(R.string.notif_daily_text),
        )

    fun showTest(context: Context): Boolean =
        post(
            context,
            TEST_ID,
            context.getString(R.string.notif_test_title),
            context.getString(R.string.notif_test_text),
        )

    @SuppressLint("MissingPermission")
    private fun post(context: Context, id: Int, title: String, text: String): Boolean {
        val manager = NotificationManagerCompat.from(context)
        // False when the permission was refused (Android 13+) or notifications are switched off.
        if (!manager.areNotificationsEnabled()) return false
        ensureChannel(context)

        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notifications)
            .setColor(BrandColor)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        return runCatching { manager.notify(id, notification) }.isSuccess
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        // A channel's importance cannot change once created, so the old quiet one is replaced.
        manager.deleteNotificationChannel(OLD_CHANNEL_ID)
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        )
        manager.createNotificationChannel(channel)
    }
}
