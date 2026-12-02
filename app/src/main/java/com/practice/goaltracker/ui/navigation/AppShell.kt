package com.practice.goaltracker.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.practice.goaltracker.GoalTrackerApp
import com.practice.goaltracker.R
import com.practice.goaltracker.ui.components.GoalBottomBar
import com.practice.goaltracker.ui.components.NavTab
import com.practice.goaltracker.ui.home.HomeScreen
import com.practice.goaltracker.ui.newgoal.NewGoalSheetContent
import com.practice.goaltracker.ui.newgoal.NewGoalViewModel
import kotlinx.coroutines.launch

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
    val app = LocalContext.current.applicationContext as GoalTrackerApp
    val newGoalViewModel: NewGoalViewModel = viewModel(factory = NewGoalViewModel.factory(app.container))

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            GoalBottomBar(
                selected = selected,
                onTabClick = { navController.navigateToTab(it) },
                onAddClick = {
                    newGoalViewModel.reset()
                    showNewGoal = true
                },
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
            composable<GoalsRoute> { HomeScreen(onGoalClick = { /* step 10: Goal detail */ }) }
            composable<InsightsRoute> { EmptyScreen(stringResource(R.string.nav_insights)) }
            composable<CalendarRoute> { EmptyScreen(stringResource(R.string.nav_calendar)) }
            composable<SettingsRoute> { EmptyScreen(stringResource(R.string.nav_settings)) }
        }
    }

    if (showNewGoal) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scope = rememberCoroutineScope()
        val newGoalState by newGoalViewModel.uiState.collectAsStateWithLifecycle()
        ModalBottomSheet(
            onDismissRequest = { showNewGoal = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            NewGoalSheetContent(
                state = newGoalState,
                onNameChange = newGoalViewModel::setName,
                onTargetChange = newGoalViewModel::setTarget,
                onStartChange = newGoalViewModel::setStart,
                onModeChange = newGoalViewModel::setMode,
                onEndDateChange = newGoalViewModel::setByDateEnd,
                onDaysChange = newGoalViewModel::setDays,
                onTintChange = newGoalViewModel::setTint,
                onCreate = {
                    newGoalViewModel.save {
                        scope.launch { sheetState.hide() }.invokeOnCompletion { showNewGoal = false }
                    }
                },
            )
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
