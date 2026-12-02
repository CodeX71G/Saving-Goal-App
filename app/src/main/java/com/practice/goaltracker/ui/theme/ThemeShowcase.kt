package com.practice.goaltracker.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.practice.goaltracker.R

/**
 * Developer screen for step 2: shows every color and text style of the theme.
 * The real app shell (step 6) replaces it in MainActivity.
 */
@Composable
fun ThemeShowcase(
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val goal = GoalTheme.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(scheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.theme_title),
                style = MaterialTheme.typography.headlineMedium,
                color = scheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.theme_dark),
                style = MaterialTheme.typography.titleSmall,
                color = goal.mute,
            )
            Spacer(Modifier.width(12.dp))
            Switch(checked = dark, onCheckedChange = onDarkChange)
        }

        header()

        Section(stringResource(R.string.theme_colors)) {
            SwatchGrid(
                listOf(
                    "background" to scheme.background,
                    "card" to goal.card,
                    "ink" to scheme.onBackground,
                    "mute" to goal.mute,
                    "line" to goal.line,
                    "key" to goal.key,
                    "primary" to scheme.primary,
                    "onPrimary" to scheme.onPrimary,
                    "lime" to goal.lime,
                    "onLime" to goal.onLime,
                    "error" to scheme.error,
                    "navBar" to goal.navBar,
                )
            )
        }

        Section(stringResource(R.string.theme_jars)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TintSample(stringResource(R.string.tint_sage), goal.sage, 0.65f, Modifier.weight(1f))
                TintSample(stringResource(R.string.tint_sand), goal.sand, 0.57f, Modifier.weight(1f))
                TintSample(stringResource(R.string.tint_sky), goal.sky, 0.34f, Modifier.weight(1f))
                TintSample(stringResource(R.string.tint_blush), goal.blush, 0.80f, Modifier.weight(1f))
            }
        }

        Section(stringResource(R.string.theme_gold)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Coin(size = 44)
                Spacer(Modifier.width(6.dp))
                val g = goal.gold
                listOf(g.highlight, g.light, g.mid, g.rim, g.deep, g.shadow).forEach { c ->
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(c)
                    )
                }
            }
        }

        Section(stringResource(R.string.theme_status)) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Text(stringResource(R.string.status_behind), style = MaterialTheme.typography.labelMedium, color = goal.behind)
                Text(stringResource(R.string.status_on_track), style = MaterialTheme.typography.labelMedium, color = goal.onTrack)
                Text(stringResource(R.string.status_ahead), style = MaterialTheme.typography.labelMedium, color = goal.ahead)
            }
        }

        Section(stringResource(R.string.theme_bar)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(goal.navBar)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NavLabel(stringResource(R.string.nav_goals), active = true)
                NavLabel(stringResource(R.string.nav_insights), active = false)
                NavLabel(stringResource(R.string.nav_calendar), active = false)
                NavLabel(stringResource(R.string.nav_settings), active = false)
            }
        }

        Section(stringResource(R.string.theme_type)) {
            val t = MaterialTheme.typography
            val amount = stringResource(R.string.theme_sample_amount)
            val name = stringResource(R.string.theme_sample_name)
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                TypeSample("displayLarge 52", t.displayLarge, amount)
                TypeSample("displayMedium 40", t.displayMedium, amount)
                TypeSample("displaySmall 34", t.displaySmall, amount)
                TypeSample("headlineLarge 30", t.headlineLarge, name)
                TypeSample("headlineMedium 22", t.headlineMedium, name)
                TypeSample("headlineSmall 20", t.headlineSmall, name)
                TypeSample("titleLarge 17", t.titleLarge, name)
                TypeSample("titleMedium 16", t.titleMedium, name)
                TypeSample("titleSmall 15", t.titleSmall, name)
                TypeSample("bodyLarge 15", t.bodyLarge, name)
                TypeSample("bodyMedium 14", t.bodyMedium, name)
                TypeSample("bodySmall 13", t.bodySmall, name)
                TypeSample("labelLarge 13", t.labelLarge, name)
                TypeSample("labelMedium 12", t.labelMedium, name)
                TypeSample("labelSmall 12", t.labelSmall, name)
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = GoalTheme.colors.mute,
        )
        content()
    }
}

@Composable
private fun SwatchGrid(items: List<Pair<String, Color>>) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        items.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (name, color) ->
                    Swatch(name, color, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun Swatch(name: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(color)
                .border(1.dp, GoalTheme.colors.line, MaterialTheme.shapes.medium)
        )
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = color.hex(),
            style = MaterialTheme.typography.labelSmall,
            color = GoalTheme.colors.mute,
        )
    }
}

@Composable
private fun TintSample(name: String, tint: JarTint, level: Float, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(tint.background)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .size(width = 34.dp, height = 42.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(tint.background)
                .border(1.5.dp, tint.fill, MaterialTheme.shapes.extraSmall),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(level)
                    .background(tint.fill)
            )
        }
        Text(text = name, style = MaterialTheme.typography.labelMedium, color = tint.ink)
    }
}

@Composable
private fun Coin(size: Int) {
    val g = GoalTheme.colors.gold
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(g.highlight, g.light, g.mid, g.deep)))
            .border(2.dp, g.rim, CircleShape)
            .padding(7.dp)
            .border(1.dp, g.shadow.copy(alpha = 0.5f), CircleShape)
    )
}

@Composable
private fun NavLabel(text: String, active: Boolean) {
    val goal = GoalTheme.colors
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = if (active) goal.navContent else goal.navContentMuted,
        modifier = Modifier
            .clip(PillShape)
            .background(if (active) goal.navActivePill else Color.Transparent)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}

@Composable
private fun TypeSample(label: String, style: TextStyle, sample: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = GoalTheme.colors.mute,
        )
        Text(
            text = sample,
            style = style,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun Color.hex(): String = "#%06X".format(toArgb() and 0xFFFFFF)

@PreviewLightDark
@Composable
private fun ThemeShowcasePreview() {
    GoalTrackerTheme {
        Surface {
            ThemeShowcase(dark = isSystemInDarkTheme(), onDarkChange = {})
        }
    }
}
