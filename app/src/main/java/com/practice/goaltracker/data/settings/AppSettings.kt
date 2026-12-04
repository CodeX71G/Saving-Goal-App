package com.practice.goaltracker.data.settings

import java.time.LocalTime

/** Light or dark look. [System] follows the phone. */
enum class ThemeMode { System, Light, Dark }

/** Small app-wide choices, saved in DataStore. */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    /** ISO 4217 code, one currency for the whole app, for example "USD". */
    val currencyCode: String,
    val remindersEnabled: Boolean = false,
    /** Minutes after midnight when the daily reminder is sent. 1200 = 8:00 PM. */
    val reminderMinutes: Int = DEFAULT_REMINDER_MINUTES,
    /** Ask for the phone's screen lock (PIN, pattern or fingerprint) when the app opens. */
    val appLockEnabled: Boolean = false,
) {
    val reminderTime: LocalTime get() = LocalTime.of(reminderMinutes / 60, reminderMinutes % 60)

    companion object {
        const val DEFAULT_REMINDER_MINUTES = 20 * 60
    }
}
