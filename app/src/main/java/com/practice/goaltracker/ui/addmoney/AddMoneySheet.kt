package com.practice.goaltracker.ui.addmoney

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.practice.goaltracker.R
import com.practice.goaltracker.ui.theme.GoalTheme
import com.practice.goaltracker.ui.theme.GoalTrackerTheme
import com.practice.goaltracker.ui.theme.JarTintKey
import java.time.LocalDate

private const val MILLIS_PER_DAY = 86_400_000L

/** The Add money / Withdraw sheet: mode switch, big amount, thin bar, chips, keypad, save button. */
@Composable
fun AddMoneySheetContent(
    state: AddMoneyUiState,
    onModeChange: (MoneyMode) -> Unit,
    onDigit: (Char) -> Unit,
    onDecimal: () -> Unit,
    onBackspace: () -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onDailyShare: () -> Unit,
    onNoteChange: (String) -> Unit,
    onNoteOpenChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pickingDate by remember { mutableStateOf(false) }
    val tintColors = GoalTheme.colors.tint(state.tint)
    val signal = if (state.mode == MoneyMode.Add) {
        com.practice.goaltracker.ui.theme.MoneyColors.add(tintColors, GoalTheme.colors.isDark)
    } else {
        com.practice.goaltracker.ui.theme.MoneyColors.out(tintColors, GoalTheme.colors.isDark)
    }
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
    ) {
        ModeToggle(state.mode, signal, onModeChange)
        Spacer(Modifier.height(18.dp))
        Text(
            text = state.amountDisplay.ifEmpty { "0" },
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 52.sp,
                lineHeight = 60.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.04).em,
            ),
            color = if (state.overLimit) MaterialTheme.colorScheme.error else signal,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        GoalBar(state)
        Spacer(Modifier.height(14.dp))
        // Date, daily share and note in one tidy card.
        DetailsCard(
            state = state,
            onDateClick = { pickingDate = true },
            onDailyShare = onDailyShare,
            onNoteChange = onNoteChange,
        )
        Spacer(Modifier.height(12.dp))
        Keypad(state.decimalSeparator, state.fractionDigits > 0, onDigit, onDecimal, onBackspace)
        Spacer(Modifier.height(12.dp))
        SaveButton(state, onSave)
    }
    if (pickingDate) {
        DatePickerSheet(
            initial = state.date,
            onPick = onDateChange,
            onDismiss = { pickingDate = false },
        )
    }
}

@Composable
private fun ModeToggle(mode: MoneyMode, signal: Color, onModeChange: (MoneyMode) -> Unit) {
    val colors = GoalTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.key)
            .padding(4.dp),
    ) {
        ModeItem(stringResource(R.string.detail_add_money), mode == MoneyMode.Add, signal) { onModeChange(MoneyMode.Add) }
        ModeItem(stringResource(R.string.detail_withdraw), mode == MoneyMode.Withdraw, signal) { onModeChange(MoneyMode.Withdraw) }
    }
}

@Composable
private fun RowScope.ModeItem(label: String, selected: Boolean, signal: Color, onClick: () -> Unit) {
    val colors = GoalTheme.colors
    Box(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) signal else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
            color = if (selected) Color.White else colors.mute,
        )
    }
}

/** Thin bar: what is saved, what this entry adds, and the goal name with the amount to go. */
@Composable
private fun GoalBar(state: AddMoneyUiState) {
    val colors = GoalTheme.colors
    val rest = (1f - state.savedFraction - state.addedFraction).coerceAtLeast(0f)
    Column(Modifier.padding(horizontal = 4.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.key),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (state.savedFraction > 0f) {
                Box(
                    Modifier
                        .weight(state.savedFraction)
                        .fillMaxHeight()
                        .background(colors.tint(state.tint).fill),
                )
            }
            if (state.addedFraction > 0f) {
                Box(
                    Modifier
                        .weight(state.addedFraction)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
            if (rest > 0.0001f) {
                Spacer(Modifier.weight(rest))
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = state.goalName,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                color = colors.mute,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            )
            Text(
                text = if (state.reachesTarget) {
                    stringResource(R.string.addmoney_reaches_target)
                } else {
                    stringResource(R.string.addmoney_to_go, state.toGoText)
                },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                color = colors.mute,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DetailsCard(
    state: AddMoneyUiState,
    onDateClick: () -> Unit,
    onDailyShare: () -> Unit,
    onNoteChange: (String) -> Unit,
) {
    val colors = GoalTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.card),
    ) {
        CardRow(
            icon = R.drawable.ic_calendar_today,
            label = stringResource(R.string.addmoney_date),
            onClick = onDateClick,
        ) {
            Text(
                text = if (state.isToday) stringResource(R.string.addmoney_today) else state.dateLabel,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        val daily = state.dailyShareText
        if (daily != null) {
            CardDivider()
            CardRow(
                icon = R.drawable.ic_water_drop,
                iconTint = colors.tint(state.tint).ink,
                label = stringResource(R.string.addmoney_daily_label),
                onClick = onDailyShare,
            ) {
                Text(
                    text = daily,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
        CardDivider()
        CardRow(icon = R.drawable.ic_edit, label = stringResource(R.string.addmoney_note), onClick = null) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                if (state.note.isEmpty()) {
                    Text(
                        text = stringResource(R.string.addmoney_note_optional),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                        color = colors.mute,
                    )
                }
                BasicTextField(
                    value = state.note,
                    onValueChange = onNoteChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.End,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun CardDivider() {
    Box(Modifier.padding(start = 46.dp).fillMaxWidth().height(1.dp).background(GoalTheme.colors.line))
}

/** One line of the card: icon, name on the left, its value on the right. */
@Composable
private fun CardRow(
    icon: Int,
    label: String,
    onClick: (() -> Unit)?,
    iconTint: Color = Color.Unspecified,
    value: @Composable () -> Unit,
) {
    val colors = GoalTheme.colors
    val click = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .then(click)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = if (iconTint == Color.Unspecified) colors.mute else iconTint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
            color = colors.mute,
            maxLines = 1,
        )
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { value() }
    }
}

@Composable
private fun ChipRow(
    state: AddMoneyUiState,
    onDateClick: () -> Unit,
    onDailyShare: () -> Unit,
) {
    val colors = GoalTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Chip(
            icon = R.drawable.ic_calendar_today,
            label = if (state.isToday) stringResource(R.string.addmoney_today) else state.dateLabel,
            onClick = onDateClick,
        )
        val daily = state.dailyShareText
        if (daily != null) {
            Chip(
                icon = R.drawable.ic_water_drop,
                iconTint = colors.tint(state.tint).ink,
                label = stringResource(R.string.addmoney_daily_share, daily),
                onClick = onDailyShare,
            )
        }
    }
}

@Composable
private fun Chip(
    icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = Color.Unspecified,
    muted: Boolean = false,
) {
    val colors = GoalTheme.colors
    val content = if (muted) colors.mute else MaterialTheme.colorScheme.onBackground
    Row(
        modifier
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.card)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = if (iconTint == Color.Unspecified) content else iconTint,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NoteField(value: String, onValueChange: (String) -> Unit, onDone: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(GoalTheme.colors.key)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            Text(
                text = stringResource(R.string.addmoney_note_hint),
                style = MaterialTheme.typography.bodyLarge,
                color = GoalTheme.colors.mute,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onBackground),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Keypad(
    separator: Char,
    allowDecimal: Boolean,
    onDigit: (Char) -> Unit,
    onDecimal: () -> Unit,
    onBackspace: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("123", "456", "789").forEach { rowKeys ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowKeys.forEach { digit ->
                    Key(onClick = { onDigit(digit) }) { KeyLabel(digit.toString()) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (allowDecimal) {
                Key(onClick = onDecimal) { KeyLabel(separator.toString()) }
            } else {
                Spacer(Modifier.weight(1f))
            }
            Key(onClick = { onDigit('0') }) { KeyLabel("0") }
            Key(onClick = onBackspace) {
                Icon(
                    painter = painterResource(R.drawable.ic_backspace),
                    contentDescription = stringResource(R.string.addmoney_delete),
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun RowScope.Key(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .weight(1f)
            .height(54.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(GoalTheme.colors.key)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun KeyLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onBackground,
    )
}

@Composable
private fun SaveButton(state: AddMoneyUiState, onSave: () -> Unit) {
    val label = if (state.mode == MoneyMode.Add) {
        stringResource(R.string.addmoney_cta_add, state.amountMoney)
    } else {
        stringResource(R.string.addmoney_cta_withdraw, state.amountMoney)
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .alpha(if (state.canSave) 1f else 0.4f)
            .clip(RoundedCornerShape(28.dp))
            .background(
                if (state.mode == MoneyMode.Add) {
                    com.practice.goaltracker.ui.theme.MoneyColors.add(GoalTheme.colors.tint(state.tint), GoalTheme.colors.isDark)
                } else {
                    com.practice.goaltracker.ui.theme.MoneyColors.out(GoalTheme.colors.tint(state.tint), GoalTheme.colors.isDark)
                },
            )
            .clickable(enabled = state.canSave, role = Role.Button, onClick = onSave),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
            color = Color.White,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerSheet(
    initial: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initial.toEpochDay() * MILLIS_PER_DAY)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    pickerState.selectedDateMillis?.let { onPick(LocalDate.ofEpochDay(it.floorDiv(MILLIS_PER_DAY))) }
                    onDismiss()
                },
            ) { Text(stringResource(R.string.action_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    ) {
        DatePicker(state = pickerState)
    }
}

// ---- Previews ----

private val PreviewState = AddMoneyUiState(
    hasGoal = true,
    goalName = "Wedding fund",
    tint = JarTintKey.Sage,
    amountDisplay = "$200",
    amountMoney = "$200",
    amountMinor = 20_000L,
    savedFraction = 0.65f,
    addedFraction = 0.017f,
    toGoText = "$4,000",
    dateLabel = "Dec 2",
    dailyShareText = "$28",
    canSave = true,
)

@Composable
private fun PreviewSheet(state: AddMoneyUiState) {
    Box(Modifier.background(MaterialTheme.colorScheme.background)) {
        AddMoneySheetContent(state, {}, {}, {}, {}, {}, {}, {}, {}, {})
    }
}

@Preview(name = "Add light", showBackground = true, widthDp = 390)
@Composable
private fun AddMoneyLightPreview() {
    GoalTrackerTheme(darkTheme = false) { PreviewSheet(PreviewState) }
}

@Preview(name = "Add dark", showBackground = true, widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AddMoneyDarkPreview() {
    GoalTrackerTheme(darkTheme = true) { PreviewSheet(PreviewState) }
}

@Preview(name = "Withdraw too much light", showBackground = true, widthDp = 390)
@Composable
private fun WithdrawLightPreview() {
    GoalTrackerTheme(darkTheme = false) {
        PreviewSheet(
            PreviewState.copy(
                mode = MoneyMode.Withdraw,
                overLimit = true,
                canSave = false,
                dailyShareText = null,
                addedFraction = 0f,
            ),
        )
    }
}
