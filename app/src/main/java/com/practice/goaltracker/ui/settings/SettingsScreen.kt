package com.practice.goaltracker.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import android.provider.Settings
import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.practice.goaltracker.ui.components.ScreenFrame
import com.practice.goaltracker.GoalTrackerApp
import com.practice.goaltracker.R
import com.practice.goaltracker.data.settings.ThemeMode
import com.practice.goaltracker.domain.ReminderPlanner
import com.practice.goaltracker.ui.theme.GoalTheme
import com.practice.goaltracker.ui.theme.GoalTrackerTheme
import com.practice.goaltracker.ui.theme.JarTint
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private enum class PendingAction { EnableReminders, SendTest }

private class SettingsNotice(
    val icon: Int,
    val tone: com.practice.goaltracker.ui.components.NoticeTone,
    val title: String,
    val message: String,
)

/** The Settings tab: theme, reminders, currency, about. Every choice is saved the moment it is tapped. */
@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as GoalTrackerApp
    val viewModel: SettingsViewModel = viewModel(viewModelStoreOwner = androidx.activity.compose.LocalActivity.current as androidx.activity.ComponentActivity, factory = SettingsViewModel.factory(app.container))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // A short popup after something worked (or failed).
    var notice by remember { mutableStateOf<SettingsNotice?>(null) }
    notice?.let { n ->
        com.practice.goaltracker.ui.components.NoticeDialog(
            icon = n.icon,
            tone = n.tone,
            title = n.title,
            message = n.message,
            onDismiss = { notice = null },
        )
    }
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull()
            .orEmpty()
    }
    // Android 13+ asks before the first notification. The tapped action waits for the answer.
    var pendingAction by remember { mutableStateOf<PendingAction?>(null) }
    fun perform(action: PendingAction) {
        when (action) {
            PendingAction.EnableReminders -> {
                viewModel.setRemindersEnabled(true)
                notice = SettingsNotice(
                    icon = R.drawable.ic_notifications,
                    tone = com.practice.goaltracker.ui.components.NoticeTone.Success,
                    title = context.getString(R.string.notice_reminders_on_title),
                    message = context.getString(
                        R.string.notice_reminders_on_text,
                        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).format(state.reminderTime),
                    ),
                )
                // Android 12+: exact alarms need the user's OK in a system page, or reminders can be late.
                if (!app.container.reminderScheduler.canScheduleExact()) {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")),
                        )
                    }
                }
            }
            PendingAction.SendTest -> viewModel.sendTestReminder()
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val action = pendingAction
        pendingAction = null
        if (granted && action != null) perform(action)
    }
    fun withPermission(action: PendingAction) {
        val missing = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (missing) {
            pendingAction = action
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            perform(action)
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            viewModel.backup(context.contentResolver, uri) { ok ->
                notice = if (ok) {
                    SettingsNotice(
                        R.drawable.ic_check_circle,
                        com.practice.goaltracker.ui.components.NoticeTone.Success,
                        context.getString(R.string.notice_backup_done_title),
                        context.getString(R.string.notice_backup_done_text),
                    )
                } else {
                    SettingsNotice(
                        R.drawable.ic_info,
                        com.practice.goaltracker.ui.components.NoticeTone.Error,
                        context.getString(R.string.notice_backup_failed_title),
                        context.getString(R.string.notice_failed_text),
                    )
                }
            }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.restore(context.contentResolver, uri) { result ->
                notice = if (result == null) {
                    SettingsNotice(
                        R.drawable.ic_info,
                        com.practice.goaltracker.ui.components.NoticeTone.Error,
                        context.getString(R.string.notice_restore_failed_title),
                        context.getString(R.string.settings_restore_failed),
                    )
                } else {
                    SettingsNotice(
                        R.drawable.ic_replay,
                        com.practice.goaltracker.ui.components.NoticeTone.Success,
                        context.getString(R.string.notice_restore_done_title),
                        context.getString(R.string.notice_restore_done_text, result.goals, result.entries),
                    )
                }
            }
        }
    }

    SettingsContent(
        state = state,
        version = version,
        onThemeChange = viewModel::setThemeMode,
        onCurrencyChange = { code ->
            viewModel.setCurrency(code)
            notice = SettingsNotice(
                R.drawable.ic_payments,
                com.practice.goaltracker.ui.components.NoticeTone.Success,
                context.getString(R.string.notice_currency_title),
                context.getString(
                    R.string.notice_currency_text,
                    com.practice.goaltracker.domain.MoneyFormat.symbol(code),
                    code,
                ),
            )
        },
        onRemindersChange = { on ->
            if (on) {
                withPermission(PendingAction.EnableReminders)
            } else {
                viewModel.setRemindersEnabled(false)
                notice = SettingsNotice(
                    icon = R.drawable.ic_notifications,
                    tone = com.practice.goaltracker.ui.components.NoticeTone.Info,
                    title = context.getString(R.string.notice_reminders_off_title),
                    message = context.getString(R.string.notice_reminders_off_text),
                )
            }
        },
        onSendTest = { withPermission(PendingAction.SendTest) },
        onBatterySettings = {
            // The phone's own page where the app can be allowed to run in the background.
            runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
        },
        onReminderTimeChange = viewModel::setReminderTime,
        onBackup = { backupLauncher.launch("goal-tracker-backup.json") },
        onRestore = { restoreLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain", "*/*")) },
        onAppLockChange = { on ->
            val keyguard = context.getSystemService(android.app.KeyguardManager::class.java)
            if (on && !keyguard.isDeviceSecure) {
                Toast.makeText(context, R.string.settings_lock_needs_screen_lock, Toast.LENGTH_LONG).show()
            } else {
                viewModel.setAppLock(on)
                if (on) {
                    notice = SettingsNotice(
                        R.drawable.ic_lock,
                        com.practice.goaltracker.ui.components.NoticeTone.Success,
                        context.getString(R.string.notice_lock_on_title),
                        context.getString(R.string.notice_lock_on_text),
                    )
                }
            }
        },
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(
    state: SettingsUiState,
    version: String,
    onThemeChange: (ThemeMode) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onRemindersChange: (Boolean) -> Unit = {},
    onSendTest: () -> Unit = {},
    onBatterySettings: () -> Unit = {},
    onReminderTimeChange: (Int, Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    onBackup: () -> Unit = {},
    onRestore: () -> Unit = {},
    onAppLockChange: (Boolean) -> Unit = {},
) {
    val colors = GoalTheme.colors
    val reminderTime = remember(state.reminderTime) {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).format(state.reminderTime)
    }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    val sage = colors.sage.background
    val sand = colors.sand.background
    var showCurrencies by rememberSaveable { mutableStateOf(false) }

    ScreenFrame(
        header = {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
            )
        },
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .drawBehind {
                // Same two soft washes as Home.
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
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = top, bottom = bottom),
        ) {
            SectionLabel(R.string.settings_theme)
            SettingsCard {
                ThemePicker(selected = state.themeMode, onSelect = onThemeChange)
            }

            SectionLabel(R.string.settings_reminders)
            SettingsCard {
                SettingsRow(
                    icon = R.drawable.ic_notifications,
                    tint = colors.sky,
                    title = stringResource(R.string.settings_daily_reminder),
                    value = reminderTime,
                    onClick = { showTimePicker = true },
                    trailing = { ReminderSwitch(state.remindersEnabled, onRemindersChange) },
                )
                RowDivider()
                SettingsRow(
                    icon = R.drawable.ic_check_circle,
                    tint = colors.sage,
                    title = stringResource(R.string.settings_send_test),
                    showChevron = true,
                    onClick = onSendTest,
                )
                RowDivider()
                SettingsRow(
                    icon = R.drawable.ic_info,
                    tint = colors.sand,
                    title = stringResource(R.string.settings_background),
                    showChevron = true,
                    onClick = onBatterySettings,
                )
            }

            SectionLabel(R.string.settings_money)
            SettingsCard {
                SettingsRow(
                    icon = R.drawable.ic_payments,
                    tint = colors.sand,
                    title = stringResource(R.string.settings_currency),
                    value = state.currency.label,
                    showChevron = true,
                    onClick = { showCurrencies = true },
                )
            }

            SectionLabel(R.string.settings_data)
            SettingsCard {
                SettingsRow(
                    icon = R.drawable.ic_archive,
                    tint = colors.sky,
                    title = stringResource(R.string.settings_backup),
                    showChevron = true,
                    onClick = onBackup,
                )
                RowDivider()
                SettingsRow(
                    icon = R.drawable.ic_replay,
                    tint = colors.sand,
                    title = stringResource(R.string.settings_restore),
                    showChevron = true,
                    onClick = onRestore,
                )
                RowDivider()
                SettingsRow(
                    icon = R.drawable.ic_check_circle,
                    tint = colors.sage,
                    title = stringResource(R.string.settings_app_lock),
                    trailing = { ReminderSwitch(state.appLockEnabled, onAppLockChange) },
                )
            }

            SectionLabel(R.string.settings_about)
            SettingsCard {
                SettingsRow(
                    icon = R.drawable.ic_nav_goals,
                    tint = colors.sage,
                    title = stringResource(R.string.settings_app),
                    value = stringResource(R.string.app_name),
                )
                RowDivider()
                SettingsRow(
                    icon = R.drawable.ic_info,
                    tint = colors.sky,
                    title = stringResource(R.string.settings_version),
                    value = version,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showTimePicker) {
        val pickerState = rememberTimePickerState(
            initialHour = state.reminderTime.hour,
            initialMinute = state.reminderTime.minute,
            is24Hour = android.text.format.DateFormat.is24HourFormat(LocalContext.current),
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    onReminderTimeChange(pickerState.hour, pickerState.minute)
                    showTimePicker = false
                }) { Text(stringResource(R.string.settings_time_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text(stringResource(R.string.settings_time_cancel)) }
            },
            title = { Text(stringResource(R.string.settings_daily_reminder)) },
            text = {
                // The chosen AM or PM is solid green with white text, the other one stays pale.
                TimePicker(
                    state = pickerState,
                    colors = androidx.compose.material3.TimePickerDefaults.colors(
                        periodSelectorSelectedContainerColor = MaterialTheme.colorScheme.primary,
                        periodSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                        periodSelectorUnselectedContainerColor = GoalTheme.colors.key,
                        periodSelectorUnselectedContentColor = GoalTheme.colors.mute,
                        periodSelectorBorderColor = GoalTheme.colors.line,
                    ),
                )
            },
        )
    }

    if (showCurrencies) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scope = rememberCoroutineScope()
        ModalBottomSheet(
            onDismissRequest = { showCurrencies = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            CurrencyList(
                selectedCode = state.currency.code,
                onPick = { code ->
                    onCurrencyChange(code)
                    scope.launch { sheetState.hide() }.invokeOnCompletion { showCurrencies = false }
                },
            )
        }
    }
}

@Composable
private fun SectionLabel(text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.labelLarge,
        color = GoalTheme.colors.mute,
        modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 18.dp, bottom = 8.dp),
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(GoalTheme.colors.card),
    ) {
        content()
    }
}

@Composable
private fun RowDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 66.dp)
            .height(1.dp)
            .background(GoalTheme.colors.line),
    )
}

@Composable
private fun SettingsRow(
    icon: Int,
    tint: JarTint,
    title: String,
    modifier: Modifier = Modifier,
    value: String = "",
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val clickable = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    // Icon tiles look the same in light and dark mode.
    val now = GoalTheme.colors
    val fixed = when (tint) {
        now.sage -> com.practice.goaltracker.ui.theme.LightGoalColors.sage
        now.sand -> com.practice.goaltracker.ui.theme.LightGoalColors.sand
        now.sky -> com.practice.goaltracker.ui.theme.LightGoalColors.sky
        now.blush -> com.practice.goaltracker.ui.theme.LightGoalColors.blush
        else -> tint
    }
    Row(
        modifier
            .fillMaxWidth()
            .then(clickable)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier
                .size(38.dp)
                .background(fixed.background, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = fixed.ink,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        if (value.isNotEmpty()) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = GoalTheme.colors.mute,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showChevron) {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = GoalTheme.colors.mute,
                modifier = Modifier.size(20.dp),
            )
        }
        trailing?.invoke()
    }
}

/** Green track and lime thumb, like the canvas. */
@Composable
private fun ReminderSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    // Moves at once when touched; the saved value (which arrives a moment later) takes over after.
    var shown by remember { mutableStateOf(checked) }
    androidx.compose.runtime.LaunchedEffect(checked, shown) {
        if (shown != checked) {
            kotlinx.coroutines.delay(700)
            shown = checked
        }
    }
    Switch(
        checked = shown,
        onCheckedChange = {
            shown = it
            onCheckedChange(it)
        },
        colors = SwitchDefaults.colors(
            checkedThumbColor = com.practice.goaltracker.ui.theme.LightGoalColors.lime,
            checkedTrackColor = com.practice.goaltracker.ui.theme.BrandLight,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = GoalTheme.colors.mute,
            uncheckedTrackColor = GoalTheme.colors.line,
            uncheckedBorderColor = Color.Transparent,
        ),
    )
}

// Fixed colors for the little page drawings: they show each theme, whatever the app theme is now.
private val MiniLightPage = Color(0xFFF2EFE8)
private val MiniLightInk = Color(0xFF16201B)
private val MiniDarkPage = Color(0xFF16201B)
private val MiniDarkInk = Color(0xFFE9ECE6)

@Composable
private fun ThemePicker(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ThemeOption(ThemeMode.System, R.string.settings_theme_system, selected, onSelect, Modifier.weight(1f))
        ThemeOption(ThemeMode.Light, R.string.settings_theme_light, selected, onSelect, Modifier.weight(1f))
        ThemeOption(ThemeMode.Dark, R.string.settings_theme_dark, selected, onSelect, Modifier.weight(1f))
    }
}

@Composable
private fun ThemeOption(
    mode: ThemeMode,
    label: Int,
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isSelected = mode == selected
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(mode) }),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clip(shape)
                .border(
                    width = 2.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else GoalTheme.colors.line,
                    shape = shape,
                ),
        ) {
            when (mode) {
                ThemeMode.System -> {
                    MiniPage(MiniLightPage, MiniLightInk, 0.5f, Modifier.weight(1f))
                    MiniPage(MiniDarkPage, MiniDarkInk, 0.3f, Modifier.weight(1f))
                }
                ThemeMode.Light -> MiniPage(MiniLightPage, MiniLightInk, 0.5f, Modifier.weight(1f))
                ThemeMode.Dark -> MiniPage(MiniDarkPage, MiniDarkInk, 0.5f, Modifier.weight(1f))
            }
        }
        Text(
            text = stringResource(label),
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) MaterialTheme.colorScheme.onBackground else GoalTheme.colors.mute,
        )
    }
}

/** A tiny page drawing: a title bar and two blocks. */
@Composable
private fun MiniPage(page: Color, ink: Color, blockAlpha: Float, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxHeight()
            .background(page)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth(0.7f)
                .height(8.dp)
                .background(ink, RoundedCornerShape(4.dp)),
        )
        repeat(2) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .background(ink.copy(alpha = blockAlpha), RoundedCornerShape(6.dp)),
            )
        }
    }
}

@Composable
private fun CurrencyList(selectedCode: String, onPick: (String) -> Unit) {
    val options = remember(selectedCode) { allCurrencyOptions(selectedCode) }
    Text(
        text = stringResource(R.string.settings_currency),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
    )
    LazyColumn(Modifier.navigationBarsPadding()) {
        items(options, key = { it.code }) { option ->
            val isSelected = option.code == selectedCode
            Row(
                Modifier
                    .fillMaxWidth()
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onPick(option.code) })
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = option.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = GoalTheme.colors.mute,
                    maxLines = 1,
                )
                Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                    if (isSelected) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check_circle),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

private val PreviewState = SettingsUiState(
    themeMode = ThemeMode.System,
    currency = CurrencyOption("USD", "US Dollar", "$"),
)

@Preview(name = "Light", showBackground = true, widthDp = 390, heightDp = 780)
@Composable
private fun SettingsLightPreview() {
    GoalTrackerTheme(darkTheme = false) { SettingsContent(PreviewState, "1.0", {}, {}) }
}

@Preview(name = "Dark", showBackground = true, widthDp = 390, heightDp = 780, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsDarkPreview() {
    GoalTrackerTheme(darkTheme = true) { SettingsContent(PreviewState.copy(themeMode = ThemeMode.Dark), "1.0", {}, {}) }
}
