package com.practice.goaltracker

import android.app.Application
import android.util.Log
import kotlinx.coroutines.Dispatchers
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
    }

    private companion object {
        const val TAG = "GoalTrackerApp"
    }
}
