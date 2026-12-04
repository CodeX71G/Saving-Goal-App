package com.practice.goaltracker

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.practice.goaltracker.data.local.GoalDatabase
import com.practice.goaltracker.data.repository.GoalRepository
import com.practice.goaltracker.data.repository.RoomGoalRepository
import com.practice.goaltracker.data.settings.DataStoreSettingsRepository
import com.practice.goaltracker.data.settings.SettingsRepository
import com.practice.goaltracker.reminders.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Holds the app's single instances. Built once in [GoalTrackerApp].
 * ViewModels get [goalRepository] and [settingsRepository] from here, never the database.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    /** Lives as long as the app process; for work that must not stop with a screen. */
    val applicationScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: GoalDatabase by lazy { GoalDatabase.create(appContext) }

    val goalRepository: GoalRepository by lazy { RoomGoalRepository(database) }

    private val settingsDataStore: DataStore<Preferences> by lazy {
        PreferenceDataStoreFactory.create(
            produceFile = { appContext.preferencesDataStoreFile(DataStoreSettingsRepository.FILE_NAME) },
        )
    }

    val settingsRepository: SettingsRepository by lazy { DataStoreSettingsRepository(settingsDataStore) }

    val backupManager: com.practice.goaltracker.data.backup.BackupManager by lazy {
        com.practice.goaltracker.data.backup.BackupManager(database, settingsRepository)
    }

    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(appContext) }

    /** Decides when a milestone celebration shows. */
    val milestones: com.practice.goaltracker.milestones.MilestoneTracker by lazy {
        com.practice.goaltracker.milestones.MilestoneTracker(appContext, database, goalRepository, settingsRepository)
    }
}
