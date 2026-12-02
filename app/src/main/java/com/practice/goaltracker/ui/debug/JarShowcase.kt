package com.practice.goaltracker.ui.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.practice.goaltracker.ui.components.Jar
import com.practice.goaltracker.ui.components.JarDefaults
import com.practice.goaltracker.ui.theme.GoalTheme
import com.practice.goaltracker.ui.theme.GoalTrackerTheme
import com.practice.goaltracker.ui.theme.JarTintKey

/**
 * TEMPORARY (step 7): shows every jar so you can check it on the phone.
 * Step 8 removes this screen when the real Home list arrives.
 */
@Composable
fun JarShowcaseScreen() {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        listOf(0f to null, 0.35f to 0.5f, 1f to 1f).forEach { (fill, expected) ->
            JarSheet(fill, expected)
        }
        Spacer(Modifier.height(96.dp))
    }
}

/** The four tints, large jar on top and the small row jar below each. */
@Composable
internal fun JarSheet(fill: Float, expected: Float?) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            JarTintKey.entries.forEach { tint ->
                Jar(
                    fill = fill,
                    tint = tint,
                    width = 72.dp,
                    bodyHeight = 92.dp,
                    expected = expected,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            JarTintKey.entries.forEach { tint ->
                Row(
                    Modifier
                        .background(GoalTheme.colors.tint(tint).background, RoundedCornerShape(18.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Jar(fill = fill, tint = tint, expected = expected)
                }
            }
        }
    }
}

private fun Modifier: Modifier = this.width(320.dp)

@Composable
private fun LargeSheet(fill: Float, expected: Float?) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Jar(fill, JarTintKey.Sage, width = JarDefaults.LargeWidth, bodyHeight = JarDefaults.LargeBodyHeight, expected = expected)
        Jar(fill, JarTintKey.Sand, width = JarDefaults.LargeWidth, bodyHeight = JarDefaults.LargeBodyHeight, expected = expected)
    }
}

@Composable
private fun PreviewPage(dark: Boolean, fill: Float, expected: Float?) {
    GoalTrackerTheme(darkTheme = dark) {
        Column(
            Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            JarSheet(fill, expected)
            LargeSheet(fill, expected)
        }
    }
}

@Preview(name = "0% light", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun JarEmptyLight() = PreviewPage(false, 0f, null)

@Preview(name = "35% light", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun JarMiddleLight() = PreviewPage(false, 0.35f, 0.5f)

@Preview(name = "100% light", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun JarFullLight() = PreviewPage(false, 1f, 1f)

@Preview(name = "0% dark", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun JarEmptyDark() = PreviewPage(true, 0f, null)

@Preview(name = "35% dark", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun JarMiddleDark() = PreviewPage(true, 0.35f, 0.5f)

@Preview(name = "100% dark", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun JarFullDark() = PreviewPage(true, 1f, 1f)
