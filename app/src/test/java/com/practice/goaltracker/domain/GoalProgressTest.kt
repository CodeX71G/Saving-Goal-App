package com.practice.goaltracker.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalProgressTest {

    // A 100-day goal with a 1000.00 target (100_000 cents): expected line = 1000 cents per day.
    private val start = LocalDate.of(2026, 1, 1)
    private val end = start.plusDays(100)
    private val target = 100_000L

    private fun at(day: Long, saved: Long) =
        GoalProgress.of(saved, target, start, end, start.plusDays(day))

    @Test
    fun percentAndFraction() {
        val p = at(10, 35_000)
        assertEquals(35, p.percent)
        assertEquals(0.35f, p.fraction, 0.0001f)
    }

    @Test
    fun percentRoundsDownAndCapsAtFull() {
        assertEquals(99, at(10, 99_999).percent)
        val over = at(10, 150_000)
        assertEquals(100, over.percent)
        assertEquals(1f, over.fraction, 0f)
    }

    @Test
    fun expectedByToday() {
        assertEquals(0L, at(0, 0).expectedMinor)
        assertEquals(50_000L, at(50, 0).expectedMinor)
        assertEquals(100_000L, at(100, 0).expectedMinor)
        assertEquals(0.5f, at(50, 0).todayFraction, 0.0001f)
    }

    @Test
    fun expectedIsClampedBeforeStartAndAfterEnd() {
        assertEquals(0L, at(-5, 0).expectedMinor)
        assertEquals(0f, at(-5, 0).todayFraction, 0f)
        assertEquals(100_000L, at(150, 0).expectedMinor)
        assertEquals(1f, at(150, 0).todayFraction, 0f)
    }

    @Test
    fun onTrackInsideOnePercentBand() {
        // Expected on day 50 is 50_000; the band is +/- 1_000.
        assertEquals(GoalStatus.OnTrack, at(50, 50_000).status)
        assertEquals(GoalStatus.OnTrack, at(50, 49_000).status)
        assertEquals(GoalStatus.OnTrack, at(50, 51_000).status)
    }

    @Test
    fun aheadJustOutsideTheBand() {
        assertEquals(GoalStatus.Ahead, at(50, 51_001).status)
    }

    @Test
    fun behindJustOutsideTheBand() {
        assertEquals(GoalStatus.Behind, at(50, 48_999).status)
    }

    @Test
    fun nothingSavedIsBehindAfterStartButOnTrackOnDayZero() {
        assertEquals(GoalStatus.Behind, at(30, 0).status)
        assertEquals(GoalStatus.OnTrack, at(0, 0).status)
    }

    @Test
    fun depositBeforeStartIsAheadOnceAboveBand() {
        assertEquals(GoalStatus.Ahead, at(-3, 5_000).status)
    }

    @Test
    fun daysLeft() {
        assertEquals(100, at(0, 0).daysLeft)
        assertEquals(1, at(99, 0).daysLeft)
        assertEquals(0, at(100, 0).daysLeft)
        assertEquals(0, at(120, 0).daysLeft)
    }

    @Test
    fun overdueOnlyWhenPastEndAndNotReached() {
        assertFalse(at(100, 0).isOverdue)
        assertTrue(at(101, 99_999).isOverdue)
        assertFalse(at(101, 100_000).isOverdue)
    }

    @Test
    fun reachedWhenSavedMeetsTarget() {
        assertTrue(at(10, 100_000).isReached)
        assertFalse(at(10, 99_999).isReached)
    }

    @Test
    fun sameDayStartAndEndDoesNotDivideByZero() {
        val day = LocalDate.of(2026, 5, 5)
        val p = GoalProgress.of(0, 10_000, day, day, day)
        assertEquals(0, p.daysLeft)
        assertEquals(0L, p.expectedMinor)
    }

    @Test
    fun zeroTargetGivesZeroFraction() {
        val p = GoalProgress.of(0, 0, start, end, start)
        assertEquals(0, p.percent)
        assertFalse(p.isReached)
    }

    @Test
    fun negativeSavedIsTreatedAsZero() {
        assertEquals(0, at(10, -500).percent)
    }
}
