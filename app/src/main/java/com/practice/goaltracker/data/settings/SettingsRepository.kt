package com.practice.goaltracker.data.settings

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {

    val settings: Flow<AppSettings>

    suspend fun setThemeMode(mode: ThemeMode)

    /** [code] must be a valid ISO 4217 code, for example "EUR". */
    suspend fun setCurrencyCode(code: String)

    suspend fun setRemindersEnabled(enabled: Boolean)

    /** Time of the daily reminder as minutes after midnight (0..1439). */
    suspend fun setReminderMinutes(minutes: Int)

    suspend fun setAppLockEnabled(enabled: Boolean)
}
