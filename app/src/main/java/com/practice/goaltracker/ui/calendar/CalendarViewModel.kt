package com.practice.goaltracker.ui.calendar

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
import com.practice.goaltracker.ui.components.GoalRowUi
import com.practice.goaltracker.ui.home.money
import com.practice.goaltracker.ui.home.toRow
import com.practice.goaltracker.ui.theme.JarTintKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/** One day square of the grid. [coins] is the number of deposits that day (the grid draws at most 3). */
data class DayCell(
    val date: LocalDate,
    val coins: Int,
    /** Tint of the goal that ends on this day, or null when no goal ends here. */
    val deadlineTint: JarTintKey?,
    /** How full that goal's jar is, 0f..1f. */
    val deadlineFill: Float,
)

/** One deposit or withdrawal row under the grid, already formatted. */
data class MoneyRowUi(
    val entryId: String,
    val goalId: String,
    val goalName: String,
    val tint: JarTintKey,
    val fill: Float,
    val isWithdrawal: Boolean,
    /** Amount without sign, like "$300". */
    val amountText: String,
    val timeText: String,
    val savedText: String,
    val targetText: String,
)

data class CalendarUiState(
    val isLoading: Boolean = true,
    val monthName: String = "",
    val yearText: String = "",
    /** Monday first. null = empty square before the 1st or after the last day. Length is a multiple of 7. */
    val cells: List<DayCell?> = emptyList(),
    val today: LocalDate = LocalDate.now(),
    val selected: LocalDate = LocalDate.now(),
    /** "Wed, 16 Dec" */
    val selectedDateText: String = "",
    /** Days from today to the selected day; negative = past. */
    val relativeDays: Int = 0,
    /** Goals whose deadline is the selected day, as Home rows. */
    val deadlines: List<GoalRowUi> = emptyList(),
    val money: List<MoneyRowUi> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel(
    private val goals: GoalRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now())

    /** The day the user tapped; ignored when it is not in the shown month. */
    private val picked = MutableStateFlow<LocalDate?>(null)

    val uiState: StateFlow<CalendarUiState> = month.flatMapLatest { shown ->
        combine(
            goals.observeEntriesBetween(shown.atDay(1), shown.atEndOfMonth()),
            goals.observeAllGoals(),
            settings.settings,
            picked,
        ) { entries, allGoals, appSettings, pick ->
            buildState(shown, entries, allGoals, appSettings.currencyCode, pick)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, CalendarUiState())

    fun previousMonth() {
        month.value = month.value.minusMonths(1)
        picked.value = null
    }

    fun nextMonth() {
        month.value = month.value.plusMonths(1)
        picked.value = null
    }

    fun selectDay(date: LocalDate) {
        picked.value = date
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { CalendarViewModel(container.goalRepository, container.settingsRepository) }
        }
    }
}

private fun tintOf(goal: Goal): JarTintKey =
    runCatching { JarTintKey.valueOf(goal.jarTint) }.getOrDefault(JarTintKey.Sage)

private fun buildState(
    month: YearMonth,
    entries: List<Entry>,
    goals: List<Goal>,
    currency: String,
    pick: LocalDate?,
): CalendarUiState {
    val today = LocalDate.now()
    val locale = Locale.getDefault()
    val selected = pick?.takeIf { YearMonth.from(it) == month }
        ?: if (YearMonth.from(today) == month) today else month.atDay(1)

    val goalsById = goals.associateBy { it.id }
    val depositsPerDay = entries
        .filter { it.amountMinor > 0L && it.goalId in goalsById }
        .groupingBy { it.date }
        .eachCount()
    val deadlinesByDay = goals
        .filter { it.endDate != null && YearMonth.from(it.endDate) == month }
        .groupBy { it.endDate!! }

    val cells = buildList<DayCell?> {
        repeat(month.atDay(1).dayOfWeek.value - 1) { add(null) }
        for (day in 1..month.lengthOfMonth()) {
            val date = month.atDay(day)
            val deadline = deadlinesByDay[date]?.firstOrNull()
            add(
                DayCell(
                    date = date,
                    coins = depositsPerDay[date] ?: 0,
                    deadlineTint = deadline?.let(::tintOf),
                    deadlineFill = deadline?.let { GoalProgress.of(it, today).fraction } ?: 0f,
                ),
            )
        }
        while (size % 7 != 0) add(null)
    }

    val timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
    val moneyRows = entries
        .filter { it.date == selected }
        .mapNotNull { entry ->
            val goal = goalsById[entry.goalId] ?: return@mapNotNull null
            MoneyRowUi(
                entryId = entry.id,
                goalId = goal.id,
                goalName = goal.name,
                tint = tintOf(goal),
                fill = GoalProgress.of(goal, today).fraction,
                isWithdrawal = entry.amountMinor < 0L,
                amountText = money(kotlin.math.abs(entry.amountMinor), currency),
                timeText = Instant.ofEpochMilli(entry.createdAt)
                    .atZone(ZoneId.systemDefault())
                    .toLocalTime()
                    .format(timeFormat),
                savedText = money(goal.savedMinor, currency),
                targetText = money(goal.targetMinor, currency),
            )
        }

    return CalendarUiState(
        isLoading = false,
        monthName = month.month.getDisplayName(TextStyle.FULL, locale),
        yearText = month.year.toString(),
        cells = cells,
        today = today,
        selected = selected,
        selectedDateText = selected.format(DateTimeFormatter.ofPattern("EEE, d MMM", locale)),
        relativeDays = ChronoUnit.DAYS.between(today, selected).toInt(),
        deadlines = deadlinesByDay[selected].orEmpty().map { it.toRow(currency, today) },
        money = moneyRows,
    )
}
