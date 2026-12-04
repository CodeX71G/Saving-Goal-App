package com.practice.goaltracker.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.practice.goaltracker.AppContainer
import com.practice.goaltracker.data.repository.GoalRepository
import com.practice.goaltracker.data.settings.SettingsRepository
import com.practice.goaltracker.domain.Entry
import com.practice.goaltracker.domain.Goal
import com.practice.goaltracker.domain.GoalProgress
import com.practice.goaltracker.domain.GoalStatus
import com.practice.goaltracker.ui.home.money
import com.practice.goaltracker.ui.theme.JarTintKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.format.DateTimeFormatter
import java.util.Locale

/** What the money still needed comes to per day, week and month, already formatted. */
data class DetailRates(
    val perDay: String,
    val perWeek: String,
    val perMonth: String,
)

/** One line of the History card. [note] is null when the user left it empty. */
data class DetailEntryUi(
    val id: String,
    val note: String?,
    val isDeposit: Boolean,
    val dateLabel: String,
    val amountText: String,
    /** Amount without the sign or grouping, for the edit box. */
    val plainAmount: String = "",
)

/**
 * What the Goal detail screen draws. [goal] is null while loading and after the goal is deleted.
 * [isLoading] is true only until the first database answer.
 */
data class DetailUiState(
    val isLoading: Boolean = true,
    val goal: Goal? = null,
    val tint: JarTintKey = JarTintKey.Sage,
    val fill: Float = 0f,
    val todayFraction: Float = 0f,
    val status: GoalStatus = GoalStatus.OnTrack,
    val daysLeft: Int = 0,
    val isOverdue: Boolean = false,
    /** False for a goal with no end date: no Time row, no status pill, no today marker. */
    val hasDeadline: Boolean = true,
    val isCompleted: Boolean = false,
    val reachedLabel: String = "",
    val savedText: String = "",
    val targetText: String = "",
    val leftText: String = "",
    val currencyCode: String = "USD",
    val rates: DetailRates? = null,
    /** Done view: days from start to reaching the target, deposits made, start date text. */
    val daysTaken: Int = 0,
    val depositCount: Int = 0,
    val startedLabel: String = "",
    /** Done view: days before the end date the target was reached; 0 on time, negative when late. */
    val daysEarly: Int = 0,
    val entries: List<DetailEntryUi> = emptyList(),
)

class DetailViewModel(
    private val goals: GoalRepository,
    settings: SettingsRepository,
    private val goalId: String,
) : ViewModel() {

    private val stateFlow = combine(
        goals.observeGoal(goalId),
        goals.observeEntries(goalId),
        settings.settings,
    ) { goal, entries, appSettings ->
        if (goal == null) {
            DetailUiState(isLoading = false)
        } else {
            buildState(goal, entries, appSettings.currencyCode, LocalDate.now())
        }
    }

    // The first picture is built before the screen draws, so opening a goal never shows a blank
    // screen first (a small local read, already warm from the list).
    val uiState: StateFlow<DetailUiState> = stateFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        runCatching { kotlinx.coroutines.runBlocking { stateFlow.first() } }.getOrDefault(DetailUiState()),
    )

    /** Saves a corrected amount and note on an entry. Deposits stay deposits, withdrawals stay withdrawals. */
    fun editEntry(id: String, amountText: String, note: String) {
        val state = uiState.value
        val entry = state.entries.firstOrNull { it.id == id } ?: return
        val minor = com.practice.goaltracker.domain.MoneyFormat.parseToMinor(amountText, state.currencyCode) ?: return
        if (minor <= 0L) return
        viewModelScope.launch { goals.updateEntry(id, if (entry.isDeposit) minor else -minor, note) }
    }

    /** Soft delete; [onDone] lets the screen offer Undo. */
    fun deleteEntry(id: String, onDone: () -> Unit) {
        viewModelScope.launch {
            goals.deleteEntry(id)
            onDone()
        }
    }

    fun togglePin() {
        val goal = uiState.value.goal ?: return
        viewModelScope.launch { goals.setPinned(goal.id, !goal.pinned) }
    }

    fun toggleArchive() {
        val goal = uiState.value.goal ?: return
        viewModelScope.launch { goals.setArchived(goal.id, !goal.archived) }
    }

    /** Soft delete. Calls [onDone] once the goal is marked deleted; Undo is `restoreGoal`. */
    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            goals.deleteGoal(goalId)
            onDone()
        }
    }

    companion object {
        fun factory(container: AppContainer, goalId: String) = viewModelFactory {
            initializer { DetailViewModel(container.goalRepository, container.settingsRepository, goalId) }
        }
    }
}

private fun buildState(
    goal: Goal,
    entries: List<Entry>,
    currencyCode: String,
    today: LocalDate,
): DetailUiState {
    val progress = GoalProgress.of(goal, today)
    val completedOn = goal.completedAt?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() }
    return DetailUiState(
        isLoading = false,
        goal = goal,
        tint = runCatching { JarTintKey.valueOf(goal.jarTint) }.getOrDefault(JarTintKey.Sage),
        fill = progress.fraction,
        todayFraction = progress.todayFraction,
        status = progress.status,
        daysLeft = progress.daysLeft,
        isOverdue = progress.isOverdue,
        hasDeadline = progress.hasDeadline,
        isCompleted = goal.isCompleted,
        reachedLabel = goal.completedAt?.let(::reachedDate).orEmpty(),
        savedText = money(goal.savedMinor, currencyCode),
        targetText = money(goal.targetMinor, currencyCode),
        currencyCode = currencyCode,
        leftText = money((goal.targetMinor - goal.savedMinor).coerceAtLeast(0L), currencyCode),
        rates = ratesOf(goal, progress, currencyCode),
        daysTaken = completedOn?.let { ChronoUnit.DAYS.between(goal.startDate, it).toInt().coerceAtLeast(0) } ?: 0,
        depositCount = entries.count { it.amountMinor > 0L },
        startedLabel = goal.startDate.format(DateTimeFormatter.ofPattern(shortPattern(goal.startDate, today), Locale.getDefault())),
        daysEarly = goal.endDate?.let { end -> completedOn?.let { ChronoUnit.DAYS.between(it, end).toInt() } } ?: 0,
        entries = entries.map { it.toUi(currencyCode, today) },
    )
}

/** Money still needed, spread over the days left. Null when there is nothing left to spread. */
private fun ratesOf(goal: Goal, progress: GoalProgress, currencyCode: String): DetailRates? {
    if (goal.isCompleted || progress.isReached || progress.daysLeft <= 0) return null
    val remaining = goal.targetMinor - goal.savedMinor
    if (remaining <= 0L) return null
    fun over(days: Long): String {
        val minor = BigDecimal.valueOf(remaining)
            .multiply(BigDecimal.valueOf(days))
            .divide(BigDecimal.valueOf(progress.daysLeft.toLong()), 0, RoundingMode.HALF_UP)
            .toLong()
        return money(minor, currencyCode)
    }
    return DetailRates(perDay = over(1), perWeek = over(7), perMonth = over(30))
}

private fun Entry.toUi(currencyCode: String, today: LocalDate): DetailEntryUi {
    val deposit = amountMinor >= 0L
    val sign = if (deposit) "+" else "−"
    val pattern = shortPattern(date, today)
    return DetailEntryUi(
        id = id,
        note = note?.trim()?.takeIf { it.isNotEmpty() },
        plainAmount = java.math.BigDecimal.valueOf(Math.abs(amountMinor), com.practice.goaltracker.domain.MoneyFormat.fractionDigits(currencyCode))
            .stripTrailingZeros().toPlainString(),
        isDeposit = deposit,
        dateLabel = date.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault())),
        amountText = sign + money(Math.abs(amountMinor), currencyCode),
    )
}

private fun shortPattern(date: LocalDate, today: LocalDate): String =
    if (date.year == today.year) "MMM d" else "MMM d, yyyy"

private fun reachedDate(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
