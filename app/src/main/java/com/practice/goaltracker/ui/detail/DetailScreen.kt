package com.practice.goaltracker.ui.detail

import com.practice.goaltracker.ui.theme.BrandLight
import com.practice.goaltracker.ui.theme.CardLight
import com.practice.goaltracker.ui.theme.InkLight
import com.practice.goaltracker.ui.theme.OnBrandLight

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.draw.alpha
import com.practice.goaltracker.ui.theme.PillShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.practice.goaltracker.GoalTrackerApp
import com.practice.goaltracker.R
import com.practice.goaltracker.domain.Goal
import com.practice.goaltracker.domain.GoalStatus
import com.practice.goaltracker.ui.components.AnimatedJar
import com.practice.goaltracker.ui.components.JarDefaults
import com.practice.goaltracker.ui.theme.GoalTheme
import com.practice.goaltracker.ui.theme.GoalTrackerTheme
import com.practice.goaltracker.ui.theme.JarTintKey
import java.time.LocalDate

/**
 * The goal detail screen: big jar, saved and target, rates, history, and the two money buttons.
 * Edit and delete live in the "more" menu. Delete only marks the goal deleted; the caller shows Undo.
 */
@Composable
fun DetailScreen(
    goalId: String,
    onBack: () -> Unit,
    onEdit: (Goal) -> Unit,
    onDeleted: (goalId: String, name: String, archived: Boolean) -> Unit,
    onAddMoney: (Goal) -> Unit,
    onWithdraw: (Goal) -> Unit,
    onSaveAgain: (Goal) -> Unit,
    onEntryDeleted: (entryId: String) -> Unit = {},
    modifier: Modifier = Modifier,
    animationsPaused: Boolean = false,
) {
    val app = LocalContext.current.applicationContext as GoalTrackerApp
    val viewModel: DetailViewModel = viewModel(
        key = goalId,
        factory = DetailViewModel.factory(app.container, goalId),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmDelete by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var confirmArchive by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    if (confirmDelete) {
        val goal = state.goal
        com.practice.goaltracker.ui.components.ConfirmGoalDialog(
            kind = com.practice.goaltracker.ui.components.ConfirmKind.Delete,
            name = goal?.name.orEmpty(),
            onConfirm = {
                confirmDelete = false
                if (goal != null) viewModel.delete { onDeleted(goal.id, goal.name, false) }
            },
            onDismiss = { confirmDelete = false },
        )
    }
    if (confirmArchive) {
        val goal = state.goal
        com.practice.goaltracker.ui.components.ConfirmGoalDialog(
            kind = if (goal?.archived == true) com.practice.goaltracker.ui.components.ConfirmKind.Unarchive else com.practice.goaltracker.ui.components.ConfirmKind.Archive,
            name = goal?.name.orEmpty(),
            onConfirm = {
                confirmArchive = false
                viewModel.toggleArchive()
            },
            onDismiss = { confirmArchive = false },
        )
    }
    DetailContent(
        state = state,
        onBack = onBack,
        onEdit = { state.goal?.let(onEdit) },
        onDelete = { confirmDelete = true },
        onAddMoney = { state.goal?.let(onAddMoney) },
        onWithdraw = { state.goal?.let(onWithdraw) },
        onArchive = { confirmArchive = true },
        onSaveAgain = { state.goal?.let(onSaveAgain) },
        onTogglePin = viewModel::togglePin,
        onToggleArchive = { confirmArchive = true },
        onEditEntry = viewModel::editEntry,
        onDeleteEntry = { id -> viewModel.deleteEntry(id) { onEntryDeleted(id) } },
        modifier = modifier,
        animationsPaused = animationsPaused,
    )
}

@Composable
fun DetailContent(
    state: DetailUiState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddMoney: () -> Unit,
    onWithdraw: () -> Unit,
    modifier: Modifier = Modifier,
    onArchive: () -> Unit = {},
    onSaveAgain: () -> Unit = {},
    onTogglePin: () -> Unit = {},
    onToggleArchive: () -> Unit = {},
    onEditEntry: (id: String, amount: String, note: String) -> Unit = { _, _, _ -> },
    onDeleteEntry: (id: String) -> Unit = {},
    animationsPaused: Boolean = false,
) {
    var editing by remember { mutableStateOf<DetailEntryUi?>(null) }
    var confirmEntry by remember { mutableStateOf<DetailEntryUi?>(null) }
    confirmEntry?.let { entry ->
        com.practice.goaltracker.ui.components.ConfirmGoalDialog(
            kind = com.practice.goaltracker.ui.components.ConfirmKind.DeleteEntry,
            name = entry.amountText,
            onConfirm = {
                confirmEntry = null
                onDeleteEntry(entry.id)
                editing = null
            },
            onDismiss = { confirmEntry = null },
        )
    }
    editing?.let { entry ->
        EditEntrySheet(
            entry = entry,
            currencySymbol = com.practice.goaltracker.domain.MoneyFormat.symbol(state.currencyCode),
            onDismiss = { editing = null },
            onSave = { amount, note ->
                onEditEntry(entry.id, amount, note)
                editing = null
            },
            onDelete = { confirmEntry = entry },
        )
    }
    val colors = GoalTheme.colors
    val sage = colors.sage.background
    val sand = colors.sand.background
    Box(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .drawBehind {
                // Same two soft colour washes as Home.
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
    ) {
        val goal = state.goal
        if (goal != null) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                DetailHeader(goal.name, goal.pinned, goal.archived, onBack, onEdit, onDelete, onTogglePin, onToggleArchive)
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                ) {
                    Spacer(Modifier.height(16.dp))
                    Hero(state, animationsPaused)
                    val rates = state.rates
                    if (state.isCompleted) {
                        Spacer(Modifier.height(16.dp))
                        DoneStatsCard(state)
                    } else if (rates != null) {
                        Spacer(Modifier.height(16.dp))
                        RatesCard(rates)
                    }
                    if (state.entries.isNotEmpty()) {
                        HistoryHeader(state.entries.size)
                        HistoryCard(state, onEntryClick = { editing = it })
                    }
                    // Room for the buttons that float over the bottom of the list.
                    Spacer(Modifier.height(130.dp))
                }
            }
            if (state.isCompleted) {
                DoneActions(onArchive = onArchive, onSaveAgain = onSaveAgain)
            } else {
                BottomActions(tint = state.tint, onWithdraw = onWithdraw, onAddMoney = onAddMoney)
            }
        }
    }
}

@Composable
private fun DetailHeader(
    name: String,
    pinned: Boolean,
    archived: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIconButton(R.drawable.ic_arrow_back, stringResource(R.string.detail_back), onBack)
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
        )
        Box {
            CircleIconButton(R.drawable.ic_more_horiz, stringResource(R.string.detail_more)) { menuOpen = true }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                modifier = Modifier.background(GoalTheme.colors.card),
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.detail_edit)) },
                    onClick = {
                        menuOpen = false
                        onEdit()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(if (pinned) R.string.detail_unpin else R.string.detail_pin)) },
                    onClick = {
                        menuOpen = false
                        onTogglePin()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(if (archived) R.string.detail_unarchive else R.string.detail_archive)) },
                    onClick = {
                        menuOpen = false
                        onToggleArchive()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.detail_delete)) },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun CircleIconButton(icon: Int, description: String, onClick: () -> Unit) {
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
            modifier = Modifier.size(22.dp),
        )
    }
}

/** Big jar on a shelf at the left, status, saved amount and days left at the right. */
@Composable
private fun Hero(state: DetailUiState, animationsPaused: Boolean) {
    val colors = GoalTheme.colors
    // Two columns on one grid: the jar, and a ledger as tall as the jar. The amount sits at the
    // top, the Goal / Left / Time rows sit at the bottom, each row cut by a hairline.
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(start = 4.dp, end = 4.dp, top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        AnimatedJar(
            fill = state.fill,
            tint = state.tint,
            width = JarDefaults.LargeWidth,
            bodyHeight = JarDefaults.LargeBodyHeight,
            expected = if (state.isCompleted || !state.hasDeadline) null else state.todayFraction,
            savedMinor = state.goal?.savedMinor ?: 0L,
            coinDrop = true,
            ready = !state.isLoading,
            paused = animationsPaused,
        )
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                if (state.isCompleted) {
                    GoalReachedPill()
                } else {
                    Text(
                        text = stringResource(R.string.detail_saved),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 14.sp,
                            lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                                androidx.compose.ui.text.style.LineHeightStyle.Alignment.Top,
                                androidx.compose.ui.text.style.LineHeightStyle.Trim.Both,
                            ),
                        ),
                        color = colors.mute,
                    )
                }
                Spacer(Modifier.height(4.dp))
                FitAmount(
                    text = state.savedText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.03).em,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            Column {
                LedgerRow(stringResource(R.string.detail_goal), state.targetText)
                if (state.isCompleted) {
                    LedgerRow(stringResource(R.string.detail_reached), state.reachedLabel)
                } else {
                    LedgerRow(stringResource(R.string.detail_left), state.leftText)
                    if (state.hasDeadline) {
                        LedgerRow(
                            stringResource(R.string.detail_time),
                            when {
                                state.isOverdue -> stringResource(R.string.home_overdue)
                                state.daysLeft == 0 -> stringResource(R.string.home_due_today)
                                else -> LocalContext.current.resources
                                    .getQuantityString(R.plurals.detail_days, state.daysLeft, state.daysLeft)
                            },
                        )
                    }
                }
            }
        }
    }
}

/**
 * A big amount that always fits on one line: it starts at [maxSize] and, when the text is wider
 * than the space it has, shrinks in proportion (one or two passes) down to [minSize]. The old rule
 * only counted characters, so "৳71,787" (wide taka sign, bold) lost its last digit.
 *
 * Built on plain Text, not BoxWithConstraints: the Hero row asks for intrinsic height, and a
 * layout that composes its content later (BoxWithConstraints) throws on that, which crashed the screen.
 */
@Composable
private fun FitAmount(
    text: String,
    style: TextStyle,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    maxSize: androidx.compose.ui.unit.TextUnit = 44.sp,
    minSize: androidx.compose.ui.unit.TextUnit = 18.sp,
) {
    var size by remember(text) { mutableStateOf(maxSize) }
    // Hidden until the right size is found, so the user never sees it jump.
    var fitted by remember(text) { mutableStateOf(false) }
    Text(
        text = text,
        style = style.copy(fontSize = size, lineHeight = size * 1.1f),
        color = color,
        maxLines = 1,
        softWrap = false,
        onTextLayout = { result ->
            val room = result.layoutInput.constraints.maxWidth.toFloat()
            val natural = result.multiParagraph.maxIntrinsicWidth
            if (natural > room && size.value > minSize.value) {
                size = maxOf(minSize.value, size.value * room / natural * 0.98f - 0.5f).sp
            } else {
                fitted = true
            }
        },
        modifier = modifier.drawWithContent { if (fitted) drawContent() },
    )
}

/** One line of the ledger: a hairline, then the name on the left and its value on the right. */
@Composable
private fun LedgerRow(label: String, value: String) {
    val colors = GoalTheme.colors
    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
    Row(
        Modifier
            .fillMaxWidth()
            .height(40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
            color = colors.mute,
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
        )
    }
}

@Composable
private fun StatusPill(state: DetailUiState) {
    val colors = GoalTheme.colors
    if (state.isCompleted) {
        GoalReachedPill()
        return
    }
    val ink = colors.tint(state.tint).ink
    val iconColor: Color
    val icon: Int
    val label: Int
    when {
        state.status == GoalStatus.Behind -> {
            icon = R.drawable.ic_status_behind
            iconColor = colors.behind
            label = R.string.status_behind
        }
        state.status == GoalStatus.Ahead -> {
            icon = R.drawable.ic_status_ahead
            iconColor = ink
            label = R.string.status_ahead
        }
        else -> {
            icon = R.drawable.ic_check_circle
            iconColor = ink
            label = R.string.status_on_track
        }
    }
    Row(
        Modifier
            .height(26.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.card)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(painter = painterResource(icon), contentDescription = null, tint = iconColor, modifier = Modifier.size(15.dp))
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
        )
    }
}

/** Lime "Goal reached" pill of the Done view. */
@Composable
private fun GoalReachedPill() {
    val colors = GoalTheme.colors
    Row(
        Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.lime)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_check_circle),
            contentDescription = null,
            tint = colors.onLime,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = stringResource(R.string.done_goal_reached),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
            color = colors.onLime,
            maxLines = 1,
        )
    }
}

/** "Nov 20 · 10 days early", "Nov 20 · on time" or "Nov 20 · 2 days late". */
@Composable
private fun doneCaption(state: DetailUiState): String {
    val resources = LocalContext.current.resources
    return when {
        state.daysEarly > 0 -> resources.getQuantityString(
            R.plurals.done_days_early, state.daysEarly, state.reachedLabel, state.daysEarly,
        )
        state.daysEarly < 0 -> resources.getQuantityString(
            R.plurals.done_days_late, -state.daysEarly, state.reachedLabel, -state.daysEarly,
        )
        else -> stringResource(R.string.done_on_time, state.reachedLabel)
    }
}

/** Days taken, deposits made and the start date, in the place of the rates card. */
@Composable
private fun DoneStatsCard(state: DetailUiState) {
    val colors = GoalTheme.colors
    val resources = LocalContext.current.resources
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.card),
    ) {
        RateCell(
            state.daysTaken.toString(),
            resources.getQuantityString(R.plurals.done_stat_days, state.daysTaken),
        )
        RateDivider()
        RateCell(
            state.depositCount.toString(),
            resources.getQuantityString(R.plurals.done_stat_deposits, state.depositCount),
        )
        RateDivider()
        RateCell(state.startedLabel, stringResource(R.string.done_stat_started))
    }
}

@Composable
private fun RatesCard(rates: DetailRates) {
    val colors = GoalTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.card),
    ) {
        RateCell(rates.perDay, stringResource(R.string.detail_per_day))
        RateDivider()
        RateCell(rates.perWeek, stringResource(R.string.detail_per_week))
        RateDivider()
        RateCell(rates.perMonth, stringResource(R.string.detail_per_month))
    }
}

@Composable
private fun RowScope.RateCell(value: String, label: String) {
    Column(
        Modifier
            .weight(1f)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
            color = GoalTheme.colors.mute,
            maxLines = 1,
        )
    }
}

@Composable
private fun RateDivider() {
    Box(
        Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(GoalTheme.colors.line),
    )
}

@Composable
private fun HistoryHeader(count: Int) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 20.dp, bottom = 10.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.detail_history),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = LocalContext.current.resources.getQuantityString(R.plurals.detail_entries, count, count),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = GoalTheme.colors.mute,
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun EditEntrySheet(
    entry: DetailEntryUi,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (amount: String, note: String) -> Unit,
    onDelete: () -> Unit,
) {
    val colors = GoalTheme.colors
    val signal = if (entry.isDeposit) {
        com.practice.goaltracker.ui.theme.MoneyColors.signalGreen(colors.isDark)
    } else {
        com.practice.goaltracker.ui.theme.MoneyColors.signalRed(colors.isDark)
    }
    var amount by remember(entry.id) { mutableStateOf(entry.plainAmount) }
    var note by remember(entry.id) { mutableStateOf(entry.note.orEmpty()) }
    val valid = (amount.toBigDecimalOrNull()?.signum() ?: 0) > 0
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
        ) {
            // What this entry is, always spelled out, and when it was made.
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier
                        .height(32.dp)
                        .clip(PillShape)
                        .background(signal.copy(alpha = 0.16f))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        painter = painterResource(if (entry.isDeposit) R.drawable.ic_south_west else R.drawable.ic_north_east),
                        contentDescription = null,
                        tint = signal,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(if (entry.isDeposit) R.string.detail_deposit else R.string.detail_withdrawal),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                        color = signal,
                    )
                }
                Text(entry.dateLabel, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp), color = colors.mute)
            }
            Spacer(Modifier.height(28.dp))
            Text(
                stringResource(R.string.detail_entry_amount),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = colors.mute,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = currencySymbol,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 32.sp, fontWeight = FontWeight.Medium),
                    color = signal,
                )
                Spacer(Modifier.width(8.dp))
                androidx.compose.foundation.text.BasicTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { c -> c.isDigit() || c == '.' } },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        color = signal,
                    ),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(signal),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                    ),
                    modifier = Modifier.weight(1f),
                )
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
            Spacer(Modifier.height(24.dp))
            Text(
                stringResource(R.string.addmoney_note),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = colors.mute,
            )
            Spacer(Modifier.height(4.dp))
            androidx.compose.foundation.text.BasicTextField(
                value = note,
                onValueChange = { note = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                ),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.onBackground),
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            )
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
            Spacer(Modifier.height(28.dp))
            // Save is the one main button, in the entry's own colour.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .alpha(if (valid) 1f else 0.4f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(signal)
                    .clickable(enabled = valid, role = Role.Button) { onSave(amount, note) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.newgoal_save),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
                    color = Color.White,
                )
            }
            Spacer(Modifier.height(4.dp))
            // Delete is small, red and apart from Save.
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(role = Role.Button, onClick = onDelete)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.addmoney_delete),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    color = com.practice.goaltracker.ui.theme.MoneyColors.signalRed(colors.isDark),
                )
            }
        }
    }
}

@Composable
private fun HistoryCard(state: DetailUiState, onEntryClick: (DetailEntryUi) -> Unit) {
    val colors = GoalTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.card),
    ) {
        state.entries.forEachIndexed { index, entry ->
            if (index > 0) {
                Box(
                    Modifier
                        .padding(start = 66.dp)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.line),
                )
            }
            EntryRow(entry, state.tint, onClick = { onEntryClick(entry) })
        }
    }
}

@Composable
private fun EntryRow(entry: DetailEntryUi, tint: JarTintKey, onClick: () -> Unit) {
    val colors = GoalTheme.colors
    val jarTint = colors.tint(tint)
    // Money in is always green, money out always red, whatever the jar colour is.
    val signal = if (entry.isDeposit) {
        com.practice.goaltracker.ui.theme.MoneyColors.signalGreen(colors.isDark)
    } else {
        com.practice.goaltracker.ui.theme.MoneyColors.signalRed(colors.isDark)
    }
    val badgeBackground = signal.copy(alpha = 0.16f)
    val badgeIcon = signal
    val amountColor = signal
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(38.dp)
                .background(badgeBackground, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(if (entry.isDeposit) R.drawable.ic_south_west else R.drawable.ic_north_east),
                contentDescription = null,
                tint = badgeIcon,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(
                    if (entry.isDeposit) R.string.detail_deposit else R.string.detail_withdrawal,
                ),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = entry.dateLabel,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 16.sp),
                color = colors.mute,
                maxLines = 1,
            )
            if (entry.note != null) {
                // The note reads as its own line, in full-strength text, under the date.
                Spacer(Modifier.height(3.dp))
                Text(
                    text = entry.note,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = entry.amountText,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
            color = amountColor,
            maxLines = 1,
        )
    }
}

/** Withdraw and Add money, floating over a fade at the bottom. Both open in step 11. */
@Composable
private fun BoxScope.BottomActions(tint: JarTintKey, onWithdraw: () -> Unit, onAddMoney: () -> Unit) {
    val background = MaterialTheme.colorScheme.background
    val jar = GoalTheme.colors.tint(tint)
    val dark = GoalTheme.colors.isDark
    val green = com.practice.goaltracker.ui.theme.MoneyColors.add(jar, dark)
    val red = com.practice.goaltracker.ui.theme.MoneyColors.out(jar, dark)
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to background.copy(alpha = 0f),
                    0.45f to background,
                    1f to background,
                ),
            )
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 40.dp, bottom = 24.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionButton(
                label = stringResource(R.string.detail_withdraw),
                icon = R.drawable.ic_remove,
                container = red,
                content = Color.White,
                onClick = onWithdraw,
            )
            ActionButton(
                label = stringResource(R.string.detail_add_money),
                icon = R.drawable.ic_add,
                container = green,
                content = Color.White,
                onClick = onAddMoney,
            )
        }
    }
}

/** Archive and Save again, floating at the bottom of the Done view. */
@Composable
private fun BoxScope.DoneActions(onArchive: () -> Unit, onSaveAgain: () -> Unit) {
    val background = MaterialTheme.colorScheme.background
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to background.copy(alpha = 0f),
                    0.45f to background,
                    1f to background,
                ),
            )
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 40.dp, bottom = 24.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionButton(
                label = stringResource(R.string.done_archive),
                icon = R.drawable.ic_archive,
                container = GoalTheme.colors.card,
                content = MaterialTheme.colorScheme.onBackground,
                onClick = onArchive,
            )
            ActionButton(
                label = stringResource(R.string.done_save_again),
                icon = R.drawable.ic_replay,
                container = MaterialTheme.colorScheme.primary,
                content = MaterialTheme.colorScheme.onPrimary,
                onClick = onSaveAgain,
            )
        }
    }
}

@Composable
private fun RowScope.ActionButton(
    label: String,
    icon: Int,
    container: Color,
    content: Color,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .weight(1f)
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(container)
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        Icon(painter = painterResource(icon), contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
            color = content,
        )
    }
}

// ---- Previews ----

private val PreviewGoal = Goal(
    id = "1",
    name = "Wedding fund",
    targetMinor = 1_200_000L,
    savedMinor = 780_000L,
    startDate = LocalDate.now().minusDays(210),
    endDate = LocalDate.now().plusDays(150),
    jarTint = "Sage",
    completedAt = null,
    createdAt = 0L,
    updatedAt = 0L,
)

private val PreviewState = DetailUiState(
    isLoading = false,
    goal = PreviewGoal,
    tint = JarTintKey.Sage,
    fill = 0.65f,
    todayFraction = 0.58f,
    status = GoalStatus.OnTrack,
    daysLeft = 150,
    savedText = "$7,800",
    targetText = "$12,000",
    rates = DetailRates("$28", "$196", "$840"),
    entries = listOf(
        DetailEntryUi("a", "Salary", true, "Nov 5", "+$800"),
        DetailEntryUi("b", "Ring deposit", false, "Sep 18", "−$400"),
        DetailEntryUi("c", null, true, "Sep 4", "+$800"),
    ),
)

@Preview(name = "Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun DetailLightPreview() {
    GoalTrackerTheme(darkTheme = false) { DetailContent(PreviewState, {}, {}, {}, {}, {}) }
}

@Preview(name = "Dark", showBackground = true, widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DetailDarkPreview() {
    GoalTrackerTheme(darkTheme = true) { DetailContent(PreviewState, {}, {}, {}, {}, {}) }
}

@Preview(name = "Done light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun DetailDoneLightPreview() {
    GoalTrackerTheme(darkTheme = false) {
        DetailContent(
            PreviewState.copy(
                isCompleted = true,
                tint = JarTintKey.Sky,
                fill = 1f,
                rates = null,
                reachedLabel = "Nov 20",
                daysEarly = 10,
                daysTaken = 80,
                depositCount = 9,
                startedLabel = "Sep 1",
                savedText = "$900",
                targetText = "$900",
            ),
            {}, {}, {}, {}, {},
        )
    }
}

@Preview(name = "No history light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun DetailEmptyLightPreview() {
    GoalTrackerTheme(darkTheme = false) {
        DetailContent(PreviewState.copy(entries = emptyList(), fill = 0f, savedText = "$0", status = GoalStatus.Behind), {}, {}, {}, {}, {})
    }
}
