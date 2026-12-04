package com.practice.goaltracker.ui.newgoal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.practice.goaltracker.AppContainer
import com.practice.goaltracker.data.repository.GoalRepository
import com.practice.goaltracker.data.settings.SettingsRepository
import com.practice.goaltracker.domain.Goal
import com.practice.goaltracker.domain.GoalDraft
import com.practice.goaltracker.domain.MoneyFormat
import com.practice.goaltracker.ui.theme.JarTintKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Currency
import java.util.Locale

/** How the end of the goal is entered. "In days" is only an input: the goal stores an end date. "No deadline" stores none. */
enum class EndMode { NoDeadline, ByDate, InDays }

/** What the New goal sheet draws. Error flags turn on only after the first Create press. */
data class NewGoalUiState(
    val name: String,
    val target: String,
    val currencySymbol: String,
    val startDate: LocalDate,
    val mode: EndMode,
    /** The date picked in "By date" mode. */
    val byDateEnd: LocalDate,
    /** The days typed in "In days" mode. */
    val days: String,
    /** The end date that will be saved, or null while the days are not valid. */
    val endDate: LocalDate?,
    val tint: JarTintKey,
    val note: String = "",
    /** "$25" for the "$25 a day" line, or null until target and end are valid. */
    val perDay: String?,
    val nameError: Boolean = false,
    val targetError: Boolean = false,
    val endError: Boolean = false,
    val isSaving: Boolean = false,
    /** True when the sheet changes an existing goal instead of creating one. */
    val isEditing: Boolean = false,
)

private const val DEFAULT_SPAN_DAYS = 30L
private const val MAX_DAYS = 36_500
private const val MAX_NAME_LENGTH = 40
private const val MAX_TARGET_LENGTH = 12
private const val MAX_NOTE_LENGTH = 120

/** The raw things the user typed or picked. */
private data class Form(
    val name: String = "",
    val target: String = "",
    val start: LocalDate = LocalDate.now(),
    val mode: EndMode = EndMode.NoDeadline,
    val byDateEnd: LocalDate = LocalDate.now().plusDays(DEFAULT_SPAN_DAYS),
    val days: String = "",
    val tint: JarTintKey = JarTintKey.Sage,
    val note: String = "",
    val showErrors: Boolean = false,
    val saving: Boolean = false,
    /** Id of the goal being edited, or null when creating a new one. */
    val editingId: String? = null,
)

private fun Form.endDate(): LocalDate? = when (mode) {
    EndMode.NoDeadline -> null
    EndMode.ByDate -> byDateEnd
    EndMode.InDays -> days.toIntOrNull()
        ?.takeIf { it in 1..MAX_DAYS }
        ?.let { start.plusDays(it.toLong()) }
}

private fun Form.targetMinor(currencyCode: String): Long? =
    MoneyFormat.parseToMinor(target, currencyCode)?.takeIf { it > 0L }

/** The end date, only when it is after the start date. */
private fun Form.validEnd(): LocalDate? = endDate()?.takeIf { it.isAfter(start) }

private fun Form.toDraft(currencyCode: String): GoalDraft? {
    val trimmed = name.trim()
    val minor = targetMinor(currencyCode)
    val end = validEnd()
    if (trimmed.isEmpty() || minor == null) return null
    if (mode != EndMode.NoDeadline && end == null) return null
    return GoalDraft(
        name = trimmed,
        targetMinor = minor,
        startDate = start,
        endDate = end,
        jarTint = tint.name,
        note = note.trim().ifEmpty { null },
    )
}

private fun Form.toUiState(currencyCode: String): NewGoalUiState {
    val minor = targetMinor(currencyCode)
    val end = validEnd()
    val perDay = if (minor != null && end != null) {
        perDayText(minor, ChronoUnit.DAYS.between(start, end), currencyCode)
    } else {
        null
    }
    return NewGoalUiState(
        name = name,
        target = target,
        currencySymbol = symbolOf(currencyCode),
        startDate = start,
        mode = mode,
        byDateEnd = byDateEnd,
        days = days,
        endDate = endDate(),
        tint = tint,
        note = note,
        perDay = perDay,
        nameError = showErrors && name.isBlank(),
        targetError = showErrors && minor == null,
        endError = showErrors && mode != EndMode.NoDeadline && end == null,
        isSaving = saving,
        isEditing = editingId != null,
    )
}

private fun symbolOf(currencyCode: String): String =
    MoneyFormat.symbol(currencyCode)

/** Target divided by the days between start and end, as "$25" (or "$0.50" for small amounts). */
private fun perDayText(targetMinor: Long, days: Long, currencyCode: String): String? {
    if (days <= 0L) return null
    val digits = MoneyFormat.fractionDigits(currencyCode)
    val perDay = BigDecimal.valueOf(targetMinor, digits)
        .divide(BigDecimal.valueOf(days), digits, RoundingMode.HALF_UP)
    if (perDay.signum() == 0) return null
    val shownDigits = if (perDay.compareTo(BigDecimal.ONE) >= 0) 0 else digits
    val formatter = MoneyFormat.currencyFormatter(currencyCode)
    formatter.minimumFractionDigits = shownDigits
    formatter.maximumFractionDigits = shownDigits
    return formatter.format(perDay)
}

class NewGoalViewModel(
    private val goals: GoalRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val form = MutableStateFlow(Form())

    val uiState: StateFlow<NewGoalUiState> = combine(form, settings.settings) { f, s ->
        f.toUiState(s.currencyCode)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Form().toUiState("USD"))

    /** Empty form with today's date. Called each time the sheet opens. */
    fun reset() {
        form.value = Form()
    }

    /** Fills the form with an existing goal. Called when Edit is chosen on the Goal detail screen. */
    fun startEdit(goal: Goal) {
        viewModelScope.launch {
            val currencyCode = settings.settings.first().currencyCode
            val digits = MoneyFormat.fractionDigits(currencyCode)
            form.value = Form(
                name = goal.name,
                target = BigDecimal.valueOf(goal.targetMinor, digits).stripTrailingZeros().toPlainString(),
                start = goal.startDate,
                mode = if (goal.endDate == null) EndMode.NoDeadline else EndMode.ByDate,
                byDateEnd = goal.endDate ?: goal.startDate.plusDays(DEFAULT_SPAN_DAYS),
                tint = runCatching { JarTintKey.valueOf(goal.jarTint) }.getOrDefault(JarTintKey.Sage),
                note = goal.note.orEmpty(),
                editingId = goal.id,
            )
        }
    }

    /** Fills a new goal with another goal's name, target, length and tint, starting today. Used by Save again. */
    fun startCopy(goal: Goal) {
        viewModelScope.launch {
            val currencyCode = settings.settings.first().currencyCode
            val digits = MoneyFormat.fractionDigits(currencyCode)
            val span = goal.endDate
                ?.let { ChronoUnit.DAYS.between(goal.startDate, it).coerceAtLeast(1L) }
                ?: DEFAULT_SPAN_DAYS
            val today = LocalDate.now()
            form.value = Form(
                name = goal.name,
                target = BigDecimal.valueOf(goal.targetMinor, digits).stripTrailingZeros().toPlainString(),
                start = today,
                mode = if (goal.endDate == null) EndMode.NoDeadline else EndMode.ByDate,
                byDateEnd = today.plusDays(span),
                tint = runCatching { JarTintKey.valueOf(goal.jarTint) }.getOrDefault(JarTintKey.Sage),
            )
        }
    }

    fun setName(text: String) {
        form.update { it.copy(name = text.replace('\n', ' ').take(MAX_NAME_LENGTH)) }
    }

    fun setTarget(text: String) {
        val cleaned = text.replace(',', '.').filter { it.isDigit() || it == '.' }.take(MAX_TARGET_LENGTH)
        form.update { it.copy(target = cleaned) }
    }

    /** Moving the start past the end pushes the end along with it, keeping the same length. */
    fun setStart(date: LocalDate) {
        form.update { f ->
            val span = ChronoUnit.DAYS.between(f.start, f.byDateEnd).coerceAtLeast(1L)
            val end = if (f.byDateEnd.isAfter(date)) f.byDateEnd else date.plusDays(span)
            f.copy(start = date, byDateEnd = end)
        }
    }

    fun setMode(mode: EndMode) {
        form.update { it.copy(mode = mode) }
    }

    fun setByDateEnd(date: LocalDate) {
        form.update { it.copy(byDateEnd = date) }
    }

    fun setDays(text: String) {
        form.update { it.copy(days = text.filter { c -> c.isDigit() }.take(5)) }
    }

    fun setNote(text: String) {
        form.update { it.copy(note = text.replace('\n', ' ').take(MAX_NOTE_LENGTH)) }
    }

    fun setTint(tint: JarTintKey) {
        form.update { it.copy(tint = tint) }
    }

    /**
     * Saves the goal. [onSaved] gets the new goal's id, or null after an edit.
     * If something is invalid, shows the errors instead.
     */
    fun save(onSaved: (createdId: String?) -> Unit) {
        if (form.value.saving) return
        viewModelScope.launch {
            val currencyCode = settings.settings.first().currencyCode
            val draft = form.value.toDraft(currencyCode)
            if (draft == null) {
                form.update { it.copy(showErrors = true) }
                return@launch
            }
            form.update { it.copy(saving = true) }
            val editingId = form.value.editingId
            val saved = runCatching {
                if (editingId == null) {
                    goals.createGoal(draft)
                } else {
                    goals.updateGoal(editingId, draft)
                    null
                }
            }
            form.update { it.copy(saving = false) }
            if (saved.isSuccess) onSaved(saved.getOrNull())
        }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { NewGoalViewModel(container.goalRepository, container.settingsRepository) }
        }
    }
}
