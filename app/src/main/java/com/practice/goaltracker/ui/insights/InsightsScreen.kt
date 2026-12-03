package com.practice.goaltracker.ui.insights

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.practice.goaltracker.ui.components.ScreenFrame
import com.practice.goaltracker.GoalTrackerApp
import com.practice.goaltracker.R
import com.practice.goaltracker.ui.components.CoinStack
import com.practice.goaltracker.ui.components.Jar
import com.practice.goaltracker.ui.theme.GoalTheme
import com.practice.goaltracker.ui.theme.GoalTrackerTheme
import com.practice.goaltracker.ui.theme.JarTintKey
import java.time.YearMonth
import java.util.Locale
import java.time.format.DateTimeFormatter

/** The Insights tab: coin stacks per month and what each goal has saved. */
@Composable
fun InsightsScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as GoalTrackerApp
    val viewModel: InsightsViewModel = viewModel(viewModelStoreOwner = androidx.activity.compose.LocalActivity.current as androidx.activity.ComponentActivity, factory = InsightsViewModel.factory(app.container))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    InsightsContent(
        state = state,
        onMonthClick = viewModel::selectMonth,
        onRangeChange = viewModel::setRange,
        onCustomRange = viewModel::setCustomRange,
        modifier = modifier,
    )
}

@Composable
fun InsightsContent(
    state: InsightsUiState,
    onMonthClick: (YearMonth) -> Unit,
    onRangeChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onCustomRange: (YearMonth, YearMonth) -> Unit = { _, _ -> },
) {
    val colors = GoalTheme.colors
    val sage = colors.sage.background
    val sand = colors.sand.background
    ScreenFrame(
        header = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.nav_insights),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                RangeButton(state, onRangeChange, onCustomRange)
            }
        },
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(sage.copy(alpha = 0.75f), Color.Transparent),
                        center = Offset(size.width * 0.1f, 0f),
                        radius = size.width * 0.8f,
                    ),
                )
                drawRect(
                    Brush.radialGradient(
                        listOf(sand.copy(alpha = 0.6f), Color.Transparent),
                        center = Offset(size.width * 0.95f, size.width * 0.25f),
                        radius = size.width * 0.6f,
                    ),
                )
            },
    ) { top, bottom ->
        if (!state.isLoading) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = top, bottom = bottom),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SavedCard(state, onMonthClick)
                if (state.goals.isNotEmpty()) ByGoalCard(state)
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun RangeButton(state: InsightsUiState, onRangeChange: (Int) -> Unit, onCustomRange: (YearMonth, YearMonth) -> Unit) {
    val months = state.rangeMonths
    var open by remember { mutableStateOf(false) }
    var custom by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .height(40.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(GoalTheme.colors.card)
                .clickable(role = Role.Button) { open = true }
                .padding(start = 16.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = if (state.isPreset) rangeLabel(months) else state.rangeText,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Icon(
                painter = painterResource(R.drawable.ic_expand_more),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(20.dp),
            )
        }
        if (custom) {
            CustomRangeDialog(
                first = state.rangeFirst,
                last = state.rangeLast,
                onDismiss = { custom = false },
                onPick = { from, to -> custom = false; onCustomRange(from, to) },
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.insights_range_custom)) },
                onClick = {
                    open = false
                    custom = true
                },
            )
            listOf(1, 3, 6, 12).forEach { option ->
                DropdownMenuItem(
                    text = { Text(rangeLabel(option)) },
                    onClick = {
                        open = false
                        onRangeChange(option)
                    },
                )
            }
        }
    }
}

@Composable
private fun rangeLabel(months: Int): String =
    if (months == 1) stringResource(R.string.insights_range_one) else stringResource(R.string.insights_range_months, months)

/** Pick a From month and a To month (same month is fine), each with its year. */
@Composable
private fun CustomRangeDialog(
    first: YearMonth,
    last: YearMonth,
    onDismiss: () -> Unit,
    onPick: (YearMonth, YearMonth) -> Unit,
) {
    var from by remember { mutableStateOf(first) }
    var to by remember { mutableStateOf(last) }
    val valid = !to.isBefore(from) && java.time.temporal.ChronoUnit.MONTHS.between(from, to) < InsightsViewModel.MAX_MONTHS
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.insights_range_custom_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MonthStepper(stringResource(R.string.insights_range_from), from, !valid) { from = it }
                MonthStepper(stringResource(R.string.insights_range_to), to, !valid) { to = it }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = { onPick(from, to) }) { Text(stringResource(R.string.action_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun MonthStepper(label: String, value: YearMonth, isError: Boolean, onChange: (YearMonth) -> Unit) {
    val formatter = remember { DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault()) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = GoalTheme.colors.mute,
            modifier = Modifier.width(48.dp),
        )
        StepButton(R.drawable.ic_chevron_left) { onChange(value.minusMonths(1)) }
        Text(
            text = value.format(formatter),
            style = MaterialTheme.typography.titleMedium,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(112.dp),
        )
        StepButton(R.drawable.ic_chevron_right) { onChange(value.plusMonths(1)) }
    }
}

@Composable
private fun StepButton(icon: Int, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun SavedCard(state: InsightsUiState, onMonthClick: (YearMonth) -> Unit) {
    val colors = GoalTheme.colors
    val dash = colors.line
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.card)
            .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 14.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.insights_saved),
                style = MaterialTheme.typography.titleSmall,
                color = colors.mute,
            )
            Text(text = state.rangeText, style = MaterialTheme.typography.bodySmall, color = colors.mute)
        }
        Text(
            text = state.totalText,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 2.dp),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .drawBehind {
                    val y = 0.5.dp.toPx()
                    drawLine(
                        color = dash,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())),
                    )
                }
                .padding(top = 8.dp)
                .height(170.dp)
                .then(if (state.bars.size > 6) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Up to 6 months share the width. More than that: fixed-width columns that scroll sideways.
            state.bars.forEach { bar ->
                MonthColumn(
                    bar,
                    onClick = { onMonthClick(bar.month) },
                    modifier = if (state.bars.size > 6) Modifier.width(60.dp) else Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MonthColumn(bar: MonthBar, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onBackground
    val labelColor = if (bar.selected) ink else GoalTheme.colors.mute
    val weight = if (bar.selected) FontWeight.Bold else FontWeight.Medium
    Column(
        modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(12.dp))
            .selectable(selected = bar.selected, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom),
    ) {
        Text(
            text = bar.amountText,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = weight,
            color = labelColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
        )
        CoinStack(
            coins = bar.coins,
            modifier = Modifier.graphicsLayer { alpha = if (bar.selected) 1f else 0.5f },
        )
        Text(
            text = bar.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (bar.selected) FontWeight.Bold else FontWeight.Normal,
            color = labelColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun ByGoalCard(state: InsightsUiState) {
    val colors = GoalTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.card)
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
    ) {
        Text(
            text = stringResource(R.string.insights_by_goal),
            style = MaterialTheme.typography.titleSmall,
            color = colors.mute,
            modifier = Modifier.padding(bottom = 2.dp),
        )
        state.goals.forEachIndexed { index, row ->
            if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
            GoalSavedLine(row)
        }
    }
}

@Composable
private fun GoalSavedLine(row: GoalSavedRow) {
    val colors = GoalTheme.colors
    val tint = colors.tint(row.tint)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier
                .size(width = 44.dp, height = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tint.background),
            contentAlignment = Alignment.Center,
        ) {
            Jar(fill = row.fill, tint = row.tint, width = 26.dp, bodyHeight = 28.dp)
        }
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = row.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = row.savedText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                )
            }
            Row(
                Modifier.padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(colors.key),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(row.fill.coerceIn(0f, 1f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(tint.ink),
                    )
                }
                Text(
                    text = "${row.percent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mute,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.width(32.dp),
                )
            }
        }
    }
}

private val PreviewState = InsightsUiState(
    isLoading = false,
    rangeMonths = 6,
    rangeText = "Jun – Nov",
    totalText = "$12,670",
    bars = listOf(
        MonthBar(YearMonth.of(2026, 6), "Jun", "$2,880", 17, false),
        MonthBar(YearMonth.of(2026, 7), "Jul", "$1,620", 10, false),
        MonthBar(YearMonth.of(2026, 8), "Aug", "$1,640", 10, false),
        MonthBar(YearMonth.of(2026, 9), "Sep", "$2,250", 13, false),
        MonthBar(YearMonth.of(2026, 10), "Oct", "$2,110", 12, false),
        MonthBar(YearMonth.of(2026, 11), "Nov", "$2,170", 13, true),
    ),
    goals = listOf(
        GoalSavedRow("1", "Wedding fund", JarTintKey.Sage, 0.59f, 59, "$7,800"),
        GoalSavedRow("2", "Emergency fund", JarTintKey.Blush, 0.29f, 29, "$3,850"),
        GoalSavedRow("3", "MacBook Air", JarTintKey.Sand, 0.06f, 6, "$850"),
        GoalSavedRow("4", "Trip to Bali", JarTintKey.Sky, 0.06f, 6, "$820"),
    ),
)

@Preview(name = "Light", showBackground = true, widthDp = 390, heightDp = 780)
@Composable
private fun InsightsLightPreview() {
    GoalTrackerTheme(darkTheme = false) { InsightsContent(PreviewState, {}, {}) }
}

@Preview(name = "Dark", showBackground = true, widthDp = 390, heightDp = 780, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun InsightsDarkPreview() {
    GoalTrackerTheme(darkTheme = true) { InsightsContent(PreviewState, {}, {}) }
}
