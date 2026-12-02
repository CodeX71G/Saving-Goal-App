package com.practice.goaltracker.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.util.Currency
import java.util.Locale

/**
 * [SettingsRepository] on DataStore Preferences (file `settings.preferences_pb`).
 * Until the user picks a currency, the phone's own currency is used.
 */
class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
    private val defaultCurrencyCode: String = deviceCurrencyCode(),
) : SettingsRepository {

    override val settings: Flow<AppSettings> = dataStore.data
        .catch { error ->
            // A damaged file must not crash the app: fall back to defaults.
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            AppSettings(
                themeMode = prefs[Keys.THEME_MODE]
                    ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
                    ?: ThemeMode.System,
                currencyCode = prefs[Keys.CURRENCY] ?: defaultCurrencyCode,
                remindersEnabled = prefs[Keys.REMINDERS] ?: false,
            )
        }
        .distinctUntilChanged()

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setCurrencyCode(code: String) {
        val valid = Currency.getInstance(code.uppercase(Locale.ROOT)).currencyCode
        dataStore.edit { it[Keys.CURRENCY] = valid }
    }

    override suspend fun setRemindersEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.REMINDERS] = enabled }
    }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CURRENCY = stringPreferencesKey("currency")
        val REMINDERS = booleanPreferencesKey("reminders_enabled")
    }

    companion object {
        const val FILE_NAME = "settings"

        /** Currency of the phone's region, or USD when the region has none. */
        fun deviceCurrencyCode(): String =
            runCatching { Currency.getInstance(Locale.getDefault()).currencyCode }
                .getOrDefault("USD")
    }
}
