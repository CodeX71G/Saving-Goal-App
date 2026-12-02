package com.practice.goaltracker.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.practice.goaltracker.ui.theme.GoalTheme
import com.practice.goaltracker.ui.theme.GoalTrackerTheme

/** Snackbar host in the bottom-bar green, with a lime action word. Used for "Deleted X  Undo". */
@Composable
fun UndoSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    val colors = GoalTheme.colors
    SnackbarHost(hostState, modifier) { data ->
        Snackbar(
            snackbarData = data,
            shape = RoundedCornerShape(18.dp),
            containerColor = colors.navBar,
            contentColor = colors.navContent,
            actionColor = colors.lime,
        )
    }
}

@Composable
private fun PreviewSnackbar() {
    val colors = GoalTheme.colors
    Box(Modifier.padding(16.dp)) {
        Snackbar(
            shape = RoundedCornerShape(18.dp),
            containerColor = colors.navBar,
            contentColor = colors.navContent,
            action = { TextButton(onClick = {}) { Text("Undo", color = colors.lime) } },
        ) { Text("Deleted Wedding fund") }
    }
}

@Preview(name = "Light", showBackground = true, backgroundColor = 0xFFF2EFE8)
@Composable
private fun UndoSnackbarLightPreview() {
    GoalTrackerTheme(darkTheme = false) { PreviewSnackbar() }
}

@Preview(name = "Dark", showBackground = true, backgroundColor = 0xFF0F1311, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun UndoSnackbarDarkPreview() {
    GoalTrackerTheme(darkTheme = true) { PreviewSnackbar() }
}
