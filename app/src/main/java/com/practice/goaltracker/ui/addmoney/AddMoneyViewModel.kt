package com.practice.goaltracker.ui.addmoney

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.practice.goaltracker.AppContainer
import com.practice.goaltracker.data.repository.GoalRepository
import com.practice.goaltracker.data.settings.SettingsRepository
import com.practice.goaltracker.domain.Goal
import com.practice.goaltracker.domain.GoalProgress
import com.practice.goaltracker.domain.MoneyFormat
import com.practice.goaltracker.ui.home.money
import com.practice.goaltracker.ui.theme.JarTintKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale

enum class MoneyMode { Add, Withdraw }

/** Everything the Add money sheet draws. Text is already formatted for the screen. */
data class AddMoneyUiState(
    val hasGoal: Boolean = false,
    val goalName: String = "",
    val mode: MoneyMode = MoneyMode.Add,
    val tint: JarTintKey = JarTintKey.Sage,
    /** Big number at the top, like "$1,250.50". */
    val amountDisplay: String = "",
    /** Amount alone, like "$200", for the button text. */
    val amountMoney: String = "",
    val amountMinor: Long = 0L,
    val fractionDigits: Int = 2,
    val decimalSeparator: Char = '.',
    /** Part of the thin bar already saved (after a withdrawal, what is left). 0f..1f. */
    val savedFraction: Float = 0f,
    /** Part of the thin bar the new deposit adds. 0f..1f. */
    val addedFraction: Float = 0f,
    /** "$4,000" shown as "to go" at the right of the bar. */
    val toGoText: String = "",
    val reachesTarget: Boolean = false,
    val overLimit: Boolean = false,
    val isToday: Boolean = true,
    val dateLabel: String = "",
    val date: LocalDate = LocalDate.now(),
    val dailyShareText: String? = null,
    val note: String = "",
    val noteOpen: Boolean = false,
    val canSave: Boolean = false,
)

private const val MAX_INT_DIGITS = 9
private const val MAX_NOTE_LENGTH = 60

private data class Form(
    val goal: Goal? = null,
    val mode: MoneyMode = MoneyMode.Add,
    val digits: String = "",
    val date: LocalDate = LocalDate.now(),
    val note: String = "",
    val noteOpen: Boolean = false,
    val saving: Boolean = false,
)

class AddMoneyViewModel(
    private val goals: GoalRepository,
    settings: SettingsRepository,
) : ViewModel() {

    private val form = MutableStateFlow(Form())

    val uiState: StateFlow<AddMoneyUiState> = combine(form, settings.settings) { f, s ->
        f.toUiState(s.currencyCode, LocalDate.now())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Form().toUiState("USD", LocalDate.now()))

    /** Starts a fresh sheet for [goal]. Called each time Add money or Withdraw is tapped. */
    fun open(goal: Goal, mode: MoneyMode) {
        form.value = Form(goal = goal, mode = mode, date = LocalDate.now())
    }

    fun setMode(mode: MoneyMode) {
        form.update { it.copy(mode = mode) }
    }

    fun onDigit(digit: Char) {
        val decimals = uiState.value.fractionDigits
        form.update { f ->
            val current = f.digits
            val dot = current.indexOf('.')
            when {
                dot >= 0 && current.length - dot - 1 >= decimals -> f
                dot < 0 && current.length >= MAX_INT_DIGITS -> f
                current == "0" -> f.copy(digits = digit.toString())
                else -> f.copy(digits = current + digit)
            }
        }
    }

    fun onDecimal() {
        if (uiState.value.fractionDigits == 0) return
        form.update { f ->
            when {
                f.digits.contains('.') -> f
                f.digits.isEmpty() -> f.copy(digits = "0.")
                else -> f.copy(digits = f.digits + ".")
            }
        }
    }

    fun onBackspace() {
        form.update { it.copy(digits = it.digits.dropLast(1)) }
    }

    fun setDate(date: LocalDate) {
        form.update { it.copy(date = date) }
    }

    fun setNote(text: String) {
        form.update { it.copy(note = text.replace('\n', ' ').take(MAX_NOTE_LENGTH)) }
    }

    fun setNoteOpen(open: Boolean) {
        form.update { it.copy(noteOpen = open) }
    }

    /** Fills the amount with the daily share chip's value. */
    fun useDailyShare() {
        val ui = uiState.value
        val minor = dailyShareMinor(form.value, LocalDate.now())
        if (minor <= 0L) return
        val plain = BigDecimal.valueOf(minor, ui.fractionDigits).stripTrailingZeros().toPlainString()
        form.update { it.copy(digits = plain) }
    }

    /** Saves the entry. [onSaved] gets true when this entry made the goal reach its target. */
    fun save(onSaved: (justCompleted: Boolean) -> Unit) {
        val goal = form.value.goal ?: return
        val ui = uiState.value
        if (!ui.canSave) return
        val f = form.value
        form.update { it.copy(saving = true) }
        viewModelScope.launch {
            val signed = if (f.mode == MoneyMode.Add) ui.amountMinor else -ui.amountMinor
            val result = runCatching { goals.addEntry(goal.id, signed, f.date, f.note) }.getOrNull()
            if (result == null) {
                form.update { it.copy(saving = false) }
            } else {
                onSaved(result.justCompleted)
            }
        }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { AddMoneyViewModel(container.goalRepository, container.settingsRepository) }
        }
    }
}

/** Daily need in minor units, or 0 when it does not apply. Same maths as the rates on Goal detail. */
private fun dailyShareMinor(f: Form, today: LocalDate): Long {
    val goal = f.goal ?: return 0L
    if (f.mode != MoneyMode.Add) return 0L
    val progress = GoalProgress.of(goal, today)
    val remaining = goal.targetMinor - goal.savedMinor
    if (progress.daysLeft <= 0 || remaining <= 0L) return 0L
    val perDay = BigDecimal.valueOf(remaining)
        .divide(BigDecimal.valueOf(progress.daysLeft.toLong()), 0, RoundingMode.HALF_UP)
        .toLong()
    return perDay.coerceAtLeast(1L)
}

private fun Form.toUiState(currencyCode: String, today: LocalDate): AddMoneyUiState {
    val fractionDigits = MoneyFormat.fractionDigits(currencyCode)
    val separator = DecimalFormatSymbols.getInstance().decimalSeparator
    val g = goal ?: return AddMoneyUiState(fractionDigits = fractionDigits, decimalSeparator = separator)

    val amount = MoneyFormat.parseToMinor(digits, currencyCode) ?: 0L
    val target = g.targetMinor.coerceAtLeast(1L)
    val saved = g.savedMinor.coerceAtLeast(0L)
    val adding = mode == MoneyMode.Add
    val overLimit = !adding && amount > saved
    val after = if (adding) saved + amount else (saved - amount).coerceAtLeast(0L)

    val savedFraction = ((if (adding) saved else after).toDouble() / target).coerceIn(0.0, 1.0).toFloat()
    val room = (target - saved).coerceAtLeast(0L)
    val addedFraction = if (adding) (minOf(amount, room).toDouble() / target).coerceIn(0.0, 1.0).toFloat() else 0f

    val daily = dailyShareMinor(this, today)
    val pattern = if (date.year == today.year) "MMM d" else "MMM d, yyyy"

    return AddMoneyUiState(
        hasGoal = true,
        goalName = g.name,
        mode = mode,
        tint = runCatching { JarTintKey.valueOf(g.jarTint) }.getOrDefault(JarTintKey.Sage),
        amountDisplay = displayAmount(digits, currencyCode, separator),
        amountMoney = money(amount, currencyCode),
        amountMinor = amount,
        fractionDigits = fractionDigits,
        decimalSeparator = separator,
        savedFraction = savedFraction,
        addedFraction = addedFraction,
        toGoText = money((target - after).coerceAtLeast(0L), currencyCode),
        reachesTarget = adding && after >= target,
        overLimit = overLimit,
        isToday = date == today,
        dateLabel = date.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault())),
        date = date,
        dailyShareText = if (daily > 0L) money(daily, currencyCode) else null,
        note = note,
        noteOpen = noteOpen,
        canSave = amount > 0L && !overLimit && !saving,
    )
}

/** "$1,250.50" from the typed "1250.5", keeping the digits the user has typed so far. */
private fun displayAmount(digits: String, currencyCode: String, separator: Char): String {
    val symbol = runCatching { Currency.getInstance(currencyCode).getSymbol(Locale.getDefault()) }
        .getOrDefault(currencyCode)
    val whole = digits.substringBefore('.').ifEmpty { "0" }
    val grouped = NumberFormat.getIntegerInstance().format(whole.toLongOrNull() ?: 0L)
    val fraction = if (digits.contains('.')) separator + digits.substringAfter('.') else ""
    return symbol + grouped + fraction
}
