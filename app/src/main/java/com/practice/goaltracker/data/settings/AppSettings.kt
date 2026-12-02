package com.practice.goaltracker.data.settings

/** Light or dark look. [System] follows the phone. */
enum class ThemeMode { System, Light, Dark }

/** Small app-wide choices, saved in DataStore. */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    /** ISO 4217 code, one currency for the whole app, for example "USD". */
    val currencyCode: String,
    val remindersEnabled: Boolean = false,
)
