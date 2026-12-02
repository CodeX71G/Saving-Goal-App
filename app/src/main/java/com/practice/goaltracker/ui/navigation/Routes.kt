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
