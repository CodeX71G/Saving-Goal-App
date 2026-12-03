package com.practice.goaltracker.ui.newgoal

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.practice.goaltracker.R
import com.practice.goaltracker.ui.components.Jar
import com.practice.goaltracker.ui.theme.GoalTheme
import com.practice.goaltracker.ui.theme.GoalTrackerTheme
import com.practice.goaltracker.ui.theme.JarTintKey
import com.practice.goaltracker.ui.theme.PillShape
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private enum class DateField { Start, End }

private const val MILLIS_PER_DAY = 86_400_000L

/** The form inside the New goal bottom sheet. Stateless: the ViewModel owns the values. */
@Composable
fun NewGoalSheetContent(
    state: NewGoalUiState,
    onNameChange: (String) -> Unit,
    onTargetChange: (String) -> Unit,
    onStartChange: (LocalDate) -> Unit,
    onModeChange: (EndMode) -> Unit,
    onEndDateChange: (LocalDate) -> Unit,
    onDaysChange: (String) -> Unit,
    onTintChange: (JarTintKey) -> Unit,
    onNoteChange: (String) -> Unit,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    var pickerFor by remember { mutableStateOf<DateField?>(null) }

    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SheetHeader(state, onBack)

        val nameFocus = remember { FocusRequester() }
        FieldCard(
            label = if (state.nameError) stringResource(R.string.newgoal_error_name) else stringResource(R.string.newgoal_name),
            isError = state.nameError,
            onClick = { nameFocus.requestFocus() },
        ) {
            TextValue(
                value = state.name,
                onValueChange = onNameChange,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth().focusRequester(nameFocus),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val targetFocus = remember { FocusRequester() }
            FieldCard(
                label = if (state.targetError) stringResource(R.string.newgoal_error_target) else stringResource(R.string.newgoal_target),
                isError = state.targetError,
                modifier = Modifier.weight(1f),
                onClick = { targetFocus.requestFocus() },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = state.currencySymbol,
                        style = MaterialTheme.typography.titleMedium,
                        color = GoalTheme.colors.mute,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                    TextValue(
                        value = state.target,
                        onValueChange = onTargetChange,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done,
                        ),
                        modifier = Modifier.weight(1f).focusRequester(targetFocus),
                    )
                }
            }
            FieldCard(
                label = stringResource(R.string.newgoal_starts),
                isError = false,
                modifier = Modifier.weight(1f),
                onClick = { pickerFor = DateField.Start },
            ) {
                ValueText(shortDate(state.startDate))
            }
        }

        ModeSwitch(state.mode, onModeChange)

        when (state.mode) {
            EndMode.ByDate -> FieldCard(
                label = if (state.endError) stringResource(R.string.newgoal_error_end) else stringResource(R.string.newgoal_ends),
                isError = state.endError,
                onClick = { pickerFor = DateField.End },
            ) {
                ValueText(shortDate(state.byDateEnd))
            }

            EndMode.InDays -> {
                val daysFocus = remember { FocusRequester() }
                FieldCard(
                    label = if (state.endError) stringResource(R.string.newgoal_error_days) else stringResource(R.string.newgoal_days),
                    isError = state.endError,
                    onClick = { daysFocus.requestFocus() },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextValue(
                            value = state.days,
                            onValueChange = onDaysChange,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done,
                            ),
                            modifier = Modifier.weight(1f).focusRequester(daysFocus),
                        )
                        val end = state.endDate
                        if (end != null) {
                            Text(
                                text = stringResource(R.string.newgoal_ends_on, shortDate(end)),
                                style = MaterialTheme.typography.bodySmall,
                                color = GoalTheme.colors.mute,
                            )
                        }
                    }
                }
            }
        }

        val noteFocus = remember { FocusRequester() }
        FieldCard(
            label = stringResource(R.string.newgoal_note),
            isError = false,
            onClick = { noteFocus.requestFocus() },
        ) {
            TextValue(
                value = state.note,
                onValueChange = onNoteChange,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                modifier = Modifier.fillMaxWidth().focusRequester(noteFocus),
            )
        }

        JarTintKey.entries.chunked(6).forEach { rowKeys ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                rowKeys.forEach { key ->
                    TintDot(key = key, selected = key == state.tint, onClick = { onTintChange(key) })
                }
            }
        }

        CreateButton(enabled = !state.isSaving, isEditing = state.isEditing, onClick = onCreate)
    }

    when (pickerFor) {
        DateField.Start -> DatePickerSheet(
            initial = state.startDate,
            onPick = onStartChange,
            onDismiss = { pickerFor = null },
        )

        DateField.End -> DatePickerSheet(
            initial = state.byDateEnd,
            onPick = onEndDateChange,
            onDismiss = { pickerFor = null },
        )

        null -> Unit
    }
}

@Composable
private fun SheetHeader(state: NewGoalUiState, onBack: () -> Unit) {
    val tint = GoalTheme.colors.tint(state.tint)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(GoalTheme.colors.card)
                .clickable(role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.detail_back),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(22.dp),
            )
        }
        Box(
            Modifier
                .size(width = 58.dp, height = 66.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(tint.background),
            contentAlignment = Alignment.Center,
        ) {
            Jar(fill = 0f, tint = state.tint, width = 36.dp, bodyHeight = 38.dp)
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(if (state.isEditing) R.string.newgoal_edit_title else R.string.new_goal),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onBackground,
            )
            val perDay = state.perDay
            if (perDay != null) {
                Text(
                    text = stringResource(R.string.newgoal_per_day, perDay),
                    style = MaterialTheme.typography.bodyMedium,
                    color = GoalTheme.colors.mute,
                )
            }
        }
    }
}

/** White rounded card with a small label on top and the value below, like the canvas fields. */
@Composable
private fun FieldCard(
    label: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val base = modifier
        .clip(MaterialTheme.shapes.medium)
        .background(GoalTheme.colors.card)
    val card = if (onClick != null) base.clickable(onClick = onClick) else base
    Column(card.padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isError) MaterialTheme.colorScheme.error else GoalTheme.colors.mute,
        )
        content()
    }
}

@Composable
private fun ValueText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )
}

@Composable
private fun TextValue(
    value: String,
    onValueChange: (String) -> Unit,
    keyboardOptions: KeyboardOptions,
    modifier: Modifier = Modifier,
    placeholder: String = "",
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onBackground),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = keyboardOptions,
        modifier = modifier,
        decorationBox = { inner ->
            Box {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.titleMedium,
                        color = GoalTheme.colors.mute.copy(alpha = 0.6f),
                    )
                }
                inner()
            }
        },
    )
}

@Composable
private fun ModeSwitch(mode: EndMode, onModeChange: (EndMode) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(PillShape)
            .background(GoalTheme.colors.key)
            .padding(4.dp),
    ) {
        ModeItem(
            text = stringResource(R.string.newgoal_by_date),
            selected = mode == EndMode.ByDate,
            onClick = { onModeChange(EndMode.ByDate) },
            modifier = Modifier.weight(1f),
        )
        ModeItem(
            text = stringResource(R.string.newgoal_in_days),
            selected = mode == EndMode.InDays,
            onClick = { onModeChange(EndMode.InDays) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ModeItem(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxHeight()
            .clip(PillShape)
            .background(if (selected) GoalTheme.colors.card else Color.Transparent)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onBackground else GoalTheme.colors.mute,
        )
    }
}

@Composable
private fun TintDot(key: JarTintKey, selected: Boolean, onClick: () -> Unit) {
    val name = when (key) {
        JarTintKey.Sage -> stringResource(R.string.tint_sage)
        JarTintKey.Sand -> stringResource(R.string.tint_sand)
        JarTintKey.Sky -> stringResource(R.string.tint_sky)
        JarTintKey.Blush -> stringResource(R.string.tint_blush)
        JarTintKey.Mint -> stringResource(R.string.tint_mint)
        JarTintKey.Teal -> stringResource(R.string.tint_teal)
        JarTintKey.Lemon -> stringResource(R.string.tint_lemon)
        JarTintKey.Peach -> stringResource(R.string.tint_peach)
        JarTintKey.Coral -> stringResource(R.string.tint_coral)
        JarTintKey.Rose -> stringResource(R.string.tint_rose)
        JarTintKey.Lilac -> stringResource(R.string.tint_lilac)
        JarTintKey.Slate -> stringResource(R.string.tint_slate)
    }
    Box(
        Modifier
            .size(48.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        val dot = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(GoalTheme.colors.tint(key).fill)
        Box(
            if (selected) dot.border(2.dp, MaterialTheme.colorScheme.onBackground, CircleShape) else dot,
        )
    }
}

@Composable
private fun CreateButton(enabled: Boolean, isEditing: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .height(56.dp)
            .clip(PillShape)
            .background(MaterialTheme.colorScheme.primary)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(if (isEditing) R.string.newgoal_save else R.string.newgoal_create),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onPrimary,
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

/** "Dec 1", or "Dec 1, 2027" when the date is not in the current year. */
private fun shortDate(date: LocalDate): String =
    if (date.year == LocalDate.now().year) {
        date.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
    } else {
        date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    }

// ---- Previews ----

private fun previewState(mode: EndMode, error: Boolean = false): NewGoalUiState {
    val start = LocalDate.now()
    return NewGoalUiState(
        name = if (error) "" else "New motorbike",
        target = if (error) "" else "4500",
        currencySymbol = "$",
        startDate = start,
        mode = mode,
        byDateEnd = start.plusDays(180),
        days = "180",
        endDate = start.plusDays(180),
        tint = JarTintKey.Sand,
        perDay = if (error) null else "$25",
        nameError = error,
        targetError = error,
    )
}

@Composable
private fun PreviewSheet(state: NewGoalUiState) {
    Box(Modifier.background(MaterialTheme.colorScheme.background)) {
        NewGoalSheetContent(state, {}, {}, {}, {}, {}, {}, {}, {}, {})
    }
}

@Preview(name = "By date light", showBackground = true, widthDp = 390, heightDp = 620)
@Composable
private fun NewGoalByDateLightPreview() {
    GoalTrackerTheme(darkTheme = false) { PreviewSheet(previewState(EndMode.ByDate)) }
}

@Preview(name = "In days dark", showBackground = true, widthDp = 390, heightDp = 620, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NewGoalInDaysDarkPreview() {
    GoalTrackerTheme(darkTheme = true) { PreviewSheet(previewState(EndMode.InDays)) }
}

@Preview(name = "Errors light", showBackground = true, widthDp = 390, heightDp = 620)
@Composable
private fun NewGoalErrorsLightPreview() {
    GoalTrackerTheme(darkTheme = false) { PreviewSheet(previewState(EndMode.ByDate, error = true)) }
}
