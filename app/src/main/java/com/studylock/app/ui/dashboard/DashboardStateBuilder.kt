package com.studylock.app.ui.dashboard

import com.studylock.app.data.EmergencyExitState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Turns the debt engine's result into the Dashboard's display state. Pure, so it is unit-testable. */
object DashboardStateBuilder {
    private const val MINUTE = 60_000L

    fun build(
        exit: EmergencyExitState,
        isStudySessionActive: Boolean,
        goalHours: Int,
        nowMillis: Long,
        zone: ZoneId,
        locale: Locale = Locale.getDefault()
    ): DashboardUiState {
        val balances = exit.debt.balances
        val current = balances.lastOrNull { it.goal.cycleStartMillis <= nowMillis && it.goal.cycleEndMillis > nowMillis }
            ?: balances.lastOrNull()
        val cycle = current?.goal
        val timeFormat = DateTimeFormatter.ofPattern("h:mm a", locale)
        val dayFormat = DateTimeFormatter.ofPattern("MMM d", locale)
        val debtDays = balances.filter { it.owedMillis > 0L && it.goal.cycleEndMillis <= nowMillis }.map {
            DebtDayEntry(
                Instant.ofEpochMilli(it.goal.cycleStartMillis).atZone(ZoneId.of(it.goal.zoneId)).format(dayFormat),
                ceilMinutes(it.owedMillis)
            )
        }
        val fraction = if (cycle == null || cycle.cycleEndMillis <= cycle.cycleStartMillis) 0f
        else ((nowMillis - cycle.cycleStartMillis).toFloat() / (cycle.cycleEndMillis - cycle.cycleStartMillis)).coerceIn(0f, 1f)
        val grant = exit.event?.takeIf { exit.isTemporaryAccessActive }
        return DashboardUiState(
            cycleLabel = "Today's Cycle",
            cycleStart = cycle?.let { Instant.ofEpochMilli(it.cycleStartMillis).atZone(zone).format(timeFormat) } ?: "10:00 PM",
            cycleEnd = cycle?.let { Instant.ofEpochMilli(it.cycleEndMillis).atZone(zone).format(timeFormat) } ?: "10:00 PM",
            cycleElapsedFraction = fraction,
            goalMinutesToday = ((cycle?.goalMillis ?: goalHours * 3_600_000L) / MINUTE).toInt(),
            completedMinutesToday = ((current?.completedMillis ?: 0L) / MINUTE).toInt(),
            outstandingDebtMinutes = ceilMinutes(exit.debt.outstandingDebtMillis),
            debtDays = debtDays,
            isStudySessionActive = isStudySessionActive,
            isRestricted = exit.isRestricted,
            isEmergencyAccessActive = exit.isTemporaryAccessActive,
            emergencyAccessRemainingMillis = grant?.let { (it.expiresAtMillis - nowMillis).coerceAtLeast(0L) } ?: 0L,
            emergencyExitAvailable = exit.isExitAvailable
        )
    }

    private fun ceilMinutes(millis: Long): Int = ((millis.coerceAtLeast(0L) + MINUTE - 1) / MINUTE).toInt()
}
