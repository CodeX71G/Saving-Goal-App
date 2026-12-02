package com.practice.goaltracker.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** One jar tint: soft background, the fill level color, and text/icon color on it. */
@Immutable
data class JarTint(
    val background: Color,
    val fill: Color,
    val ink: Color,
)

/** The four tints a goal can pick. Stored in the database by [JarTintKey.name]. */
enum class JarTintKey { Sage, Sand, Sky, Blush }

/** Gold coin shades, from brightest highlight to the darkest shadow. */
@Immutable
data class GoldCoinColors(
    val highlight: Color,
    val light: Color,
    val mid: Color,
    val rim: Color,
    val deep: Color,
    val shadow: Color,
    val edge: Color,
    val drop: Color,
)

/** Colors that Material 3's ColorScheme has no slot for. */
@Immutable
data class GoalColors(
    val card: Color,
    val line: Color,
    val mute: Color,
    val key: Color,
    val lime: Color,
    val onLime: Color,
    val navBar: Color,
    val navContent: Color,
    val navContentMuted: Color,
    val navActivePill: Color,
    val behind: Color,
    val onTrack: Color,
    val ahead: Color,
    val sage: JarTint,
    val sand: JarTint,
    val sky: JarTint,
    val blush: JarTint,
    val gold: GoldCoinColors,
    val isDark: Boolean,
) {
    fun tint(key: JarTintKey): JarTint = when (key) {
        JarTintKey.Sage -> sage
        JarTintKey.Sand -> sand
        JarTintKey.Sky -> sky
        JarTintKey.Blush -> blush
    }
}

private val Gold = GoldCoinColors(
    highlight = GoldHighlight,
    light = GoldLight,
    mid = GoldMid,
    rim = GoldRim,
    deep = GoldDeep,
    shadow = GoldShadow,
    edge = GoldEdge,
    drop = GoldDrop,
)

internal val LightGoalColors = GoalColors(
    card = CardLight,
    line = LineLight,
    mute = MuteLight,
    key = KeyLight,
    lime = LimeLight,
    onLime = OnLime,
    navBar = NavBarLight,
    navContent = NavContent,
    navContentMuted = NavContent.copy(alpha = 0.72f),
    navActivePill = NavContent.copy(alpha = 0.18f),
    behind = ErrorLight,
    onTrack = MuteLight,
    ahead = SageInkLight,
    sage = JarTint(SageBgLight, SageFillLight, SageInkLight),
    sand = JarTint(SandBgLight, SandFillLight, SandInkLight),
    sky = JarTint(SkyBgLight, SkyFillLight, SkyInkLight),
    blush = JarTint(BlushBgLight, BlushFillLight, BlushInkLight),
    gold = Gold,
    isDark = false,
)

internal val DarkGoalColors = GoalColors(
    card = CardDark,
    line = LineDark,
    mute = MuteDark,
    key = KeyDark,
    lime = LimeDark,
    onLime = OnLime,
    navBar = NavBarDark,
    navContent = NavContent,
    navContentMuted = NavContent.copy(alpha = 0.72f),
    navActivePill = NavContent.copy(alpha = 0.16f),
    behind = ErrorDark,
    onTrack = MuteDark,
    ahead = SageInkDark,
    sage = JarTint(SageBgDark, SageFillDark, SageInkDark),
    sand = JarTint(SandBgDark, SandFillDark, SandInkDark),
    sky = JarTint(SkyBgDark, SkyFillDark, SkyInkDark),
    blush = JarTint(BlushBgDark, BlushFillDark, BlushInkDark),
    gold = Gold,
    isDark = true,
)

internal val LocalGoalColors = staticCompositionLocalOf { LightGoalColors }
