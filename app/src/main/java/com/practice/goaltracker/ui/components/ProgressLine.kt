package com.practice.goaltracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.practice.goaltracker.ui.theme.GoalTheme

/**
 * Thin line for one goal: [fraction] is the saved share, [todayFraction] is where today
 * sits between start and end (the small upright marker). Both 0f..1f.
 */
@Composable
fun ProgressLine(
    fraction: Float,
    todayFraction: Float?,
    fillColor: Color,
    modifier: Modifier = Modifier,
) {
    val trackColor = GoalTheme.colors.key
    val markerColor = MaterialTheme.colorScheme.onBackground
    Canvas(modifier.fillMaxWidth().height(10.dp)) {
        val trackHeight = 4.dp.toPx()
        val trackTop = 3.dp.toPx()
        val radius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
        drawRoundRect(trackColor, Offset(0f, trackTop), Size(size.width, trackHeight), radius)
        val filled = size.width * fraction.coerceIn(0f, 1f)
        if (filled > 0f) {
            drawRoundRect(fillColor, Offset(0f, trackTop), Size(filled, trackHeight), radius)
        }
        // The tick sits at the head of the filled part: where the saved money has reached.
        if (todayFraction != null && filled > 0f) {
            val markerWidth = 2.dp.toPx()
            val x = (filled - markerWidth / 2f)
                .coerceIn(0f, size.width - markerWidth)
            drawRoundRect(
                markerColor,
                Offset(x, 0f),
                Size(markerWidth, 10.dp.toPx()),
                CornerRadius(markerWidth / 2f, markerWidth / 2f),
            )
        }
    }
}
