package com.practice.goaltracker.ui.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.practice.goaltracker.AppContainer
import com.practice.goaltracker.data.repository.GoalRepository
import com.practice.goaltracker.data.settings.SettingsRepository
import com.practice.goaltracker.domain.GoalProgress
import com.practice.goaltracker.ui.components.CoinStackMaxCoins
import com.practice.goaltracker.ui.home.compactMoney
import com.practice.goaltracker.ui.home.money
import com.practice.goaltracker.ui.theme.JarTintKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** One month column: its coin stack and labels, already formatted. */
data class MonthBar(
    val month: YearMonth,
    val label: String,
    val amountText: String,
    val coins: Int,
    val selected: Boolean,
)

/** One line of the By goal list. */
data class GoalSavedRow(
    val id: String,
    val name: String,
    val tint: JarTintKey,
    val fill: Float,
    val percent: Int,
    val savedText: String,
)

data class InsightsUiState(
    val isLoading: Boolean = true,
    val rangeMonths: Int = 6,
    val rangeFirst: YearMonth = YearMonth.now().minusMonths(5),
    val rangeLast: YearMonth = YearMonth.now(),
    /** True for the 1, 3, 6, 12 month choices that end this month. False for a picked From / To range. */
    val isPreset: Boolean = true,
    /** "Jun – Nov" */
    val rangeText: String = "",
    val totalText: String = "",
    val bars: List<MonthBar> = emptyList(),
    val goals: List<GoalSavedRow> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class InsightsViewModel(
    private val goals: GoalRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val range = MutableStateFlow(YearMonth.now().minusMonths(5) to YearMonth.now())
    private val selectedMonth = MutableStateFlow<YearMonth?>(null)

    val uiState: StateFlow<InsightsUiState> = range.flatMapLatest { (first, last) ->
        val months = (java.time.temporal.ChronoUnit.MONTHS.between(first, last).toInt() + 1).coerceIn(1, MAX_MONTHS)
        val now = YearMonth.now()
        val crossesYears = first.year != last.year
        val isPreset = last == now && months in listOf(1, 3, 6, 12)
        combine(
            goals.observeEntriesBetween(first.atDay(1), last.atEndOfMonth()),
            goals.observeAllGoals(),
            settings.settings,
            selectedMonth,
        ) { entries, allGoals, appSettings, picked ->
            val currency = appSettings.currencyCode
            val selected = picked?.takeIf { it in first..last } ?: last
            val perMonth = entries
                .groupBy { YearMonth.from(it.date) }
                .mapValues { (_, list) -> list.sumOf { it.amountMinor } }
            val monthList = (0 until months).map { first.plusMonths(it.toLong()) }
            val biggest = monthList.maxOf { perMonth[it] ?: 0L }.coerceAtLeast(0L)
            val monthName = DateTimeFormatter.ofPattern(if (crossesYears) "MMM yy" else "MMM", Locale.getDefault())
            val rangeName = DateTimeFormatter.ofPattern(
                if (first.year == now.year && last.year == now.year) "MMM" else "MMM yyyy",
                Locale.getDefault(),
            )
            val bars = monthList.map { month ->
                val amount = perMonth[month] ?: 0L
                val coins = if (amount <= 0L || biggest == 0L) {
                    0
                } else {
                    (CoinStackMaxCoins * amount.toDouble() / biggest).roundToInt().coerceIn(1, CoinStackMaxCoins)
                }
                MonthBar(
                    month = month,
                    label = month.format(monthName),
                    amountText = compactMoney(amount, currency),
                    coins = coins,
                    selected = month == selected,
                )
            }
            val today = LocalDate.now()
            val rows = allGoals
                .filter { it.savedMinor > 0L }
                .sortedByDescending { it.savedMinor }
                .map { goal ->
                    val progress = GoalProgress.of(goal, today)
                    GoalSavedRow(
                        id = goal.id,
                        name = goal.name,
                        tint = runCatching { JarTintKey.valueOf(goal.jarTint) }.getOrDefault(JarTintKey.Sage),
                        fill = progress.fraction,
                        percent = (progress.fraction * 100f).roundToInt(),
                        savedText = money(goal.savedMinor, currency),
                    )
                }
            InsightsUiState(
                isLoading = false,
                rangeMonths = monthList.size,
                rangeFirst = first,
                rangeLast = last,
                isPreset = isPreset,
                rangeText = if (first == last) first.format(rangeName) else "${first.format(rangeName)} – ${last.format(rangeName)}",
                totalText = money(perMonth.values.sum(), currency),
                bars = bars,
                goals = rows,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InsightsUiState())

    fun selectMonth(month: YearMonth) {
        selectedMonth.value = month
    }

    /** Last [months] months, ending this month. */
    fun setRange(months: Int) {
        val last = YearMonth.now()
        range.value = last.minusMonths((months.coerceIn(1, MAX_MONTHS) - 1).toLong()) to last
    }

    /** Any From..To months, for example Jan to Jul, or one month with From = To. */
    fun setCustomRange(first: YearMonth, last: YearMonth) {
        if (last.isBefore(first)) return
        val capped = if (java.time.temporal.ChronoUnit.MONTHS.between(first, last) >= MAX_MONTHS) last.minusMonths((MAX_MONTHS - 1).toLong()) else first
        range.value = capped to last
    }

    companion object {
        const val MAX_MONTHS = 60

        fun factory(container: AppContainer) = viewModelFactory {
            initializer { InsightsViewModel(container.goalRepository, container.settingsRepository) }
        }
    }
}
