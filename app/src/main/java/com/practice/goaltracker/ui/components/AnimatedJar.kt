package com.practice.goaltracker.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import com.practice.goaltracker.ui.theme.JarTintKey
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Plain holder read and written outside composition, so it never causes a recomposition. */
private class JarMemo(var lastSaved: Long, var dropFrom: Float) {
    var primed = false
}

/**
 * [Jar] whose fill eases to a new value instead of jumping. With [coinDrop] on, a deposit
 * (a rise in [savedMinor]) also drops one coin into the jar first.
 *
 * - The first value shown is never animated, so opening a screen does not replay anything.
 * - [ready] false means "still loading": values are applied without animation.
 * - [paused] true holds the old picture, for example while a sheet covers the jar; the
 *   animation plays when it turns false again.
 * - Nothing animates when the system animation scale is off.
 *
 * The animated values are read inside the draw block, so a frame only redraws the jar and
 * never recomposes anything.
 */
@Composable
fun AnimatedJar(
    fill: Float,
    tint: JarTintKey,
    modifier: Modifier = Modifier,
    width: Dp = JarDefaults.SmallWidth,
    bodyHeight: Dp = JarDefaults.SmallBodyHeight,
    expected: Float? = null,
    savedMinor: Long = 0L,
    coinDrop: Boolean = false,
    ready: Boolean = true,
    paused: Boolean = false,
) {
    val reduced = rememberReducedMotion()
    val shownFill = remember { Animatable(fill) }
    val drop = remember { Animatable(1f) }
    val memo = remember { JarMemo(savedMinor, fill) }

    LaunchedEffect(fill, savedMinor, ready, paused, reduced) {
        if (!ready) {
            shownFill.snapTo(fill)
            memo.lastSaved = savedMinor
            return@LaunchedEffect
        }
        if (!memo.primed) {
            memo.primed = true
            shownFill.snapTo(fill)
            memo.lastSaved = savedMinor
            return@LaunchedEffect
        }
        if (paused) return@LaunchedEffect

        val deposited = coinDrop && savedMinor > memo.lastSaved
        memo.lastSaved = savedMinor

        if (reduced) {
            drop.snapTo(1f)
            shownFill.snapTo(fill)
        } else if (deposited && fill > shownFill.value) {
            memo.dropFrom = shownFill.value
            drop.snapTo(0f)
            coroutineScope {
                launch { drop.animateTo(1f, tween(DROP_MILLIS, easing = LinearEasing)) }
                launch {
                    // The pile starts rising just as the coin touches it
                    delay(RISE_DELAY_MILLIS)
                    shownFill.animateTo(fill, tween(RISE_MILLIS, easing = FastOutSlowInEasing))
                }
            }
        } else {
            drop.snapTo(1f)
            shownFill.animateTo(fill, tween(EASE_MILLIS, easing = FastOutSlowInEasing))
        }
    }

    JarCanvas(
        fill = { shownFill.value },
        tint = tint,
        modifier = modifier,
        width = width,
        bodyHeight = bodyHeight,
        expected = expected,
        dropProgress = { drop.value },
        dropFromFill = { memo.dropFrom },
    )
}

private const val DROP_MILLIS = 1000
private const val RISE_DELAY_MILLIS = 480L
private const val RISE_MILLIS = 560
private const val EASE_MILLIS = 450

/** True when the user turned system animations off (Developer options or accessibility). */
@Composable
private fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}
