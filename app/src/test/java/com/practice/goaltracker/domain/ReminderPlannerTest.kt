package com.practice.goaltracker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReminderPlannerTest {

    private val today = LocalDate.of(2026, 12, 10)

    private fun goal(
        id: String = "g",
        saved: Long = 0,
        start: LocalDate = today.minusDays(10),
        end: LocalDate = today.plusDays(10),
        completedAt: Long? = null,
    ) = Goal(id, "Goal $id", 100_00, saved, start, end, "Sage", completedAt, 0L, 0L)

    @Test
    fun deadlineRemindersAreDayBeforeAndDayOf() {
        val plan = ReminderPlanner.plan(listOf(goal(saved = 50_00, end = today.plusDays(1))), emptySet(), today, true)
        val deadlines = plan.filter { it.kind == ReminderKind.Deadline }
        assertEquals(listOf(today, today.plusDays(1)), deadlines.map { it.date })
    }

    @Test
    fun behindGoalGetsDepositReminderOnlyWithoutDepositToday() {
        val behind = goal(saved = 0)
        assertTrue(ReminderPlanner.plan(listOf(behind), emptySet(), today, true).any { it.kind == ReminderKind.Deposit })
        assertTrue(ReminderPlanner.plan(listOf(behind), setOf("g"), today, true).none { it.kind == ReminderKind.Deposit })
    }

    @Test
    fun todayIsSkippedAfterReminderTime() {
        val plan = ReminderPlanner.plan(listOf(goal(end = today)), emptySet(), today, false)
        assertTrue(plan.none { it.date == today })
    }

    @Test
    fun completedGoalsHaveNoReminders() {
        val plan = ReminderPlanner.plan(listOf(goal(end = today, completedAt = 1L)), emptySet(), today, true)
        assertTrue(plan.isEmpty())
    }
}
