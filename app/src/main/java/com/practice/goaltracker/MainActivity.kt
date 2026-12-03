package com.practice.goaltracker

import android.os.Bundle
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import com.practice.goaltracker.ui.lock.LockScreen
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

    /** False until the user passes the phone's screen lock; only matters when App lock is on. */
    private var unlocked by mutableStateOf(false)
    private var stoppedAt = 0L
    private var lockEnabled = false

    override fun onStart() {
        super.onStart()
        // Lock again if the app was away for more than 15 seconds.
        if (lockEnabled && stoppedAt != 0L && SystemClock.elapsedRealtime() - stoppedAt > 15_000L) unlocked = false
    }

    override fun onStop() {
        super.onStop()
        stoppedAt = SystemClock.elapsedRealtime()
    }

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
            val lockOn by remember { settings.settings.map { it.appLockEnabled as Boolean? } }
                .collectAsStateWithLifecycle(initialValue = null)
            // Lock off: nothing to ask. Turning it on in Settings must not lock the user out at once.
            androidx.compose.runtime.LaunchedEffect(lockOn) {
                lockEnabled = lockOn == true
                if (lockOn == false) unlocked = true
            }
            GoalTrackerTheme(darkTheme = darkTheme) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    // The app is built underneath the lock page, so unlocking only fades the
                    // lock away and shows a screen that is already drawn (no jump).
                    if (lockOn != null) AppShell()
                    androidx.compose.animation.AnimatedVisibility(
                        visible = lockOn == true && !unlocked,
                        enter = androidx.compose.animation.EnterTransition.None,
                        exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(220)),
                    ) {
                        // Opaque, and it swallows touches meant for the app below.
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                                .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } },
                        ) {
                            LockScreen(onUnlocked = { unlocked = true })
                        }
                    }
                }
            }
        }
    }
}
