package com.practice.goaltracker.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.practice.goaltracker.AppContainer
import com.practice.goaltracker.data.settings.SettingsRepository
import com.practice.goaltracker.data.settings.ThemeMode
import com.practice.goaltracker.reminders.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.LocalDate
import java.util.Currency
import java.util.Locale

/** One row of the currency list. */
data class CurrencyOption(val code: String, val name: String, val symbol: String) {
    /** "USD $", or just "EUR" when the symbol is the code itself. */
    val label: String get() = if (symbol == code) code else "$code $symbol"
}

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.Light,
    val currency: CurrencyOption = currencyOption("USD"),
    val remindersEnabled: Boolean = false,
    val reminderTime: LocalTime = LocalTime.of(20, 0),
    val appLockEnabled: Boolean = false,
)

class SettingsViewModel(
    private val settings: SettingsRepository,
    private val reminders: ReminderScheduler,
    private val backups: com.practice.goaltracker.data.backup.BackupManager,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = settings.settings
        .map { SettingsUiState(it.themeMode, currencyOption(it.currencyCode), it.remindersEnabled, it.reminderTime, it.appLockEnabled) }
        // Start from the saved values (already loaded for the theme), so no switch flips on screen.
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            kotlinx.coroutines.runBlocking {
                settings.settings.first().let {
                    SettingsUiState(it.themeMode, currencyOption(it.currencyCode), it.remindersEnabled, it.reminderTime, it.appLockEnabled)
                }
            },
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun setCurrency(code: String) {
        viewModelScope.launch { settings.setCurrencyCode(code) }
    }

    /** Saves the choice and starts or stops the daily job. */
    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settings.setRemindersEnabled(enabled)
            val time = settings.settings.first().reminderTime
            if (enabled) reminders.markArmed()
            reminders.sync(enabled, time)
        }
    }

    /** Saves [time] and turns reminders on at it, in one step (used when a time is picked). */
    fun enableRemindersAt(time: LocalTime) {
        viewModelScope.launch {
            settings.setReminderMinutes(time.hour * 60 + time.minute)
            settings.setRemindersEnabled(true)
            reminders.markArmed()
            reminders.sync(true, time)
        }
    }

    /** Saves the new time and, when reminders are on, restarts the daily job at that time. */
    fun setReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            settings.setReminderMinutes(hour * 60 + minute)
            val now = settings.settings.first()
            if (now.remindersEnabled) reminders.markArmed()
            reminders.sync(now.remindersEnabled, now.reminderTime, reschedule = true)
        }
    }

    fun setAppLock(enabled: Boolean) {
        viewModelScope.launch { settings.setAppLockEnabled(enabled) }
    }

    /** Writes a full backup file to the place the user picked. [onDone] gets true on success. */
    fun backup(resolver: android.content.ContentResolver, uri: android.net.Uri, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            onDone(runCatching { backups.backup(resolver, uri) }.isSuccess)
        }
    }

    /** Reads a backup file and merges it in. [onDone] gets the counts, or null when the file is not valid. */
    fun restore(
        resolver: android.content.ContentResolver,
        uri: android.net.Uri,
        onDone: (com.practice.goaltracker.data.backup.RestoreResult?) -> Unit,
    ) {
        viewModelScope.launch {
            onDone(runCatching { backups.restore(resolver, uri) }.getOrNull())
        }
    }

    /** False when the phone blocks this app's notifications. */
    fun sendTestReminder(): Boolean = reminders.sendTest()

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { SettingsViewModel(container.settingsRepository, container.reminderScheduler, container.backupManager) }
        }
    }
}

internal fun currencyOption(code: String): CurrencyOption {
    val currency = runCatching { Currency.getInstance(code) }.getOrNull()
    return CurrencyOption(
        code = code,
        name = currency?.getDisplayName(Locale.getDefault()) ?: code,
        symbol = com.practice.goaltracker.domain.MoneyFormat.symbol(code),
    )
}

/** The everyday currencies people actually use. Old, obscure and test currencies are left out. */
private val CommonCurrencies = listOf(
    "BDT", "USD", "EUR", "GBP", "INR", "PKR", "LKR", "NPR", "AED", "SAR", "QAR", "KWD", "BHD", "OMR",
    "MYR", "SGD", "THB", "IDR", "PHP", "VND", "JPY", "CNY", "KRW", "HKD", "AUD", "NZD", "CAD", "CHF",
    "SEK", "NOK", "DKK", "TRY", "RUB", "ZAR", "EGP", "NGN", "KES", "BRL", "MXN",
)

/** The common currencies sorted by name. [keep] (the saved choice) is added if it is not in the list. */
internal fun allCurrencyOptions(keep: String? = null): List<CurrencyOption> =
    (CommonCurrencies + listOfNotNull(keep)).distinct()
        .filter { code -> runCatching { Currency.getInstance(code) }.isSuccess }
        .map { currencyOption(it) }
        .sortedBy { it.name.lowercase(Locale.getDefault()) }
