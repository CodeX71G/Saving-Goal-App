package com.practice.goaltracker.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.selection.selectable
import com.practice.goaltracker.R
import com.practice.goaltracker.ui.theme.GoalTheme
import com.practice.goaltracker.ui.theme.GoalTrackerTheme
import com.practice.goaltracker.ui.theme.PillShape

enum class NavTab(@DrawableRes val icon: Int, val label: Int) {
    Goals(R.drawable.ic_nav_goals, R.string.nav_goals),
    Insights(R.drawable.ic_nav_insights, R.string.nav_insights),
    Calendar(R.drawable.ic_nav_calendar, R.string.nav_calendar),
    Settings(R.drawable.ic_nav_settings, R.string.nav_settings),
}

private val BarHeight = 58.dp
private val FabSize = 60.dp
private val FabRise = 24.dp

/**
 * Bottom bar "D" from the canvas: solid dark green, white icons and labels,
 * a lighter pill behind the active tab and a raised white + circle in the middle.
 * Order: Goals, Insights, [+], Calendar, Settings.
 */
@Composable
fun GoalBottomBar(
    selected: NavTab,
    onTabClick: (NavTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GoalTheme.colors
    // A floating capsule with a little space around it, so the list shows at its sides and below.
    Box(
        modifier = modifier
            .fillMaxWidth()
            // Fades the list out behind the capsule, so rows never poke out around or below it.
            .background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.4f to MaterialTheme.colorScheme.background,
                    1f to MaterialTheme.colorScheme.background,
                ),
            )
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(top = FabRise)
                .fillMaxWidth()
                .height(BarHeight)
                .shadow(10.dp, RoundedCornerShape(30.dp), ambientColor = Color(0x4016201B), spotColor = Color(0x4016201B))
                .clip(RoundedCornerShape(30.dp))
                .background(colors.navBar),
        ) {
            BarTab(NavTab.Goals, selected == NavTab.Goals, onTabClick, Modifier.weight(1f))
            BarTab(NavTab.Insights, selected == NavTab.Insights, onTabClick, Modifier.weight(1f))
            Spacer(Modifier.width(FabSize + 12.dp))
            BarTab(NavTab.Calendar, selected == NavTab.Calendar, onTabClick, Modifier.weight(1f))
            BarTab(NavTab.Settings, selected == NavTab.Settings, onTabClick, Modifier.weight(1f))
        }
        // Sits half above the bar. The Box is taller than the bar, so touches still land.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(FabSize)
                .shadow(8.dp, CircleShape, ambientColor = Color(0x3316201B), spotColor = Color(0x3316201B))
                .background(colors.card, CircleShape)
                .border(4.dp, colors.navBar, CircleShape)
                .clickable(onClickLabel = stringResource(R.string.new_goal), role = Role.Button, onClick = onAddClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = stringResource(R.string.new_goal),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

@Composable
private fun BarTab(
    tab: NavTab,
    active: Boolean,
    onClick: (NavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GoalTheme.colors
    val content = if (active) colors.navContent else colors.navContentMuted
    Column(
        modifier = modifier
            .fillMaxHeight()
            .selectable(selected = active, role = Role.Tab, onClick = { onClick(tab) }),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 60.dp, height = 28.dp)
                .background(if (active) colors.navActivePill else Color.Transparent, PillShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(tab.icon),
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = stringResource(tab.label),
            color = content,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Preview(name = "Bar light", widthDp = 390, heightDp = 130)
@Composable
private fun GoalBottomBarLightPreview() {
    GoalTrackerTheme(darkTheme = false) {
        GoalBottomBar(selected = NavTab.Goals, onTabClick = {}, onAddClick = {})
    }
}

@Preview(name = "Bar dark", widthDp = 390, heightDp = 130)
@Composable
private fun GoalBottomBarDarkPreview() {
    GoalTrackerTheme(darkTheme = true) {
        GoalBottomBar(selected = NavTab.Calendar, onTabClick = {}, onAddClick = {})
    }
}
