package com.practice.goaltracker.ui.reminders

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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.practice.goaltracker.ui.components.ScreenFrame
import com.practice.goaltracker.GoalTrackerApp
import com.practice.goaltracker.R
import com.practice.goaltracker.domain.ReminderKind
import com.practice.goaltracker.ui.components.GoalRow
import com.practice.goaltracker.ui.components.GoalRowDivider
import com.practice.goaltracker.ui.components.Jar
import com.practice.goaltracker.ui.components.PreviewRows
import com.practice.goaltracker.ui.theme.GoalTheme
import com.practice.goaltracker.ui.theme.GoalTrackerTheme
import com.practice.goaltracker.ui.theme.JarTintKey
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The page the bell opens: upcoming reminders as Home-style rows. */
@Composable
fun RemindersScreen(
    onBack: () -> Unit,
    onGoalClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val app = LocalContext.current.applicationContext as GoalTrackerApp
    val viewModel: RemindersViewModel = viewModel(factory = RemindersViewModel.factory(app.container))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RemindersContent(state, onBack, onGoalClick, modifier)
}

@Composable
fun RemindersContent(
    state: RemindersUiState,
    onBack: () -> Unit,
    onGoalClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GoalTheme.colors
    val sage = colors.sage.background
    val sand = colors.sand.background
    val dateFormat = remember { DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()) }

    ScreenFrame(
        header = {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.card)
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
            Text(
                text = stringResource(R.string.reminders_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        Spacer(Modifier.height(18.dp))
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

        if (!state.isLoading) {
            if (state.items.isEmpty()) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(top = top)
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Jar(fill = 0f, tint = JarTintKey.Sand, width = 96.dp, bodyHeight = 118.dp)
                    Spacer(Modifier.height(22.dp))
                    Text(
                        text = stringResource(R.string.reminders_empty),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(60.dp))
                }
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = top, bottom = bottom)
                        .navigationBarsPadding(),
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(colors.card),
                    ) {
                        state.items.forEachIndexed { index, item ->
                            if (index > 0) GoalRowDivider()
                            val kind = stringResource(
                                if (item.kind == ReminderKind.Deadline) R.string.reminders_deadline
                                else R.string.reminders_deposit,
                            )
                            val whenText = when (item.date) {
                                state.today -> stringResource(R.string.calendar_today)
                                state.today.plusDays(1) -> stringResource(R.string.calendar_tomorrow)
                                else -> item.date.format(dateFormat)
                            }
                            GoalRow(
                                row = item.row,
                                onClick = { onGoalClick(item.row.id) },
                                caption = stringResource(R.string.reminders_caption, kind, whenText),
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

private val PreviewToday: LocalDate = LocalDate.of(2026, 12, 2)

private val PreviewState = RemindersUiState(
    isLoading = false,
    today = PreviewToday,
    items = listOf(
        ReminderItem("a", ReminderKind.Deposit, PreviewToday, PreviewRows[0]),
        ReminderItem("b", ReminderKind.Deadline, PreviewToday.plusDays(1), PreviewRows[1]),
        ReminderItem("c", ReminderKind.Deadline, PreviewToday.plusDays(6), PreviewRows[1]),
    ),
)

@Preview(name = "Light", showBackground = true, widthDp = 390, heightDp = 780)
@Composable
private fun RemindersLightPreview() {
    GoalTrackerTheme(darkTheme = false) { RemindersContent(PreviewState, {}, {}) }
}

@Preview(name = "Dark", showBackground = true, widthDp = 390, heightDp = 780, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun RemindersDarkPreview() {
    GoalTrackerTheme(darkTheme = true) { RemindersContent(PreviewState, {}, {}) }
}

@Preview(name = "Empty light", showBackground = true, widthDp = 390, heightDp = 780)
@Composable
private fun RemindersEmptyPreview() {
    GoalTrackerTheme(darkTheme = false) { RemindersContent(RemindersUiState(isLoading = false), {}, {}) }
}
