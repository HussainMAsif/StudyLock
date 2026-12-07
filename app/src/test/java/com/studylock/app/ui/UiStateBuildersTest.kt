package com.studylock.app.ui

import com.studylock.app.data.DailyGoalEntity
import com.studylock.app.data.DebtEngine
import com.studylock.app.data.EmergencyExitEntity
import com.studylock.app.data.EmergencyExitState
import com.studylock.app.data.PenaltyItem
import com.studylock.app.ui.dashboard.DashboardStateBuilder
import com.studylock.app.ui.history.HistoryDayStatus
import com.studylock.app.ui.history.HistoryStateBuilder
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class UiStateBuildersTest {
    private val zone = ZoneId.of("UTC")
    private val hour = 3_600_000L
    private val day = 24 * hour
    private val g1 = DailyGoalEntity(0L, day, 8 * hour, "UTC")
    private val g2 = DailyGoalEntity(day, 2 * day, 8 * hour, "UTC")

    private fun state(studyByCycle: Map<Long, Long>, now: Long, events: List<EmergencyExitEntity> = emptyList()): EmergencyExitState {
        val debt = DebtEngine.calculate(listOf(g1, g2), studyByCycle, now, events.map { it.toPenaltyItem() })
        val active = events.lastOrNull { it.isActive(now) }
        return EmergencyExitState(debt, active ?: events.lastOrNull(), active != null, debt.restrictedModeRequired && active == null,
            debt.restrictedModeRequired && !debt.hasUnsettledPenalty)
    }

    @Test fun dashboardKeepsOldDebtSeparateFromTodaysGoal() {
        val now = day + 3 * hour
        val ui = DashboardStateBuilder.build(state(mapOf(0L to 2 * hour, day to hour), now), false, 8, now, zone, Locale.US)
        assertEquals(8 * 60, ui.goalMinutesToday)
        assertEquals(0, ui.completedMinutesToday) // the extra hour paid yesterday's debt, not today's goal
        assertEquals(5 * 60, ui.outstandingDebtMinutes)
        assertEquals(listOf(5 * 60), ui.debtDays.map { it.owedMinutes })
        assertTrue(ui.isRestricted)
        assertTrue(ui.emergencyExitAvailable)
    }

    @Test fun dashboardShowsRemainingEmergencyAccessTime() {
        val now = day + 3 * hour
        val event = EmergencyExitEntity(id = 1L, activatedAtMillis = now - 10 * 60_000L, expiresAtMillis = now + 20 * 60_000L)
        val ui = DashboardStateBuilder.build(state(emptyMap(), now, listOf(event)), false, 8, now, zone, Locale.US)
        assertTrue(ui.isEmergencyAccessActive)
        assertFalse(ui.isRestricted)
        assertEquals(20 * 60_000L, ui.emergencyAccessRemainingMillis)
        assertFalse(ui.emergencyExitAvailable) // its penalty is still owed
    }

    @Test fun dashboardWithNoCyclesFallsBackToTheConfiguredGoal() {
        val empty = EmergencyExitState(DebtEngine.calculate(emptyList(), emptyMap(), 0L), null, false, false, false)
        val ui = DashboardStateBuilder.build(empty, true, 10, 0L, zone, Locale.US)
        assertEquals(10 * 60, ui.goalMinutesToday)
        assertTrue(ui.isStudySessionActive)
    }

    @Test fun historyListsNewestFirstWithStatusesAndPenalties() {
        val now = day + 3 * hour
        val event = EmergencyExitEntity(id = 7L, activatedAtMillis = day + hour, expiresAtMillis = day + hour + 30 * 60_000L)
        val s = state(mapOf(0L to 3 * hour), now, listOf(event))
        val ui = HistoryStateBuilder.build(s, listOf(event), now, zone, Locale.US)
        assertEquals(2, ui.days.size)
        assertEquals(HistoryDayStatus.IN_PROGRESS, ui.days[0].status) // today first
        assertEquals(HistoryDayStatus.DEBT, ui.days[1].status)
        assertEquals(5 * 60, ui.days[1].owedMinutes)
        assertEquals(1, ui.emergencyExits.size)
        assertEquals(30, ui.emergencyExits[0].penaltyMinutes)
        assertEquals(30, ui.emergencyExits[0].penaltyOwedMinutes)
        assertEquals(5 * 60 + 30, ui.totalDebtMinutes)
    }

    @Test fun historyMarksAFullyPaidDayAsGoalMet() {
        val now = day + 3 * hour
        val ui = HistoryStateBuilder.build(state(mapOf(0L to 8 * hour), now), emptyList(), now, zone, Locale.US)
        assertEquals(HistoryDayStatus.GOAL_MET, ui.days[1].status)
        assertEquals(0, ui.totalDebtMinutes)
    }
}
