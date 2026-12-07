package com.studylock.app.data

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class CyclePlannerTest {
    private val dhaka = ZoneId.of("Asia/Dhaka")
    private val tenPm = LocalTime.of(22, 0)
    private val eightHours = 8L * 3_600_000L
    private fun ms(iso: String) = Instant.parse(iso).toEpochMilli()

    @Test fun firstCycleStartsAtInstallTimeAndIsProrated() {
        // 4 PM Dhaka -> 6 hours until the 10 PM deadline = a quarter of the day.
        val now = ms("2026-12-07T10:00:00Z")
        val planned = CyclePlanner.plan(null, now, dhaka, eightHours, tenPm)
        assertEquals(1, planned.size)
        assertEquals(now, planned[0].cycleStartMillis)
        assertEquals(ms("2026-12-07T16:00:00Z"), planned[0].cycleEndMillis)
        assertEquals(2L * 3_600_000L, planned[0].goalMillis)
    }

    @Test fun nothingIsPlannedWhileTheLastCycleIsStillRunning() {
        val last = DailyGoalEntity(ms("2026-12-06T16:00:00Z"), ms("2026-12-07T16:00:00Z"), eightHours, dhaka.id)
        assertTrue(CyclePlanner.plan(last, ms("2026-12-07T10:00:00Z"), dhaka, eightHours, tenPm).isEmpty())
    }

    @Test fun missedDaysAreAllCreatedWithFullGoals() {
        val last = DailyGoalEntity(ms("2026-12-01T16:00:00Z"), ms("2026-12-02T16:00:00Z"), eightHours, dhaka.id)
        val planned = CyclePlanner.plan(last, ms("2026-12-05T10:00:00Z"), dhaka, eightHours, tenPm)
        assertEquals(3, planned.size) // Dec 2-3, 3-4 and the in-progress Dec 4-5 cycle (ends 22:00 Dhaka on the 5th)
        assertTrue(planned.all { it.goalMillis == eightHours })
        assertEquals(last.cycleEndMillis, planned.first().cycleStartMillis)
        planned.zipWithNext().forEach { (a, b) -> assertEquals(a.cycleEndMillis, b.cycleStartMillis) }
        assertTrue(planned.last().cycleEndMillis > ms("2026-12-05T10:00:00Z"))
    }

    @Test fun planningIsIdempotentAcrossRepeatedCalls() {
        val now = ms("2026-12-07T10:00:00Z")
        val first = CyclePlanner.plan(null, now, dhaka, eightHours, tenPm)
        assertTrue(CyclePlanner.plan(first.last(), now + 1000, dhaka, eightHours, tenPm).isEmpty())
    }

    @Test fun dstShortDayStillCarriesTheFullGoal() {
        val ny = ZoneId.of("America/New_York")
        // Cycle starting 10 PM on 2026-03-07 NY time spans the 23-hour DST day.
        val start = ms("2026-03-08T03:00:00Z")
        val last = DailyGoalEntity(start - 86_400_000L, start, eightHours, ny.id)
        val planned = CyclePlanner.plan(last, start + 1000, ny, eightHours, tenPm)
        assertEquals(1, planned.size)
        assertEquals(23L * 3_600_000L, planned[0].cycleEndMillis - planned[0].cycleStartMillis)
        assertEquals(eightHours, planned[0].goalMillis)
    }

    @Test fun timezoneChangeCreatesAShortProratedTransitionCycle() {
        val ny = ZoneId.of("America/New_York")
        val last = DailyGoalEntity(ms("2026-12-06T16:00:00Z"), ms("2026-12-07T16:00:00Z"), eightHours, dhaka.id) // ended 11 AM NY
        val planned = CyclePlanner.plan(last, ms("2026-12-07T17:00:00Z"), ny, eightHours, tenPm)
        assertEquals(1, planned.size)
        assertEquals(ms("2026-12-08T03:00:00Z"), planned[0].cycleEndMillis) // next 10 PM New York
        assertTrue(planned[0].goalMillis < eightHours)
        assertTrue(planned[0].goalMillis > 0L)
    }

    @Test fun prorationNeverDropsBelowOneMinuteOrAboveTheFullGoal() {
        assertEquals(60_000L, CyclePlanner.prorate(eightHours, 1L))
        assertEquals(eightHours, CyclePlanner.prorate(eightHours, 48L * 3_600_000L))
    }
}
