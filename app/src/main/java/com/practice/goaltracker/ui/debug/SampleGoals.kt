package com.practice.goaltracker.ui.debug

import com.practice.goaltracker.data.repository.GoalRepository
import com.practice.goaltracker.domain.GoalDraft
import com.practice.goaltracker.ui.theme.JarTintKey
import java.time.LocalDate

/**
 * TEMPORARY (step 8): demo goals so Home is not empty before the New goal sheet exists (step 9).
 * Triggered by a long press on the "My goals" title. Amounts are in cents.
 */
suspend fun addSampleGoals(goals: GoalRepository) {
    val today = LocalDate.now()

    suspend fun goal(name: String, target: Long, daysAgo: Long, daysAhead: Long, tint: JarTintKey, saved: Long) {
        val id = goals.createGoal(
            GoalDraft(
                name = name,
                targetMinor = target,
                startDate = today.minusDays(daysAgo),
                endDate = today.plusDays(daysAhead),
                jarTint = tint.name,
            ),
        )
        if (saved > 0) goals.addEntry(id, saved, today.minusDays(1), null)
    }

    goal("Trip to Bali", 240_000, 47, 45, JarTintKey.Sky, 82_000)
    goal("MacBook Air", 149_900, 91, 89, JarTintKey.Sand, 85_000)
    goal("Wedding fund", 2_000_000, 120, 240, JarTintKey.Sage, 700_000)
    goal("Emergency fund", 500_000, 30, 150, JarTintKey.Blush, 100_000)
    goal("New phone", 90_000, 60, 10, JarTintKey.Sky, 90_000)
}
