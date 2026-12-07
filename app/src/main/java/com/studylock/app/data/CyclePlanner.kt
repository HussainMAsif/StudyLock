package com.studylock.app.data

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/**
 * Pure planning of the daily-cycle snapshots that must exist at a given moment.
 *
 * - Cycles are contiguous: each one starts exactly where the previous one ended.
 * - The very first cycle starts at install/first-run time (not at the previous 10 PM), so a new user
 *   is never charged for hours that passed before StudyLock existed.
 * - A cycle that does not start on the configured local boundary (first cycle, or the cycle right after
 *   a timezone change) is shorter than a day, so its goal is prorated. Normal cycles, including
 *   23/25-hour daylight-saving days, always carry the full goal.
 */
object CyclePlanner {
    private const val DAY_MILLIS = 24L * 60 * 60 * 1000
    private const val MINUTE_MILLIS = 60_000L

    fun plan(
        lastExisting: DailyGoalEntity?,
        nowMillis: Long,
        zone: ZoneId,
        goalMillis: Long,
        cycleStart: LocalTime
    ): List<DailyGoalEntity> {
        require(goalMillis > 0) { "Daily goal must be positive." }
        if (lastExisting != null && lastExisting.cycleEndMillis > nowMillis) return emptyList()
        var cursor = lastExisting?.cycleEndMillis ?: nowMillis
        val planned = mutableListOf<DailyGoalEntity>()
        while (cursor <= nowMillis) {
            val cursorInstant = Instant.ofEpochMilli(cursor)
            val end = DailyCycleWindow.nextBoundaryAfter(cursorInstant, zone, cycleStart).toInstant().toEpochMilli()
            val aligned = cursorInstant.atZone(zone).toLocalTime() == cycleStart
            val goal = if (aligned) goalMillis else prorate(goalMillis, end - cursor)
            planned += DailyGoalEntity(cursor, end, goal, zone.id)
            cursor = end
        }
        return planned
    }

    internal fun prorate(goalMillis: Long, durationMillis: Long): Long {
        val scaled = goalMillis * durationMillis.coerceIn(0L, DAY_MILLIS) / DAY_MILLIS
        val wholeMinutes = scaled / MINUTE_MILLIS * MINUTE_MILLIS
        return wholeMinutes.coerceIn(MINUTE_MILLIS, goalMillis)
    }
}
