package com.practice.goaltracker.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.practice.goaltracker.R
import com.practice.goaltracker.ui.components.GoalBottomBar
import com.practice.goaltracker.ui.components.NavTab
import com.practice.goaltracker.ui.debug.JarShowcaseScreen
import com.practice.goaltracker.ui.theme.GoalTheme

/** The whole app frame: tab content above, bottom bar below, New goal sheet on top. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val selected = when {
        destination?.hasRoute(InsightsRoute::class) == true -> NavTab.Insights
        destination?.hasRoute(CalendarRoute::class) == true -> NavTab.Calendar
        destination?.hasRoute(SettingsRoute::class) == true -> NavTab.Settings
        else -> NavTab.Goals
    }
    var showNewGoal by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            GoalBottomBar(
                selected = selected,
                onTabClick = { navController.navigateToTab(it) },
                onAddClick = { showNewGoal = true },
            )
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = GoalsRoute,
            modifier = Modifier.padding(padding),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
        ) {
            composable<GoalsRoute> { JarShowcaseScreen() } // TEMP step 7: replaced by Home in step 8
            composable<InsightsRoute> { EmptyScreen(stringResource(R.string.nav_insights)) }
            composable<CalendarRoute> { EmptyScreen(stringResource(R.string.nav_calendar)) }
            composable<SettingsRoute> { EmptyScreen(stringResource(R.string.nav_settings)) }
        }
    }

    if (showNewGoal) {
        ModalBottomSheet(
            onDismissRequest = { showNewGoal = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = GoalTheme.colors.card,
        ) {
            // Empty on purpose: step 9 builds the New goal form here.
            Spacer(Modifier.height(360.dp))
        }
    }
}

private fun NavHostController.navigateToTab(tab: NavTab) {
    val route: Any = when (tab) {
        NavTab.Goals -> GoalsRoute
        NavTab.Insights -> InsightsRoute
        NavTab.Calendar -> CalendarRoute
        NavTab.Settings -> SettingsRoute
    }
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Placeholder for a tab that a later step fills in. */
@Composable
private fun EmptyScreen(title: String) {
    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        )
    }
}
