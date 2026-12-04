package com.practice.goaltracker.ui.newgoal

import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.unit.sp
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
// The constraints are used (maxHeight below); the check misses it in this call shape.
@android.annotation.SuppressLint("UnusedBoxWithConstraintsScope")
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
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

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 6.dp),
    ) {
    // The form and Create need 404 dp; a slim header (40 dp and its gap) fits on top when there is
    // room. On 360 x 800 that is true with the usual keyboard (about 300 dp).
    val roomForSlimHeader = this.maxHeight >= 452.dp
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // While the keyboard is up the big header gives way to a slim one (or none on short
        // screens), so every field and Create stay in sight above the keyboard.
        when {
            !WindowInsets.isImeVisible -> SheetHeader(state, onBack)
            roomForSlimHeader -> SlimHeader(state, onBack)
        }
        val formScroll = rememberScrollState()
        // Scrolls only on phones too short for the whole form (the focused field is brought into view).
        Box(Modifier.weight(1f, fill = false)) {
        Column(
            Modifier.verticalScroll(formScroll),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {

        val nameFocus = remember { FocusRequester() }
        val targetFocus = remember { FocusRequester() }
        val daysFocus = remember { FocusRequester() }
        val noteFocus = remember { FocusRequester() }

        // What the goal is: name and amount.
        Group {
            FieldLine(
                label = if (state.nameError) stringResource(R.string.newgoal_error_name) else stringResource(R.string.newgoal_name),
                isError = state.nameError,
                onClick = { nameFocus.requestFocus() },
            ) {
                TextValue(
                    value = state.name,
                    placeholder = stringResource(R.string.newgoal_name_hint),
                    onValueChange = onNameChange,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.weight(1f).focusRequester(nameFocus),
                )
            }
            GroupDivider()
            FieldLine(
                label = if (state.targetError) stringResource(R.string.newgoal_error_target) else stringResource(R.string.newgoal_target),
                isError = state.targetError,
                onClick = { targetFocus.requestFocus() },
            ) {
                run {
                    TextValue(
                        value = state.target,
                        textColor = com.practice.goaltracker.ui.theme.MoneyColors.add(GoalTheme.colors.tint(state.tint), GoalTheme.colors.isDark),
                        visualTransformation = remember(state.currencySymbol) { AmountTransformation(state.currencySymbol) },
                        placeholder = state.currencySymbol + " 0",
                        onValueChange = onTargetChange,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done,
                        ),
                        modifier = Modifier.weight(1f).focusRequester(targetFocus),
                    )
                }
            }
        }

        // When: start, and the end either as a date or as a number of days.
        Group {
            LineRow(
                label = stringResource(R.string.newgoal_starts),
                isError = false,
                onClick = { pickerFor = DateField.Start },
            ) { ValueText(shortDate(state.startDate)) }
            GroupDivider()
            Box(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) { ModeSwitch(state.mode, onModeChange) }
            if (state.mode != EndMode.NoDeadline) GroupDivider()
            when (state.mode) {
                EndMode.NoDeadline -> Unit

                EndMode.ByDate -> LineRow(
                    label = if (state.endError) stringResource(R.string.newgoal_error_end) else stringResource(R.string.newgoal_ends),
                    isError = state.endError,
                    onClick = { pickerFor = DateField.End },
                ) { ValueText(shortDate(state.byDateEnd)) }

                EndMode.InDays -> Row(
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clickable { daysFocus.requestFocus() }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (state.endError) stringResource(R.string.newgoal_error_days) else stringResource(R.string.newgoal_days),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (state.endError) MaterialTheme.colorScheme.error else GoalTheme.colors.mute,
                            maxLines = 1,
                        )
                        val end = state.endDate
                        if (end != null) {
                            Text(
                                text = stringResource(R.string.newgoal_ends_on, shortDate(end)),
                                style = MaterialTheme.typography.labelMedium,
                                color = GoalTheme.colors.mute,
                                maxLines = 1,
                            )
                        }
                    }
                    TextValue(
                        value = state.days,
                        onValueChange = onDaysChange,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done,
                        ),
                        placeholder = "30",
                        centered = true,
                        modifier = Modifier.width(72.dp).focusRequester(daysFocus),
                    )
                    Text(
                        text = stringResource(R.string.newgoal_days_unit),
                        style = MaterialTheme.typography.titleMedium,
                        color = GoalTheme.colors.mute,
                        modifier = Modifier.padding(start = 10.dp),
                    )
                }
            }
        }

        // Why (an optional note) and the jar colour.
        Group {
            FieldLine(
                label = stringResource(R.string.newgoal_note),
                isError = false,
                onClick = { noteFocus.requestFocus() },
            ) {
                TextValue(
                    value = state.note,
                    placeholder = stringResource(R.string.newgoal_note_hint),
                    onValueChange = onNoteChange,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier.weight(1f).focusRequester(noteFocus),
                )
            }
            GroupDivider()
            // The jar colour: one line that swipes sideways, so the whole form fits with Create below.
            Row(
                Modifier.fillMaxWidth().height(48.dp).padding(start = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.newgoal_colour),
                    style = MaterialTheme.typography.bodyLarge,
                    color = GoalTheme.colors.mute,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(104.dp),
                )
                val dots = androidx.compose.foundation.rememberScrollState()
                val stepPx = with(androidx.compose.ui.platform.LocalDensity.current) { 42.dp.roundToPx() }
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    // Start with the chosen colour in sight (it can be far right when editing).
                    dots.scrollTo((JarTintKey.entries.indexOf(state.tint) - 2).coerceAtLeast(0) * stepPx)
                }
                Row(
                    Modifier
                        .weight(1f)
                        .horizontalScroll(dots)
                        .padding(end = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    JarTintKey.entries.forEach { key ->
                        TintDot(key = key, selected = key == state.tint, onClick = { onTintChange(key) })
                    }
                }
            }
        }
        }
        }

        CreateButton(enabled = !state.isSaving, isEditing = state.isEditing, onClick = onCreate)
    }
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

/** The New goal sheet's handle: small, and gone while the keyboard is up to leave room for the form. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun NewGoalSheetHandle() {
    if (WindowInsets.isImeVisible) {
        Spacer(Modifier.height(6.dp))
        return
    }
    Box(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(width = 32.dp, height = 4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
        )
    }
}

/** The header while typing: the same back button, jar and title, in one 40 dp line. */
@Composable
private fun SlimHeader(state: NewGoalUiState, onBack: () -> Unit) {
    val tint = GoalTheme.colors.tint(state.tint)
    Row(
        Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(GoalTheme.colors.card)
                .clickable(role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.detail_back),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(20.dp),
            )
        }
        Box(
            Modifier
                .size(width = 34.dp, height = 40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.background),
            contentAlignment = Alignment.Center,
        ) {
            Jar(fill = 0f, tint = state.tint, width = 20.dp, bodyHeight = 22.dp)
        }
        Text(
            text = stringResource(if (state.isEditing) R.string.newgoal_edit_title else R.string.new_goal),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        val perDay = state.perDay
        if (perDay != null) {
            Text(
                text = stringResource(R.string.newgoal_per_day, perDay),
                style = MaterialTheme.typography.bodyMedium,
                color = GoalTheme.colors.mute,
                maxLines = 1,
            )
        }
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
                .size(40.dp)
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
                .size(width = 48.dp, height = 56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(tint.background),
            contentAlignment = Alignment.Center,
        ) {
            Jar(fill = 0f, tint = state.tint, width = 30.dp, bodyHeight = 32.dp)
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(if (state.isEditing) R.string.newgoal_edit_title else R.string.new_goal),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            val perDay = state.perDay
            if (perDay != null) {
                Text(
                    text = stringResource(R.string.newgoal_per_day, perDay),
                    style = MaterialTheme.typography.bodyMedium,
                    color = GoalTheme.colors.mute,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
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

/** One white card holding several rows, the same look as the card on the Add money sheet. */
@Composable
private fun Group(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(GoalTheme.colors.card),
        content = content,
    )
}

@Composable
private fun GroupDivider() {
    Box(Modifier.padding(start = 16.dp).fillMaxWidth().height(1.dp).background(GoalTheme.colors.line))
}

/** Label above, value below: for text the user types. */
@Composable
private fun StackedRow(label: String, isError: Boolean, onClick: (() -> Unit)?, content: @Composable ColumnScope.() -> Unit) {
    val click = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Column(Modifier.fillMaxWidth().then(click).padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isError) MaterialTheme.colorScheme.error else GoalTheme.colors.mute,
            modifier = Modifier.padding(bottom = 2.dp),
        )
        content()
    }
}

/** Shows "৳ 50,000": the symbol first, thousands separated. The stored text stays plain digits. */
private class AmountTransformation(private val symbol: String) : androidx.compose.ui.text.input.VisualTransformation {
    override fun filter(text: androidx.compose.ui.text.AnnotatedString): androidx.compose.ui.text.input.TransformedText {
        val raw = text.text
        if (raw.isEmpty()) return androidx.compose.ui.text.input.TransformedText(text, androidx.compose.ui.text.input.OffsetMapping.Identity)
        val sep = raw.indexOfFirst { !it.isDigit() }
        val whole = if (sep < 0) raw else raw.substring(0, sep)
        val rest = if (sep < 0) "" else raw.substring(sep)
        val out = StringBuilder("$symbol ")
        val map = IntArray(raw.length + 1)
        map[0] = out.length
        for (i in whole.indices) {
            if (i > 0 && (whole.length - i) % 3 == 0) out.append(',')
            out.append(whole[i])
            map[i + 1] = out.length
        }
        for (j in rest.indices) {
            out.append(rest[j])
            map[whole.length + j + 1] = out.length
        }
        val mapping = object : androidx.compose.ui.text.input.OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = map[offset.coerceIn(0, raw.length)]
            override fun transformedToOriginal(offset: Int): Int {
                var best = 0
                for (i in 0..raw.length) if (map[i] <= offset) best = i
                return best
            }
        }
        return androidx.compose.ui.text.input.TransformedText(androidx.compose.ui.text.AnnotatedString(out.toString()), mapping)
    }
}

/** One compact line: label on the left, the typed value on the right. */
@Composable
private fun FieldLine(label: String, isError: Boolean, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(48.dp).clickable(onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isError) MaterialTheme.colorScheme.error else GoalTheme.colors.mute,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(104.dp),
        )
        content()
    }
}

/** Label on the left, value on the right: for dates and short numbers. */
@Composable
private fun LineRow(label: String, isError: Boolean, onClick: () -> Unit, value: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isError) MaterialTheme.colorScheme.error else GoalTheme.colors.mute,
            modifier = Modifier.weight(1f),
        )
        value()
    }
}

@Composable
private fun ValueText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(GoalTheme.colors.key)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}

@Composable
private fun TextValue(
    value: String,
    onValueChange: (String) -> Unit,
    keyboardOptions: KeyboardOptions,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    endAligned: Boolean = false,
    centered: Boolean = false,
    large: Boolean = false,
    textColor: Color = Color.Unspecified,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.titleMedium.copy(
            color = if (textColor == Color.Unspecified) MaterialTheme.colorScheme.onBackground else textColor,
            textAlign = when {
                centered -> androidx.compose.ui.text.style.TextAlign.Center
                endAligned -> androidx.compose.ui.text.style.TextAlign.End
                else -> androidx.compose.ui.text.style.TextAlign.Unspecified
            },
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        modifier = modifier.bringIntoViewOnFocus(),
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(GoalTheme.colors.key)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                contentAlignment = if (centered) Alignment.Center else Alignment.CenterStart,
            ) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.titleMedium,
                        color = GoalTheme.colors.mute.copy(alpha = 0.55f),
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
            .height(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(GoalTheme.colors.key)
            .padding(4.dp),
    ) {
        ModeItem(
            text = stringResource(R.string.newgoal_no_deadline),
            selected = mode == EndMode.NoDeadline,
            onClick = { onModeChange(EndMode.NoDeadline) },
            modifier = Modifier.weight(1f),
        )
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
            .clip(RoundedCornerShape(9.dp))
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
            .size(40.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.onBackground, CircleShape) else Modifier)
                .padding(if (selected) 4.dp else 3.dp)
                .clip(CircleShape)
                .background(GoalTheme.colors.tint(key).fill),
        )
    }
}

@Composable
private fun CreateButton(enabled: Boolean, isEditing: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(46.dp)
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

/**
 * Scrolls a field fully into view when it gets focus. The wait lets the keyboard finish opening
 * first, because the visible area only shrinks after that.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun Modifier.bringIntoViewOnFocus(): Modifier = composed {
    val requester = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    this
        .bringIntoViewRequester(requester)
        .onFocusEvent { state ->
            if (state.isFocused) {
                scope.launch {
                    kotlinx.coroutines.delay(350)
                    requester.bringIntoView()
                }
            }
        }
}
