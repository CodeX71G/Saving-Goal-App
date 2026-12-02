package com.practice.goaltracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.practice.goaltracker.data.settings.ThemeMode
import com.practice.goaltracker.ui.navigation.AppShell
import com.practice.goaltracker.ui.theme.GoalTrackerTheme
import kotlinx.coroutines.flow.map

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Let the app colour reach under the 3-button navigation bar (no grey scrim).
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
        }
        val settings = (application as GoalTrackerApp).container.settingsRepository
        setContent {
            // The user's choice from Settings; "System" follows the phone.
            val themeMode by remember { settings.settings.map { it.themeMode } }
                .collectAsStateWithLifecycle(initialValue = ThemeMode.System)
            val darkTheme = when (themeMode) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            GoalTrackerTheme(darkTheme = darkTheme) {
                AppShell()
            }
        }
    }
}
