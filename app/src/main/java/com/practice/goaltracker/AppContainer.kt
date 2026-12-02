package com.practice.goaltracker

import android.content.Context
import com.practice.goaltracker.data.local.GoalDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Holds the app's single instances. Built once in [GoalTrackerApp].
 * Step 4 adds GoalRepository and SettingsRepository here.
 */
class AppContainer(context: Context) {

    /** Lives as long as the app process; for work that must not stop with a screen. */
    val applicationScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: GoalDatabase by lazy { GoalDatabase.create(context) }
}
