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
    val themeMode: ThemeMode = ThemeMode.System,
    val currency: CurrencyOption = currencyOption("USD"),
    val remindersEnabled: Boolean = false,
    val reminderTime: LocalTime = LocalTime.of(20, 0),
    val appLockEnabled: Boolean = false,
)

class SettingsViewModel(
    private val settings: SettingsRepository,
    private val reminders: ReminderScheduler,
    private val goals: com.practice.goaltracker.data.repository.GoalRepository,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = settings.settings
        .map { SettingsUiState(it.themeMode, currencyOption(it.currencyCode), it.remindersEnabled, it.reminderTime, it.appLockEnabled) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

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
            reminders.sync(enabled, uiState.value.reminderTime)
        }
    }

    /** Saves the new time and, when reminders are on, restarts the daily job at that time. */
    fun setReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            settings.setReminderMinutes(hour * 60 + minute)
            val now = settings.settings.first()
            reminders.sync(now.remindersEnabled, now.reminderTime, reschedule = true)
        }
    }

    fun setAppLock(enabled: Boolean) {
        viewModelScope.launch { settings.setAppLockEnabled(enabled) }
    }

    /** Writes every goal and its deposits and withdrawals as a CSV file the user picked. Calls [onDone] with success. */
    fun exportCsv(resolver: android.content.ContentResolver, uri: android.net.Uri, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = runCatching {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val code = settings.settings.first().currencyCode
                    val digits = com.practice.goaltracker.domain.MoneyFormat.fractionDigits(code)
                    val allGoals = goals.observeAllGoals().first().associateBy { it.id }
                    val entries = goals.observeEntriesBetween(LocalDate.of(2000, 1, 1), LocalDate.of(2100, 12, 31)).first()
                        .sortedBy { it.date }
                    fun q(text: String) = "\"" + text.replace("\"", "\"\"") + "\""
                    resolver.openOutputStream(uri)?.bufferedWriter()?.use { out ->
                        out.write("Goal,Goal amount,Date,Type,Amount,Note\n")
                        entries.forEach { e ->
                            val goal = allGoals[e.goalId] ?: return@forEach
                            val amount = java.math.BigDecimal.valueOf(Math.abs(e.amountMinor), digits).toPlainString()
                            val target = java.math.BigDecimal.valueOf(goal.targetMinor, digits).toPlainString()
                            val type = if (e.amountMinor >= 0) "Deposit" else "Withdrawal"
                            out.write("${q(goal.name)},$target,${e.date},$type,$amount,${q(e.note.orEmpty())}\n")
                        }
                    } ?: error("No output stream")
                }
            }.isSuccess
            onDone(ok)
        }
    }

    fun sendTestReminder() {
        reminders.sendTest()
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { SettingsViewModel(container.settingsRepository, container.reminderScheduler, container.goalRepository) }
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
