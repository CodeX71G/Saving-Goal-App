package com.practice.goaltracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Height of the bottom bar (with the system navigation bar). Set once by AppShell. */
val LocalBarPadding = compositionLocalOf { 0.dp }

/**
 * One frame for every tab screen. The content fills the whole screen and scrolls
 * underneath the header (top) and the bottom bar. [content] gets the space to keep
 * clear: use it as padding INSIDE the scrolling list, so the first item starts
 * below the header and the last item can scroll up above the bar.
 * The status bar inset is applied here, once, from the phone's real insets.
 */
@Composable
fun ScreenFrame(
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (top: Dp, bottom: Dp) -> Unit,
) {
    val density = LocalDensity.current
    var headerPx by remember { mutableIntStateOf(0) }
    val top = with(density) { headerPx.toDp() }
    Box(modifier.fillMaxSize()) {
        content(top, LocalBarPadding.current)
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                // Solid: nothing from the list may show through the header.
                .background(MaterialTheme.colorScheme.background)
                .onSizeChanged { headerPx = it.height }
                .statusBarsPadding(),
        ) {
            header()
        }
    }
}
