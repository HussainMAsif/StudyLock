package com.studylock.app.data

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** Local-wall-time cycle boundaries; DST changes affect elapsed milliseconds but never the 10 PM deadline. */
object DailyCycleWindow {
    fun containingStart(now: Instant, zone: ZoneId, cycleStart: LocalTime): ZonedDateTime {
        val localNow = now.atZone(zone)
        var start = localNow.toLocalDate().atTime(cycleStart).atZone(zone)
        if (start.toInstant().isAfter(now)) start = start.minusDays(1)
        return start
    }

    fun nextStart(start: ZonedDateTime): ZonedDateTime = start.plusDays(1)

    /**
     * The first cycle boundary strictly after [instant] in [zone]. Unlike adding 24 hours to the
     * previous boundary, this re-aligns to the local [cycleStart] time after a timezone change.
     */
    fun nextBoundaryAfter(instant: Instant, zone: ZoneId, cycleStart: LocalTime): ZonedDateTime {
        val localDate = instant.atZone(zone).toLocalDate()
        val candidate = localDate.atTime(cycleStart).atZone(zone)
        return if (candidate.toInstant().isAfter(instant)) candidate
        else localDate.plusDays(1).atTime(cycleStart).atZone(zone)
    }
}
