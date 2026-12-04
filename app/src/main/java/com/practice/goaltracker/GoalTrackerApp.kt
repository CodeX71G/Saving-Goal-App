package com.practice.goaltracker

import android.app.Application
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class GoalTrackerApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        // Room only creates the file on first use. Open it once, off the main thread,
        // so the database exists from the first launch.
        container.applicationScope.launch(Dispatchers.IO) {
            val db = container.database.openHelper.writableDatabase
            Log.d(TAG, "Database ready: ${db.path}")
        }

        // Keep the home-screen widget in step with the goals.
        container.applicationScope.launch {
            kotlinx.coroutines.flow.combine(
                container.goalRepository.observeActiveGoals(),
                container.settingsRepository.settings,
            ) { goals, settings -> goals.firstOrNull() to settings.currencyCode }
                .distinctUntilChanged()
                .collect { (goal, currency) ->
                    com.practice.goaltracker.widget.GoalWidgetProvider.refresh(this@GoalTrackerApp, goal, currency)
                }
        }

        // Milestones already reached before this version are stored quietly, so they never pop up.
        container.applicationScope.launch(Dispatchers.IO) {
            runCatching { container.milestones.baseline() }
                .onFailure { Log.e("Milestones", "baseline failed", it) }
        }

        // Keep the daily reminder job in step with the saved on/off choice.
        container.applicationScope.launch {
            val saved = container.settingsRepository.settings.first()
            container.reminderScheduler.sync(saved.remindersEnabled, saved.reminderTime)
            // Opening the app also posts today's reminder if the alarm did not get through.
            com.practice.goaltracker.reminders.ReminderRunner.catchUp(this@GoalTrackerApp)
        }
    }

    private companion object {
        const val TAG = "GoalTrackerApp"
    }
}
