package com.studylock.app.util

/**
 * Formats a duration in milliseconds as a clock string: "MM:SS" under an
 * hour, "H:MM:SS" at or beyond an hour. Used for the live Timer display,
 * which needs second-level precision (the Dashboard's
 * `formatMinutesAsHoursMinutes` is coarser and used for daily totals).
 */
fun formatMillisAsClock(totalMillis: Long): String {
    val totalSeconds = (totalMillis / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
