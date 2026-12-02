package com.practice.goaltracker.ui.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.practice.goaltracker.R
import com.practice.goaltracker.domain.Goal
import com.practice.goaltracker.ui.theme.GoalTheme
import com.practice.goaltracker.ui.theme.GoalTrackerTheme
import com.practice.goaltracker.ui.theme.JarTintKey
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Currency

/** Developer only (step 4). Lists saved goals and adds sample ones. Removed in step 6. */
@Composable
fun DebugDataPanel(
    modifier: Modifier = Modifier,
    viewModel: DebugDataViewModel = viewModel(factory = DebugDataViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val names = stringArrayResource(R.array.debug_sample_names)
    DebugDataContent(
        state = state,
        onAddSample = {
            val count = state.active.size + state.completedCount
            viewModel.addSampleGoal(names[count % names.size])
        },
        modifier = modifier,
    )
}

@Composable
private fun DebugDataContent(
    state: DebugDataState,
    onAddSample: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val goal = GoalTheme.colors
    val money = NumberFormat.getCurrencyInstance().apply {
        currency = Currency.getInstance(state.currencyCode)
        maximumFractionDigits = 0
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.debug_data),
                style = MaterialTheme.typography.labelLarge,
                color = goal.mute,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(
                    R.string.debug_counts,
                    state.active.size,
                    state.completedCount,
                    state.currencyCode,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = goal.mute,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(goal.card),
        ) {
            state.active.forEachIndexed { index, item ->
                if (index > 0) HorizontalDivider(color = goal.line)
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val tint = JarTintKey.entries.firstOrNull { it.name == item.jarTint } ?: JarTintKey.Sage
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(goal.tint(tint).fill)
                    )
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp),
                    )
                    Text(
                        text = stringResource(
                            R.string.debug_saved_of,
                            money.format(item.savedMinor / 100.0),
                            money.format(item.targetMinor / 100.0),
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = goal.mute,
                    )
                }
            }
        }

        FilledTonalButton(onClick = onAddSample) {
            Text(stringResource(R.string.debug_add_sample))
        }
    }
}

@PreviewLightDark
@Composable
private fun DebugDataContentPreview() {
    val today = LocalDate.of(2026, 12, 2)
    val sample = listOf(
        Goal("1", "Wedding fund", 1_200_000, 780_000, today.minusDays(90), today.plusDays(120), "Sage", null, 0, 0),
        Goal("2", "New laptop", 180_000, 40_000, today.minusDays(10), today.plusDays(25), "Sky", null, 0, 0),
    )
    GoalTrackerTheme {
        Surface {
            DebugDataContent(
                state = DebugDataState(active = sample, completedCount = 1, currencyCode = "USD"),
                onAddSample = {},
                modifier = Modifier.padding(20.dp),
            )
        }
    }
}
