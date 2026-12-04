package com.practice.goaltracker.reminders

import android.content.Context
import java.time.LocalDate

/** Remembers the day the daily reminder was last posted, so it is never posted twice or skipped silently. */
object ReminderState {
    private const val FILE = "reminder_state"
    private const val KEY_LAST = "last_posted"

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun postedToday(context: Context): Boolean =
        prefs(context).getString(KEY_LAST, null) == LocalDate.now().toString()

    fun markPostedToday(context: Context) {
        prefs(context).edit().putString(KEY_LAST, LocalDate.now().toString()).apply()
    }
}
