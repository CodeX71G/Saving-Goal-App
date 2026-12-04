package com.practice.goaltracker.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.practice.goaltracker.R
import com.practice.goaltracker.domain.GoalStatus
import com.practice.goaltracker.ui.theme.GoalTheme
import com.practice.goaltracker.ui.theme.GoalTrackerTheme
import com.practice.goaltracker.ui.theme.JarTintKey

/** Everything one Home row shows, already formatted. Built by the HomeViewModel. */
data class GoalRowUi(
    val id: String,
    val name: String,
    val tint: JarTintKey,
    /** Saved share 0f..1f: jar fill and progress line. */
    val fill: Float,
    /** Position of today between start and end, 0f..1f. */
    val todayFraction: Float,
    val status: GoalStatus,
    val daysLeft: Int,
    val isOverdue: Boolean,
    val isCompleted: Boolean,
    /** Short date such as "Nov 20", used by completed rows. */
    val reachedLabel: String,
    val savedText: String,
    val targetText: String,
    /** "$1,200 ahead", "$800 behind" or "On track". Empty means use the plain status word. */
    val statusText: String = "",
    /** False for a goal with no end date: no days-left caption and no today marker. */
    val hasDeadline: Boolean = true,
)

/** One row of the Home list: jar, name and amount, days left and target, thin line, status. */
@Composable
fun GoalRow(
    row: GoalRowUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Replaces the left caption under the name (the Calendar uses "Deadline"). */
    caption: String? = null,
) {
    val colors = GoalTheme.colors
    val tint = colors.tint(row.tint)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.padding(top = 2.dp)) {
            AnimatedJar(
                fill = row.fill,
                tint = row.tint,
                width = JarDefaults.SmallWidth,
                bodyHeight = 46.dp,
                expected = if (row.isCompleted || !row.hasDeadline) null else row.todayFraction,
            )
        }
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = row.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = row.savedText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = caption ?: if (row.isCompleted) {
                        stringResource(R.string.home_reached, row.reachedLabel)
                    } else {
                        daysLeftText(row)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mute,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (row.isCompleted) {
                    Text(
                        text = stringResource(R.string.home_done),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.ahead,
                        maxLines = 1,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.home_of_target, row.targetText),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mute,
                        maxLines = 1,
                    )
                }
            }
            if (!row.isCompleted) {
                Spacer(Modifier.height(7.dp))
                ProgressLine(
                    fraction = row.fill,
                    todayFraction = if (row.hasDeadline) row.todayFraction else null,
                    fillColor = tint.ink,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = row.statusText.ifEmpty {
                        stringResource(
                            when (row.status) {
                                GoalStatus.Behind -> R.string.status_behind
                                GoalStatus.OnTrack -> R.string.status_on_track
                                GoalStatus.Ahead -> R.string.status_ahead
                            },
                        )
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.mute,
                )
            }
        }
    }
}

@Composable
private fun daysLeftText(row: GoalRowUi): String = when {
    !row.hasDeadline -> stringResource(R.string.newgoal_no_deadline)
    row.isOverdue -> stringResource(R.string.home_overdue)
    row.daysLeft == 0 -> stringResource(R.string.home_due_today)
    else -> LocalContext.current.resources
        .getQuantityString(R.plurals.home_days_left, row.daysLeft, row.daysLeft)
}

/** The thin line between two rows, starting under the text like the canvas. */
@Composable
fun GoalRowDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(start = 76.dp),
        thickness = 1.dp,
        color = GoalTheme.colors.line,
    )
}

/** Sample rows for previews. */
internal val PreviewRows = listOf(
    GoalRowUi("1", "Trip to Bali", JarTintKey.Sky, 0.34f, 0.511f, GoalStatus.Behind, 45, false, false, "", "$820", "$2,400"),
    GoalRowUi("2", "MacBook Air", JarTintKey.Sand, 0.57f, 0.506f, GoalStatus.Ahead, 89, false, false, "", "$850", "$1,499"),
    GoalRowUi("3", "Wedding fund with a very long name that must be cut", JarTintKey.Sage, 0.2f, 0.2f, GoalStatus.OnTrack, 1, false, false, "", "$4,000", "$20,000"),
)

@Preview(name = "Light", showBackground = true, backgroundColor = 0xFFF2EFE8)
@Composable
private fun GoalRowLightPreview() {
    GoalTrackerTheme(darkTheme = false) { PreviewList() }
}

@Preview(name = "Dark", showBackground = true, backgroundColor = 0xFF0F1311, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun GoalRowDarkPreview() {
    GoalTrackerTheme(darkTheme = true) { PreviewList() }
}

@Composable
private fun PreviewList() {
    Column(
        Modifier
            .padding(16.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(GoalTheme.colors.card),
    ) {
        PreviewRows.forEachIndexed { index, row ->
            if (index > 0) GoalRowDivider()
            GoalRow(row, onClick = {})
        }
    }
}
