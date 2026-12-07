package com.studylock.app.ui.history

import com.studylock.app.data.EmergencyExitEntity
import com.studylock.app.data.EmergencyExitState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class HistoryDayStatus { GOAL_MET, IN_PROGRESS, DEBT }

data class HistoryDay(
    val dateLabel: String,
    val goalMinutes: Int,
    val completedMinutes: Int,
    val owedMinutes: Int,
    val status: HistoryDayStatus
)

data class HistoryEmergencyExit(val whenLabel: String, val penaltyMinutes: Int, val penaltyOwedMinutes: Int)

data class HistoryUiState(
    val days: List<HistoryDay> = emptyList(),
    val emergencyExits: List<HistoryEmergencyExit> = emptyList(),
    val totalDebtMinutes: Int = 0
)

/** Builds the History list (newest first) from the debt engine's per-day balances. Pure and unit-testable. */
object HistoryStateBuilder {
    private const val MINUTE = 60_000L

    fun build(
        state: EmergencyExitState,
        events: List<EmergencyExitEntity>,
        nowMillis: Long,
        zone: ZoneId,
        locale: Locale = Locale.getDefault()
    ): HistoryUiState {
        val dayFormat = DateTimeFormatter.ofPattern("EEE, MMM d", locale)
        val timeFormat = DateTimeFormatter.ofPattern("MMM d, h:mm a", locale)
        val days = state.debt.balances.sortedByDescending { it.goal.cycleStartMillis }.map { balance ->
            val ended = balance.goal.cycleEndMillis <= nowMillis
            HistoryDay(
                dateLabel = Instant.ofEpochMilli(balance.goal.cycleStartMillis).atZone(ZoneId.of(balance.goal.zoneId)).format(dayFormat),
                goalMinutes = (balance.goal.goalMillis / MINUTE).toInt(),
                completedMinutes = (balance.completedMillis / MINUTE).toInt(),
                owedMinutes = ceilMinutes(balance.owedMillis),
                status = when {
                    balance.owedMillis == 0L -> HistoryDayStatus.GOAL_MET
                    ended -> HistoryDayStatus.DEBT
                    else -> HistoryDayStatus.IN_PROGRESS
                }
            )
        }
        val owedByEvent = state.debt.penaltyBalances.associate { it.eventId to it.owedMillis }
        val exits = events.sortedByDescending { it.activatedAtMillis }.map {
            HistoryEmergencyExit(
                whenLabel = Instant.ofEpochMilli(it.activatedAtMillis).atZone(zone).format(timeFormat),
                penaltyMinutes = (it.penaltyMillis / MINUTE).toInt(),
                penaltyOwedMinutes = ceilMinutes(owedByEvent[it.id] ?: 0L)
            )
        }
        return HistoryUiState(days, exits, ceilMinutes(state.debt.outstandingDebtMillis))
    }

    private fun ceilMinutes(millis: Long): Int = ((millis.coerceAtLeast(0L) + MINUTE - 1) / MINUTE).toInt()
}
