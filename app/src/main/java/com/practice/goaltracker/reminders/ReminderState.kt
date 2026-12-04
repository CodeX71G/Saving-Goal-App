package com.practice.goaltracker.reminders

import android.content.Context
import java.time.LocalDate
import java.time.LocalTime

/** Remembers the day the daily reminder was last posted, so it is never posted twice or skipped silently. */
object ReminderState {
    private const val FILE = "reminder_state"
    private const val KEY_LAST = "last_posted"
    private const val KEY_ARMED = "armed_at"

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** The mark is the day plus the reminder time, so choosing a new time today lets it fire again. */
    private fun mark(time: LocalTime) = "${LocalDate.now()} $time"

    fun postedToday(context: Context, time: LocalTime): Boolean =
        prefs(context).getString(KEY_LAST, null) == mark(time)

    fun markPostedToday(context: Context, time: LocalTime) {
        prefs(context).edit().putString(KEY_LAST, mark(time)).apply()
    }

    /** Remembers when the user turned reminders on or picked a new time. */
    fun markArmed(context: Context) {
        prefs(context).edit().putLong(KEY_ARMED, System.currentTimeMillis()).apply()
    }

    /** When reminders were last turned on or given a new time (0 for older versions). */
    fun armedAt(context: Context): Long = prefs(context).getLong(KEY_ARMED, 0L)
}
