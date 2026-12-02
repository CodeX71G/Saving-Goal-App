package com.practice.goaltracker.ui.navigation

import kotlinx.serialization.Serializable

/** The four tab destinations. Typed routes: no strings, no typos. */
@Serializable
data object GoalsRoute

@Serializable
data object InsightsRoute

@Serializable
data object CalendarRoute

@Serializable
data object SettingsRoute

/** The page the Home bell opens. Not a tab, so the bottom bar is hidden there. */
@Serializable
data object RemindersRoute

/** The Goal detail screen of one goal. Not a tab, so the bottom bar is hidden there. */
@Serializable
data class GoalDetailRoute(val goalId: String)
