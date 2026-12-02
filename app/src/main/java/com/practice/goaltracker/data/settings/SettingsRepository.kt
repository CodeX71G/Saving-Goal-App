package com.practice.goaltracker.data.settings

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {

    val settings: Flow<AppSettings>

    suspend fun setThemeMode(mode: ThemeMode)

    /** [code] must be a valid ISO 4217 code, for example "EUR". */
    suspend fun setCurrencyCode(code: String)

    suspend fun setRemindersEnabled(enabled: Boolean)
}
