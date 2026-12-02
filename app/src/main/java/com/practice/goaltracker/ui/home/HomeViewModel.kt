package com.practice.goaltracker.ui.home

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
import com.practice.goaltracker.ui.components.GoalRowUi
import com.practice.goaltracker.ui.debug.addSampleGoals
import com.practice.goaltracker.ui.theme.JarTintKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale

enum class HomeTab { Active, Completed }

/** What the Home screen draws. [isLoading] is true only until the first database answer. */
data class HomeUiState(
    val isLoading: Boolean = true,
    val tab: HomeTab = HomeTab.Active,
    val activeCount: Int = 0,
    val completedCount: Int = 0,
    val rows: List<GoalRowUi> = emptyList(),
)

class HomeViewModel(
    private val goals: GoalRepository,
    settings: SettingsRepository,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(HomeTab.Active)

    val uiState: StateFlow<HomeUiState> = combine(
        goals.observeActiveGoals(),
        goals.observeCompletedGoals(),
        settings.settings,
        selectedTab,
    ) { active, completed, appSettings, tab ->
        val today = LocalDate.now()
        val shown = if (tab == HomeTab.Active) active else completed
        HomeUiState(
            isLoading = false,
            tab = tab,
            activeCount = active.size,
            completedCount = completed.size,
            rows = shown.map { it.toRow(appSettings.currencyCode, today) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun selectTab(tab: HomeTab) {
        selectedTab.value = tab
    }

    /** TEMPORARY: inserts demo goals so Home has something to show before step 9. */
    fun addDemoGoals() {
        viewModelScope.launch { addSampleGoals(goals) }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { HomeViewModel(container.goalRepository, container.settingsRepository) }
        }
    }
}

private fun Goal.toRow(currencyCode: String, today: LocalDate): GoalRowUi {
    val progress = GoalProgress.of(this, today)
    val tint = runCatching { JarTintKey.valueOf(jarTint) }.getOrDefault(JarTintKey.Sage)
    return GoalRowUi(
        id = id,
        name = name,
        tint = tint,
        fill = progress.fraction,
        todayFraction = progress.todayFraction,
        status = progress.status,
        daysLeft = progress.daysLeft,
        isOverdue = progress.isOverdue,
        isCompleted = isCompleted,
        reachedLabel = completedAt?.let(::shortDate).orEmpty(),
        savedText = money(savedMinor, currencyCode),
        targetText = money(targetMinor, currencyCode),
    )
}

private fun shortDate(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))

/** "$820" for whole amounts, "$820.50" when there are cents, like the canvas. */
private fun money(minor: Long, currencyCode: String): String {
    val digits = MoneyFormat.fractionDigits(currencyCode)
    var unit = 1L
    repeat(digits) { unit *= 10L }
    val shownDigits = if (minor % unit == 0L) 0 else digits
    val formatter = NumberFormat.getCurrencyInstance(Locale.getDefault())
    runCatching { formatter.currency = Currency.getInstance(currencyCode) }
    formatter.minimumFractionDigits = shownDigits
    formatter.maximumFractionDigits = shownDigits
    return formatter.format(BigDecimal.valueOf(minor, digits))
}
