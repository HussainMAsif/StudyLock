package com.studylock.app.data

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class DailyCycleWindowTest {
    private val dhaka = ZoneId.of("Asia/Dhaka")
    private val tenPm = LocalTime.of(22, 0)

    @Test fun beforeDeadlineBelongsToPreviousLocalCycle() {
        val now = Instant.parse("2026-12-07T15:59:00Z") // 9:59 PM Dhaka
        assertEquals(Instant.parse("2026-12-06T16:00:00Z"), DailyCycleWindow.containingStart(now, dhaka, tenPm).toInstant())
    }

    @Test fun exactDeadlineStartsTheNewCycle() {
        val now = Instant.parse("2026-12-07T16:00:00Z") // 10 PM Dhaka
        assertEquals(now, DailyCycleWindow.containingStart(now, dhaka, tenPm).toInstant())
    }

    @Test fun springDstCycleKeepsLocalTenPmDeadline() {
        val newYork = ZoneId.of("America/New_York")
        val before = DailyCycleWindow.containingStart(Instant.parse("2026-03-08T03:00:00Z"), newYork, tenPm)
        val next = DailyCycleWindow.nextStart(before)
        assertEquals(LocalTime.of(22, 0), next.toLocalTime())
        assertEquals(before.toLocalTime(), next.toLocalTime())
        assertEquals(23L * 60 * 60 * 1000, next.toInstant().toEpochMilli() - before.toInstant().toEpochMilli())
    }

    @Test fun nextBoundaryIsStrictlyAfterTheInstant() {
        val atBoundary = Instant.parse("2026-12-07T16:00:00Z")
        assertEquals(Instant.parse("2026-12-08T16:00:00Z"), DailyCycleWindow.nextBoundaryAfter(atBoundary, dhaka, tenPm).toInstant())
        val before = Instant.parse("2026-12-07T15:59:59Z")
        assertEquals(atBoundary, DailyCycleWindow.nextBoundaryAfter(before, dhaka, tenPm).toInstant())
    }

    @Test fun boundaryRealignsToLocalTenPmAfterATimezoneChange() {
        val newYork = ZoneId.of("America/New_York")
        // Last Dhaka cycle ended 2026-12-07 22:00 Dhaka = 11:00 AM New York.
        val dhakaEnd = Instant.parse("2026-12-07T16:00:00Z")
        val next = DailyCycleWindow.nextBoundaryAfter(dhakaEnd, newYork, tenPm)
        assertEquals(LocalTime.of(22, 0), next.toLocalTime())
        assertEquals(Instant.parse("2026-12-08T03:00:00Z"), next.toInstant())
    }
}
