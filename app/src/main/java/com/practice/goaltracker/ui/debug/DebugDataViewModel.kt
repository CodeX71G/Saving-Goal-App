package com.practice.goaltracker.ui.debug

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.practice.goaltracker.GoalTrackerApp
import com.practice.goaltracker.data.repository.GoalRepository
import com.practice.goaltracker.data.settings.SettingsRepository
import com.practice.goaltracker.domain.Goal
import com.practice.goaltracker.domain.GoalDraft
import com.practice.goaltracker.ui.theme.JarTintKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.random.Random

data class DebugDataState(
    val active: List<Goal> = emptyList(),
    val completedCount: Int = 0,
    val currencyCode: String = "USD",
)

/** Developer only (step 4): proves the repository and settings work. Removed in step 6. */
class DebugDataViewModel(
    private val goals: GoalRepository,
    settings: SettingsRepository,
) : ViewModel() {

    val state: StateFlow<DebugDataState> = combine(
        goals.observeActiveGoals(),
        goals.observeCompletedGoals(),
        settings.settings,
    ) { active, completed, appSettings ->
        DebugDataState(active, completed.size, appSettings.currencyCode)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DebugDataState())

    /** Adds a goal with a random target and deadline, and one deposit below the target. */
    fun addSampleGoal(name: String) {
        viewModelScope.launch {
            val today = LocalDate.now()
            val target = Random.nextLong(5, 51) * 100_00 // 500 to 5,000, in cents
            val id = goals.createGoal(
                GoalDraft(
                    name = name,
                    targetMinor = target,
                    startDate = today.minusDays(Random.nextLong(0, 60)),
                    endDate = today.plusDays(Random.nextLong(20, 300)),
                    jarTint = JarTintKey.entries.random().name,
                )
            )
            goals.addEntry(id, target * Random.nextLong(10, 90) / 100, today, note = null)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as GoalTrackerApp).container
                DebugDataViewModel(container.goalRepository, container.settingsRepository)
            }
        }
    }
}
