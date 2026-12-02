package com.practice.goaltracker.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = BrandLight,
    onPrimary = OnBrandLight,
    primaryContainer = SageBgLight,
    onPrimaryContainer = SageInkLight,
    inversePrimary = BrandDark,
    secondary = LimeLight,
    onSecondary = OnLime,
    secondaryContainer = LimeLight,
    onSecondaryContainer = OnLime,
    tertiary = SandInkLight,
    onTertiary = CardLight,
    tertiaryContainer = SandBgLight,
    onTertiaryContainer = SandInkLight,
    background = Paper,
    onBackground = InkLight,
    surface = Paper,
    onSurface = InkLight,
    surfaceVariant = KeyLight,
    onSurfaceVariant = MuteLight,
    surfaceTint = Paper,
    inverseSurface = InkLight,
    inverseOnSurface = InkDark,
    error = ErrorLight,
    onError = CardLight,
    errorContainer = BlushBgLight,
    onErrorContainer = ErrorLight,
    outline = OutlineLight,
    outlineVariant = LineLight,
    surfaceBright = CardLight,
    surfaceDim = LineLight,
    surfaceContainerLowest = CardLight,
    surfaceContainerLow = CardLight,
    surfaceContainer = ContainerLight,
    surfaceContainerHigh = KeyLight,
    surfaceContainerHighest = LineLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = BrandDark,
    onPrimary = OnBrandDark,
    primaryContainer = SageFillDark,
    onPrimaryContainer = SageInkDark,
    inversePrimary = BrandLight,
    secondary = LimeDark,
    onSecondary = OnLime,
    secondaryContainer = LimeDark,
    onSecondaryContainer = OnLime,
    tertiary = SandInkDark,
    onTertiary = SandBgDark,
    tertiaryContainer = SandFillDark,
    onTertiaryContainer = SandInkDark,
    background = Night,
    onBackground = InkDark,
    surface = Night,
    onSurface = InkDark,
    surfaceVariant = KeyDark,
    onSurfaceVariant = MuteDark,
    surfaceTint = Night,
    inverseSurface = InkDark,
    inverseOnSurface = InkLight,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = BlushFillDark,
    onErrorContainer = ErrorDark,
    outline = OutlineDark,
    outlineVariant = LineDark,
    surfaceBright = KeyDark,
    surfaceDim = Night,
    surfaceContainerLowest = Night,
    surfaceContainerLow = CardDark,
    surfaceContainer = ContainerDark,
    surfaceContainerHigh = KeyDark,
    surfaceContainerHighest = LineDark,
)

/**
 * The app theme. Dynamic color (wallpaper colors) is off on purpose:
 * the app always uses its own green and paper palette.
 *
 * [darkTheme] follows the phone for now. Step 16 (Settings) will pass the
 * user's choice of System, Light or Dark in here.
 */
@Composable
fun GoalTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val goalColors = if (darkTheme) DarkGoalColors else LightGoalColors

    // Edge-to-edge is turned on in MainActivity. Here we only keep the status bar
    // and navigation bar icons readable when the app theme differs from the phone's.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalGoalColors provides goalColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content,
        )
    }
}

/** Short way to reach the app's extra colors: `GoalTheme.colors.card`. */
object GoalTheme {
    val colors: GoalColors
        @Composable
        @ReadOnlyComposable
        get() = LocalGoalColors.current
}
