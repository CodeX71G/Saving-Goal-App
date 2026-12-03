package com.practice.goaltracker.ui.calendar

import com.practice.goaltracker.ui.theme.BrandLight
import com.practice.goaltracker.ui.theme.CardLight
import com.practice.goaltracker.ui.theme.InkLight
import com.practice.goaltracker.ui.theme.OnBrandLight

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.practice.goaltracker.ui.components.ScreenFrame
import com.practice.goaltracker.GoalTrackerApp
import com.practice.goaltracker.R
import com.practice.goaltracker.ui.components.GoalRow
import com.practice.goaltracker.ui.components.GoalRowDivider
import com.practice.goaltracker.ui.components.Jar
import com.practice.goaltracker.ui.components.JarDefaults
import com.practice.goaltracker.ui.components.PreviewRows
import com.practice.goaltracker.ui.components.drawCoin
import com.practice.goaltracker.ui.theme.GoalTheme
import com.practice.goaltracker.ui.theme.GoalTrackerTheme
import com.practice.goaltracker.ui.theme.JarTintKey
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** The Calendar tab: a month grid with deposit coins and deadline jars, and the tapped day's items below. */
@Composable
fun CalendarScreen(
    onGoalClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val app = LocalContext.current.applicationContext as GoalTrackerApp
    val viewModel: CalendarViewModel = viewModel(viewModelStoreOwner = androidx.activity.compose.LocalActivity.current as androidx.activity.ComponentActivity, factory = CalendarViewModel.factory(app.container))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CalendarContent(
        state = state,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onDayClick = viewModel::selectDay,
        onGoalClick = onGoalClick,
        modifier = modifier,
    )
}

@Composable
fun CalendarContent(
    state: CalendarUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDayClick: (LocalDate) -> Unit,
    onGoalClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GoalTheme.colors
    val sage = colors.sage.background
    val sand = colors.sand.background
    ScreenFrame(
        header = {
            MonthHeader(state, onPreviousMonth, onNextMonth)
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
            ) {
                MonthGrid(state, onDayClick)
                DayHeader(state)
                DayItems(state, onGoalClick)
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun MonthHeader(
    state: CalendarUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = state.monthName,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                modifier = Modifier.alignByBaseline(),
            )
            Text(
                text = state.yearText,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                color = GoalTheme.colors.mute,
                maxLines = 1,
                modifier = Modifier.alignByBaseline(),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoundIconButton(R.drawable.ic_chevron_left, stringResource(R.string.calendar_previous_month), onPrevious)
            RoundIconButton(R.drawable.ic_chevron_right, stringResource(R.string.calendar_next_month), onNext)
        }
    }
}

@Composable
private fun RoundIconButton(icon: Int, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(CardLight)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = description,
            tint = InkLight,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun MonthGrid(state: CalendarUiState, onDayClick: (LocalDate) -> Unit) {
    val weekdays = remember {
        val locale = Locale.getDefault()
        (1..7).map { DayOfWeek.of(it).getDisplayName(TextStyle.NARROW, locale) }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .background(GoalTheme.colors.card)
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            weekdays.forEach { letter ->
                Box(Modifier.weight(1f).height(28.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = letter,
                        style = MaterialTheme.typography.labelMedium,
                        color = GoalTheme.colors.mute,
                    )
                }
            }
        }
        state.cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { cell ->
                    Box(Modifier.weight(1f).height(54.dp)) {
                        if (cell != null) {
                            DayCellView(
                                cell = cell,
                                isSelected = cell.date == state.selected,
                                isToday = cell.date == state.today,
                                onClick = { onDayClick(cell.date) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCellView(
    cell: DayCell,
    isSelected: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .semantics { selected = isSelected }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (cell.deadlineTint != null) {
            DeadlineJar(cell.date.dayOfMonth, cell.deadlineTint, cell.deadlineFill, isSelected)
        } else {
            DayNumber(cell.date.dayOfMonth, isSelected, isToday)
        }
        Box(Modifier.padding(top = 2.dp).height(12.dp)) {
            if (cell.coins > 0) CoinMarker(cell.coins)
        }
    }
}

/** Plain day: ink ring for today, filled ink circle when selected. */
@Composable
private fun DayNumber(day: Int, isSelected: Boolean, isToday: Boolean) {
    val ink = MaterialTheme.colorScheme.onBackground
    val shapeModifier = when {
        isSelected -> Modifier.background(ink, CircleShape)
        isToday -> Modifier.border(1.5.dp, ink, CircleShape)
        else -> Modifier
    }
    Box(
        Modifier
            .padding(top = 2.dp)
            .size(36.dp)
            .then(shapeModifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = day.toString(),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) MaterialTheme.colorScheme.background else ink,
        )
    }
}

/** A tiny jar in the goal's tint, filled to its percent, with the day number inside. */
@Composable
private fun DeadlineJar(day: Int, tint: JarTintKey, fill: Float, isSelected: Boolean) {
    val jarTint = GoalTheme.colors.tint(tint)
    val ink = MaterialTheme.colorScheme.onBackground
    val card = GoalTheme.colors.card
    val bodyShape = RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp, bottomEnd = 11.dp, bottomStart = 11.dp)
    Column(
        Modifier.size(width = 36.dp, height = 38.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(width = 18.dp, height = 3.dp)
                .background(jarTint.ink, RoundedCornerShape(2.dp)),
        )
        Spacer(Modifier.height(1.dp))
        Box(
            Modifier
                .size(width = 32.dp, height = 33.dp)
                .drawBehind {
                    if (isSelected) {
                        val two = 2.dp.toPx()
                        val four = 4.dp.toPx()
                        val outer = RoundedCornerShape(
                            topStart = 11.dp, topEnd = 11.dp, bottomEnd = 15.dp, bottomStart = 15.dp,
                        ).createOutline(Size(size.width + 2 * four, size.height + 2 * four), layoutDirection, this)
                        translate(-four, -four) { drawOutline(outer, ink) }
                        val inner = RoundedCornerShape(
                            topStart = 9.dp, topEnd = 9.dp, bottomEnd = 13.dp, bottomStart = 13.dp,
                        ).createOutline(Size(size.width + 2 * two, size.height + 2 * two), layoutDirection, this)
                        translate(-two, -two) { drawOutline(inner, card) }
                    }
                }
                .clip(bodyShape)
                .background(jarTint.background)
                .drawBehind {
                    val level = fill.coerceIn(0f, 1f)
                    drawRect(
                        jarTint.fill,
                        topLeft = Offset(0f, size.height * (1f - level)),
                        size = Size(size.width, size.height * level),
                    )
                }
                .border(1.5.dp, jarTint.ink, bodyShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = day.toString(),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = jarTint.ink,
            )
        }
    }
}

/** One to three tiny gold coins stacked, drawn with the same coin as the Jar. */
@Composable
private fun CoinMarker(coins: Int) {
    val gold = GoalTheme.colors.gold
    Canvas(Modifier.size(width = 13.dp, height = 12.dp)) {
        val d = density
        scale(d, d, pivot = Offset.Zero) {
            for (i in 0 until coins.coerceAtMost(3)) {
                drawCoin(0f, 12f - i * 2.2f - 5.4f, 13f, 5.4f, 1.6f, gold)
            }
        }
    }
}

@Composable
private fun DayHeader(state: CalendarUiState) {
    val resources = LocalContext.current.resources
    val isToday = state.relativeDays == 0
    val relative = when (state.relativeDays) {
        0 -> state.selectedDateText
        1 -> stringResource(R.string.calendar_tomorrow)
        -1 -> stringResource(R.string.calendar_yesterday)
        else -> if (state.relativeDays > 0) {
            resources.getQuantityString(R.plurals.calendar_in_days, state.relativeDays, state.relativeDays)
        } else {
            resources.getQuantityString(R.plurals.calendar_days_ago, -state.relativeDays, -state.relativeDays)
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = if (isToday) stringResource(R.string.calendar_today) else state.selectedDateText,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = relative,
            style = MaterialTheme.typography.bodyMedium,
            color = GoalTheme.colors.mute,
            maxLines = 1,
        )
    }
}

@Composable
private fun DayItems(state: CalendarUiState, onGoalClick: (String) -> Unit) {
    if (state.deadlines.isEmpty() && state.money.isEmpty()) return
    Column(
        Modifier
            .fillMaxWidth()
            .background(GoalTheme.colors.card),
    ) {
        val caption = stringResource(R.string.calendar_deadline)
        var shown = 0
        state.deadlines.forEach { row ->
            if (shown++ > 0) GoalRowDivider()
            GoalRow(row = row, onClick = { onGoalClick(row.id) }, caption = caption)
        }
        state.money.forEach { row ->
            if (shown++ > 0) GoalRowDivider()
            MoneyRow(row = row, onClick = { onGoalClick(row.goalId) })
        }
    }
}

/** A deposit or withdrawal: jar, goal name and signed amount, "Deposit · time" and "saved of target". */
@Composable
private fun MoneyRow(row: MoneyRowUi, onClick: () -> Unit) {
    val mute = GoalTheme.colors.mute
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.padding(top = 2.dp)) {
            Jar(
                fill = row.fill,
                tint = row.tint,
                width = JarDefaults.SmallWidth,
                bodyHeight = 46.dp,
            )
        }
        Column(Modifier.weight(1f).padding(top = 6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = row.goalName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(
                        if (row.isWithdrawal) R.string.calendar_minus else R.string.calendar_plus,
                        row.amountText,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(
                        if (row.isWithdrawal) R.string.calendar_withdrawal_at else R.string.calendar_deposit_at,
                        row.timeText,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = mute,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.calendar_saved_of, row.savedText, row.targetText),
                    style = MaterialTheme.typography.bodySmall,
                    color = mute,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun previewState(): CalendarUiState {
    val month = YearMonth.of(2026, 12)
    val cells = buildList<DayCell?> {
        add(null)
        for (d in 1..31) {
            val coins = when (d) {
                1, 3, 5, 9, 12, 15 -> 1
                8, 16 -> 2
                else -> 0
            }
            val deadline = d == 28
            add(
                DayCell(
                    date = month.atDay(d),
                    coins = coins,
                    deadlineTint = if (deadline) JarTintKey.Sky else null,
                    deadlineFill = if (deadline) 0.34f else 0f,
                ),
            )
        }
        while (size % 7 != 0) add(null)
    }
    return CalendarUiState(
        isLoading = false,
        monthName = "December",
        yearText = "2026",
        cells = cells,
        today = month.atDay(16),
        selected = month.atDay(16),
        selectedDateText = "Wed, 16 Dec",
        relativeDays = 0,
        deadlines = listOf(PreviewRows[0]),
        money = listOf(
            MoneyRowUi("e1", "g1", "Wedding fund", JarTintKey.Sage, 0.65f, false, "$300", "8:15 AM", "$7,800", "$12,000"),
            MoneyRowUi("e2", "g2", "MacBook Air", JarTintKey.Sand, 0.57f, false, "$150", "6:40 PM", "$850", "$1,499"),
        ),
    )
}

@Preview(name = "Light", showBackground = true, backgroundColor = 0xFFF2EFE8, heightDp = 844, widthDp = 390)
@Composable
private fun CalendarLightPreview() {
    GoalTrackerTheme(darkTheme = false) {
        CalendarContent(previewState(), {}, {}, {}, {})
    }
}

@Preview(
    name = "Dark",
    showBackground = true,
    backgroundColor = 0xFF0F1311,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    heightDp = 844,
    widthDp = 390,
)
@Composable
private fun CalendarDarkPreview() {
    GoalTrackerTheme(darkTheme = true) {
        CalendarContent(previewState(), {}, {}, {}, {})
    }
}
