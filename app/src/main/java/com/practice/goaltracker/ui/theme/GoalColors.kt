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

/** The tints a goal can pick. Stored in the database by [JarTintKey.name]. */
enum class JarTintKey { Sage, Sand, Sky, Blush, Mint, Teal, Lemon, Peach, Coral, Rose, Lilac, Slate }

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
    val extraTints: Map<JarTintKey, JarTint> = emptyMap(),
) {
    fun tint(key: JarTintKey): JarTint = when (key) {
        JarTintKey.Sage -> sage
        JarTintKey.Sand -> sand
        JarTintKey.Sky -> sky
        JarTintKey.Blush -> blush
        else -> extraTints[key] ?: sage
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
    extraTints = mapOf(
        JarTintKey.Mint to JarTint(MintBgLight, MintFillLight, MintInkLight),
        JarTintKey.Teal to JarTint(TealBgLight, TealFillLight, TealInkLight),
        JarTintKey.Lemon to JarTint(LemonBgLight, LemonFillLight, LemonInkLight),
        JarTintKey.Peach to JarTint(PeachBgLight, PeachFillLight, PeachInkLight),
        JarTintKey.Coral to JarTint(CoralBgLight, CoralFillLight, CoralInkLight),
        JarTintKey.Rose to JarTint(RoseBgLight, RoseFillLight, RoseInkLight),
        JarTintKey.Lilac to JarTint(LilacBgLight, LilacFillLight, LilacInkLight),
        JarTintKey.Slate to JarTint(SlateBgLight, SlateFillLight, SlateInkLight),
    ),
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
    extraTints = mapOf(
        JarTintKey.Mint to JarTint(MintBgDark, MintFillDark, MintInkDark),
        JarTintKey.Teal to JarTint(TealBgDark, TealFillDark, TealInkDark),
        JarTintKey.Lemon to JarTint(LemonBgDark, LemonFillDark, LemonInkDark),
        JarTintKey.Peach to JarTint(PeachBgDark, PeachFillDark, PeachInkDark),
        JarTintKey.Coral to JarTint(CoralBgDark, CoralFillDark, CoralInkDark),
        JarTintKey.Rose to JarTint(RoseBgDark, RoseFillDark, RoseInkDark),
        JarTintKey.Lilac to JarTint(LilacBgDark, LilacFillDark, LilacInkDark),
        JarTintKey.Slate to JarTint(SlateBgDark, SlateFillDark, SlateInkDark),
    ),
)

/** Green for money in, red for money out, whatever the jar colour is. Mixed a little with the jar's ink. */
object MoneyColors {
    private val GreenLight = Color(0xFF2E7D4F)
    private val GreenDark = Color(0xFF3FA06A)
    private val RedLight = Color(0xFFC0392B)
    private val RedDark = Color(0xFFE0645A)

    fun signalGreen(dark: Boolean): Color = if (dark) GreenDark else GreenLight
    fun signalRed(dark: Boolean): Color = if (dark) RedDark else RedLight

    fun add(tint: JarTint, dark: Boolean): Color =
        androidx.compose.ui.graphics.lerp(if (dark) GreenDark else GreenLight, tint.ink, 0.12f)

    fun out(tint: JarTint, dark: Boolean): Color =
        androidx.compose.ui.graphics.lerp(if (dark) RedDark else RedLight, tint.ink, 0.12f)
}

internal val LocalGoalColors = staticCompositionLocalOf { LightGoalColors }
