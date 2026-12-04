package com.practice.goaltracker.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.rememberModalBottomSheetState
import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import androidx.navigation.toRoute
import com.practice.goaltracker.GoalTrackerApp
import com.practice.goaltracker.R
import com.practice.goaltracker.ui.addmoney.AddMoneySheetContent
import com.practice.goaltracker.ui.addmoney.AddMoneyViewModel
import com.practice.goaltracker.ui.addmoney.MoneyMode
import com.practice.goaltracker.ui.calendar.CalendarScreen
import com.practice.goaltracker.ui.components.GoalBottomBar
import com.practice.goaltracker.ui.components.LocalBarPadding
import com.practice.goaltracker.ui.components.NavTab
import com.practice.goaltracker.ui.components.UndoSnackbarHost
import com.practice.goaltracker.ui.detail.DetailScreen
import com.practice.goaltracker.ui.home.HomeScreen
import com.practice.goaltracker.ui.insights.InsightsScreen
import com.practice.goaltracker.ui.newgoal.NewGoalSheetContent
import com.practice.goaltracker.ui.newgoal.NewGoalViewModel
import com.practice.goaltracker.ui.reminders.RemindersScreen
import com.practice.goaltracker.ui.settings.SettingsScreen
import kotlinx.coroutines.flow.first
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
    val onDetail = destination?.hasRoute(GoalDetailRoute::class) == true ||
        destination?.hasRoute(RemindersRoute::class) == true
    var showNewGoal by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val app = LocalContext.current.applicationContext as GoalTrackerApp
    fun checkMilestones(force: Set<String> = emptySet()) {
        app.container.applicationScope.launch {
            runCatching { app.container.milestones.check(force) }
                .onFailure { android.util.Log.e("Milestones", "check failed", it) }
        }
    }
    val newGoalViewModel: NewGoalViewModel = viewModel(factory = NewGoalViewModel.factory(app.container))
    // Tab screens' view models live as long as the activity and start at once, so a tab
    // opens already filled instead of loading in front of the user.
    val activity = androidx.activity.compose.LocalActivity.current as androidx.activity.ComponentActivity
    viewModel<com.practice.goaltracker.ui.home.HomeViewModel>(activity, factory = com.practice.goaltracker.ui.home.HomeViewModel.factory(app.container))
    viewModel<com.practice.goaltracker.ui.insights.InsightsViewModel>(activity, factory = com.practice.goaltracker.ui.insights.InsightsViewModel.factory(app.container))
    viewModel<com.practice.goaltracker.ui.calendar.CalendarViewModel>(activity, factory = com.practice.goaltracker.ui.calendar.CalendarViewModel.factory(app.container))
    viewModel<com.practice.goaltracker.ui.settings.SettingsViewModel>(activity, factory = com.practice.goaltracker.ui.settings.SettingsViewModel.factory(app.container))
    var showAddMoney by rememberSaveable { mutableStateOf(false) }
    val addMoneyViewModel: AddMoneyViewModel = viewModel(factory = AddMoneyViewModel.factory(app.container))

    // Each screen handles the status bar itself and the bar handles the nav bar,
    // so the Scaffold must not add system insets a second time.
    val view = LocalView.current
    val lightBackground = MaterialTheme.colorScheme.background.luminance() > 0.5f
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        // Green bar on tab screens needs light icons; plain screens follow the theme.
        controller.isAppearanceLightNavigationBars = onDetail && lightBackground
        controller.isAppearanceLightStatusBars = lightBackground
    }

    // A short Undo message at the bottom; it goes away by itself after 2.5 seconds.
    val undoBar: (String, suspend () -> Unit) -> Unit = { message, undo ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val timer = launch {
                kotlinx.coroutines.delay(2_500)
                snackbarHostState.currentSnackbarData?.dismiss()
            }
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = app.getString(R.string.detail_undo),
                duration = SnackbarDuration.Indefinite,
            )
            timer.cancel()
            if (result == SnackbarResult.ActionPerformed) undo()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { UndoSnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!onDetail) {
                GoalBottomBar(
                    selected = selected,
                    onTabClick = { navController.navigateToTab(it) },
                    onAddClick = {
                        newGoalViewModel.reset()
                        showNewGoal = true
                    },
                )
            }
        },
    ) { padding ->
        // Screens scroll underneath the bar; they keep this much clear at the bottom.
        CompositionLocalProvider(LocalBarPadding provides padding.calculateBottomPadding()) {
        NavHost(
            navController = navController,
            startDestination = GoalsRoute,
            modifier = Modifier,
            enterTransition = { androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220, delayMillis = 40)) },
            exitTransition = { androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(100)) },
        ) {
            composable<GoalsRoute> {
                HomeScreen(
                    onGoalClick = { id -> navController.navigate(GoalDetailRoute(id)) },
                    onRemindersClick = { navController.navigate(RemindersRoute) },
                    onGoalDeleted = { id, name ->
                        undoBar(app.getString(R.string.detail_deleted, name)) {
                            app.container.goalRepository.restoreGoal(id)
                        }
                    },
                    onGoalArchived = { id, name, archived ->
                        undoBar(app.getString(if (archived) R.string.detail_archived else R.string.home_unarchived, name)) {
                            app.container.goalRepository.setArchived(id, !archived)
                        }
                    },
                    onQuickAdd = { id ->
                        scope.launch {
                            app.container.goalRepository.observeGoal(id).first()?.let { goal ->
                                addMoneyViewModel.open(goal, MoneyMode.Add)
                                showAddMoney = true
                            }
                        }
                    },
                )
            }
            composable<GoalDetailRoute> { entry ->
                val route = entry.toRoute<GoalDetailRoute>()
                DetailScreen(
                    goalId = route.goalId,
                    // The coin waits until the Add money sheet has slid away
                    animationsPaused = showAddMoney,
                    onBack = { navController.popBackStack() },
                    onEdit = { goal ->
                        newGoalViewModel.startEdit(goal)
                        showNewGoal = true
                    },
                    onDeleted = { id, name, archived ->
                        navController.popBackStack()
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            // Gone after 2.5 seconds, the usual time for an Undo.
                            val timer = launch {
                                kotlinx.coroutines.delay(2_500)
                                snackbarHostState.currentSnackbarData?.dismiss()
                            }
                            val result = snackbarHostState.showSnackbar(
                                message = app.getString(
                                    if (archived) R.string.detail_archived else R.string.detail_deleted,
                                    name,
                                ),
                                actionLabel = app.getString(R.string.detail_undo),
                                duration = SnackbarDuration.Indefinite,
                            )
                            timer.cancel()
                            if (result == SnackbarResult.ActionPerformed) {
                                app.container.goalRepository.restoreGoal(id)
                            }
                        }
                    },
                    onEntryDeleted = { entryId ->
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            val timer = launch {
                                kotlinx.coroutines.delay(2_500)
                                snackbarHostState.currentSnackbarData?.dismiss()
                            }
                            val result = snackbarHostState.showSnackbar(
                                message = app.getString(R.string.detail_entry_deleted),
                                actionLabel = app.getString(R.string.detail_undo),
                                duration = SnackbarDuration.Indefinite,
                            )
                            timer.cancel()
                            if (result == SnackbarResult.ActionPerformed) {
                                app.container.goalRepository.restoreEntry(entryId)
                            }
                        }
                    },
                    onAddMoney = { goal ->
                        addMoneyViewModel.open(goal, MoneyMode.Add)
                        showAddMoney = true
                    },
                    onWithdraw = { goal ->
                        addMoneyViewModel.open(goal, MoneyMode.Withdraw)
                        showAddMoney = true
                    },
                    onSaveAgain = { goal ->
                        newGoalViewModel.startCopy(goal)
                        showNewGoal = true
                    },
                )
            }
            composable<InsightsRoute> { InsightsScreen() }
            composable<CalendarRoute> {
                CalendarScreen(onGoalClick = { id -> navController.navigate(GoalDetailRoute(id)) })
            }
            composable<SettingsRoute> { SettingsScreen() }
            composable<RemindersRoute> {
                RemindersScreen(
                    onBack = { navController.popBackStack() },
                    onGoalClick = { id -> navController.navigate(GoalDetailRoute(id)) },
                )
            }
        }
        }
    }

    val addMoneyState by addMoneyViewModel.uiState.collectAsStateWithLifecycle()
    if (showAddMoney && addMoneyState.hasGoal) {
        val addMoneySheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAddMoney = false },
            sheetState = addMoneySheetState,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            AddMoneySheetContent(
                state = addMoneyState,
                onModeChange = addMoneyViewModel::setMode,
                onDigit = addMoneyViewModel::onDigit,
                onDecimal = addMoneyViewModel::onDecimal,
                onBackspace = addMoneyViewModel::onBackspace,
                onDateChange = addMoneyViewModel::setDate,
                onDailyShare = addMoneyViewModel::useDailyShare,
                onNoteChange = addMoneyViewModel::setNote,
                onNoteOpenChange = addMoneyViewModel::setNoteOpen,
                onSave = {
                    // The goal flips to its Done view by itself when this entry reaches the target.
                    val adding = addMoneyState.mode == MoneyMode.Add
                    // When this deposit fills the goal (or passes 25/50/75/90 %), the coin sounds go
                    // quiet before the entry is even saved, so only the milestone sound plays.
                    if (adding && (
                            addMoneyState.reachesTarget ||
                                crossesStep(addMoneyState.savedFraction, addMoneyState.addedFraction) ||
                                app.container.milestones.nextDepositIsMilestone()
                            )
                    ) {
                        com.practice.goaltracker.ui.components.CelebrationGate.active = true
                    }
                    addMoneyViewModel.save { goalId, justCompleted ->
                        // Checked at once, so the jar's coin sounds already know a celebration is coming.
                        // A goal that reached its target right now always gets its popup.
                        if (adding) {
                            checkMilestones(
                                if (justCompleted) setOf(com.practice.goaltracker.milestones.Milestones.reachedKey(goalId)) else emptySet(),
                            )
                        }
                        scope.launch { addMoneySheetState.hide() }.invokeOnCompletion { showAddMoney = false }
                    }
                },
            )
        }
    }

    if (showNewGoal) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val newGoalState by newGoalViewModel.uiState.collectAsStateWithLifecycle()
        ModalBottomSheet(
            onDismissRequest = { showNewGoal = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = MaterialTheme.colorScheme.background,
            dragHandle = { com.practice.goaltracker.ui.newgoal.NewGoalSheetHandle() },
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
                onNoteChange = newGoalViewModel::setNote,
                onBack = { scope.launch { sheetState.hide() }.invokeOnCompletion { showNewGoal = false } },
                onCreate = {
                    val creating = !newGoalState.isEditing
                    newGoalViewModel.save { createdId ->
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            showNewGoal = false
                            // Every new goal gets its popup.
                            if (creating && createdId != null) {
                                checkMilestones(setOf(com.practice.goaltracker.milestones.Milestones.newGoalKey(createdId)))
                            }
                        }
                    }
                },
            )
        }
    }

    // Milestone celebration: confetti, the small card and a short marimba sound.
    val celebration by app.container.milestones.pending.collectAsStateWithLifecycle()
    val celebrationSounds = com.practice.goaltracker.ui.components.rememberCelebrationSounds()
    celebration?.let { c ->
        androidx.compose.runtime.LaunchedEffect(c.key) {
            kotlinx.coroutines.delay(220)
            celebrationSounds.play(c.sound)
        }
        com.practice.goaltracker.ui.components.CelebrationDialog(
            celebration = c,
            onDismiss = app.container.milestones::dismiss,
        )
    }
}

/** True when adding [added] to [saved] (both parts of the target) passes a progress milestone. */
private fun crossesStep(saved: Float, added: Float): Boolean =
    com.practice.goaltracker.milestones.Milestones.PROGRESS_STEPS.any { step ->
        val at = step / 100f
        saved < at && saved + added >= at - 0.0001f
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
