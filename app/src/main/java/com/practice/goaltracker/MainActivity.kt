package com.practice.goaltracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.practice.goaltracker.ui.navigation.AppShell
import com.practice.goaltracker.ui.theme.GoalTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Follows the phone's light/dark mode. Step 16 (Settings) adds the user's choice.
            GoalTrackerTheme {
                AppShell()
            }
        }
    }
}
