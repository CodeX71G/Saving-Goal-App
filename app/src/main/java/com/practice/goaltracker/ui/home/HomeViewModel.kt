package com.practice.goaltracker.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.practice.goaltracker.AppContainer
import com.practice.goaltracker.data.repository.GoalRepository
import com.practice.goaltracker.data.settings.SettingsRepository
import com.practice.goaltracker.data.settings.ThemeMode
import com.practice.goaltracker.domain.Goal
import com.practice.goaltracker.domain.GoalProgress
import com.practice.goaltracker.domain.GoalStatus
import com.practice.goaltracker.domain.MoneyFormat
import com.practice.goaltracker.ui.components.GoalRowUi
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

enum class HomeTab { Active, Completed, Archived }

/** What the Home screen draws. [isLoading] is true only until the first database answer. */
data class HomeUiState(
    val isLoading: Boolean = true,
    val tab: HomeTab = HomeTab.Active,
    val activeCount: Int = 0,
    val completedCount: Int = 0,
    val archivedCount: Int = 0,
    val rows: List<GoalRowUi> = emptyList(),
)

class HomeViewModel(
    private val goals: GoalRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(HomeTab.Active)

    /** Saves the order the user dragged the goals into. */
    fun reorder(orderedIds: List<String>) {
        viewModelScope.launch { goals.reorderGoals(orderedIds) }
    }

    /** Soft delete from a swipe; [onDone] lets the shell offer Undo. */
    fun deleteGoal(id: String, onDone: () -> Unit) {
        viewModelScope.launch {
            goals.deleteGoal(id)
            onDone()
        }
    }

    fun setArchived(id: String, archived: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            goals.setArchived(id, archived)
            onDone()
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        goals.observeActiveGoals(),
        goals.observeCompletedGoals(),
        goals.observeArchivedGoals(),
        settings.settings,
        selectedTab,
    ) { active, completed, archived, appSettings, tab ->
        val today = LocalDate.now()
        val shown = when (tab) {
            HomeTab.Active -> active
            HomeTab.Completed -> completed
            HomeTab.Archived -> archived
        }
        HomeUiState(
            isLoading = false,
            tab = tab,
            activeCount = active.size,
            completedCount = completed.size,
            archivedCount = archived.size,
            rows = shown.map { it.toRow(appSettings.currencyCode, today) },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HomeUiState())

    fun selectTab(tab: HomeTab) {
        selectedTab.value = tab
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { HomeViewModel(container.goalRepository, container.settingsRepository) }
        }
    }
}

internal fun Goal.toRow(currencyCode: String, today: LocalDate): GoalRowUi {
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
        hasDeadline = progress.hasDeadline,
        isCompleted = isCompleted,
        reachedLabel = completedAt?.let(::shortDate).orEmpty(),
        savedText = money(savedMinor, currencyCode),
        targetText = money(targetMinor, currencyCode),
        // Money still to save, like "$49,000 left". Colour still follows ahead / behind.
        statusText = money((targetMinor - savedMinor).coerceAtLeast(0L), currencyCode) + " left",
    )
}

private fun shortDate(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))

/** Short money for tight spots: "$527K", "$1.2M". Small amounts stay in full, like "$820". */
internal fun compactMoney(minor: Long, currencyCode: String): String {
    val digits = MoneyFormat.fractionDigits(currencyCode)
    var unit = 1L
    repeat(digits) { unit *= 10L }
    val major = minor / unit.toDouble()
    val abs = Math.abs(major)
    val (value, suffix) = when {
        abs >= 1_000_000_000 -> major / 1_000_000_000 to "B"
        abs >= 1_000_000 -> major / 1_000_000 to "M"
        abs >= 10_000 -> major / 1_000 to "K"
        else -> return money(minor, currencyCode)
    }
    val text = if (Math.abs(value) >= 100 || value == Math.floor(value)) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.1f", value).trimEnd('0').trimEnd('.')
    }
    return MoneyFormat.symbol(currencyCode) + text + suffix
}

/** "$820" for whole amounts, "$820.50" when there are cents, like the canvas. */
internal fun money(minor: Long, currencyCode: String): String {
    val digits = MoneyFormat.fractionDigits(currencyCode)
    var unit = 1L
    repeat(digits) { unit *= 10L }
    val shownDigits = if (minor % unit == 0L) 0 else digits
    val formatter = MoneyFormat.currencyFormatter(currencyCode)
    formatter.minimumFractionDigits = shownDigits
    formatter.maximumFractionDigits = shownDigits
    return formatter.format(BigDecimal.valueOf(minor, digits))
}
