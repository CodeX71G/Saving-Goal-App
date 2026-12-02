package com.practice.goaltracker.ui.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.practice.goaltracker.AppContainer
import com.practice.goaltracker.data.repository.GoalRepository
import com.practice.goaltracker.data.settings.SettingsRepository
import com.practice.goaltracker.domain.ReminderKind
import com.practice.goaltracker.domain.ReminderPlanner
import com.practice.goaltracker.ui.components.GoalRowUi
import com.practice.goaltracker.ui.home.toRow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.LocalDateTime

/** One line of the Reminders list: when it fires, what kind, and the goal row. */
data class ReminderItem(
    val key: String,
    val kind: ReminderKind,
    val date: LocalDate,
    val row: GoalRowUi,
)

data class RemindersUiState(
    val isLoading: Boolean = true,
    val today: LocalDate = LocalDate.now(),
    val items: List<ReminderItem> = emptyList(),
)

class RemindersViewModel(
    private val goals: GoalRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    val uiState: StateFlow<RemindersUiState> = combine(
        goals.observeActiveGoals(),
        goals.observeEntriesBetween(LocalDate.now(), LocalDate.now()),
        settings.settings,
    ) { active, entriesToday, appSettings ->
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        // Today's reminders are gone once the reminder time has passed.
        val includeToday = now.toLocalTime().isBefore(ReminderPlanner.REMINDER_TIME)
        val plan = ReminderPlanner.plan(
            goals = active,
            depositedToday = entriesToday.map { it.goalId }.toSet(),
            today = today,
            includeToday = includeToday,
        )
        RemindersUiState(
            isLoading = false,
            today = today,
            items = plan.map {
                ReminderItem(
                    key = "${it.goal.id}-${it.kind}-${it.date}",
                    kind = it.kind,
                    date = it.date,
                    row = it.goal.toRow(appSettings.currencyCode, today),
                )
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RemindersUiState())

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { RemindersViewModel(container.goalRepository, container.settingsRepository) }
        }
    }
}
