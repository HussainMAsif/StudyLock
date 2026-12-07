package com.studylock.app.ui.dashboard

/**
 * Everything the Dashboard screen needs to render. Plain, framework-free state
 * produced from the Room-backed debt engine.
 *
 * All duration fields are in whole minutes to avoid floating-point drift
 * when summing many short study sessions.
 */
data class DashboardUiState(
    val cycleLabel: String,
    val cycleStart: String,
    val cycleEnd: String,
    val cycleElapsedFraction: Float,
    val goalMinutesToday: Int,
    val completedMinutesToday: Int,
    val outstandingDebtMinutes: Int,
    val debtDays: List<DebtDayEntry>,
    val isStudySessionActive: Boolean,
    val isRestricted: Boolean = false,
    val isEmergencyAccessActive: Boolean = false,
    val emergencyAccessRemainingMillis: Long = 0L,
    val emergencyExitAvailable: Boolean = false
) {
    val remainingMinutesToday: Int
        get() = (goalMinutesToday - completedMinutesToday).coerceAtLeast(0)

    val todayProgressFraction: Float
        get() = if (goalMinutesToday <= 0) 0f
        else (completedMinutesToday.toFloat() / goalMinutesToday).coerceIn(0f, 1f)

    val isTodayGoalMet: Boolean
        get() = completedMinutesToday >= goalMinutesToday

    val isCaughtUpOnDebt: Boolean
        get() = outstandingDebtMinutes <= 0
}

/** One unpaid day in the debt ledger (oldest-first is enforced by the debt engine, not here). */
data class DebtDayEntry(
    val dateLabel: String,
    val owedMinutes: Int
)

/**
 * Formats a minute count as "Xh Ym" (or "Ym" under an hour), used everywhere
 * the dashboard shows a duration so the format stays consistent.
 */
fun formatMinutesAsHoursMinutes(totalMinutes: Int): String {
    val minutes = totalMinutes.coerceAtLeast(0)
    val hours = minutes / 60
    val mins = minutes % 60
    return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
}
