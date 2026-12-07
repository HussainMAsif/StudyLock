package com.studylock.app.data

import org.junit.Assert.*
import org.junit.Test

class DebtEngineTest {
    private fun goal(day: Int, amount: Long = 100L) = DailyGoalEntity(day * 1000L, (day + 1) * 1000L, amount, "UTC")
    private fun study(vararg perDay: Pair<Int, Long>) = perDay.associate { (day, amount) -> day * 1000L to amount }

    @Test fun oldestDebtIsPaidBeforeNewerGoals() {
        // Nothing studied on days 1-2; 150 studied during day 3 pays day 1, then day 2, and never reaches day 3.
        val result = DebtEngine.calculate(listOf(goal(1), goal(2), goal(3)), study(3 to 150L), 3500L)
        assertEquals(listOf(100L, 50L, 0L), result.balances.map { it.completedMillis })
        assertEquals(50L, result.outstandingDebtMillis)
        assertTrue(result.restrictedModeRequired)
    }

    @Test fun paidDebtDoesNotCompleteTheCurrentDaysOwnGoal() {
        val result = DebtEngine.calculate(listOf(goal(1), goal(2)), study(2 to 100L), 2500L)
        assertEquals(0L, result.balances[0].owedMillis)
        assertEquals(0L, result.balances[1].completedMillis)
        assertEquals(100L, result.balances[1].owedMillis)
        assertFalse(result.restrictedModeRequired) // today's goal is not overdue yet
    }

    @Test fun surplusOnOneDayDoesNotPrepayLaterDays() {
        val result = DebtEngine.calculate(listOf(goal(1), goal(2)), study(1 to 500L), 2500L)
        assertEquals(100L, result.balances[0].completedMillis)
        assertEquals(0L, result.balances[1].completedMillis)
        assertEquals(100L, result.balances[1].owedMillis)
    }

    @Test fun goalIsNotDebtUntilItsDeadlinePasses() {
        val result = DebtEngine.calculate(listOf(goal(1)), emptyMap(), 1500L)
        assertEquals(0L, result.outstandingDebtMillis)
        assertFalse(result.restrictedModeRequired)
    }

    @Test fun missedGoalBecomesDebtAtTheDeadline() {
        val result = DebtEngine.calculate(listOf(goal(1)), study(1 to 40L), 2000L)
        assertEquals(60L, result.outstandingDebtMillis)
        assertTrue(result.restrictedModeRequired)
    }

    @Test fun emptyAndNegativeStudyAreSafe() {
        assertEquals(0L, DebtEngine.calculate(emptyList(), emptyMap(), 100L).outstandingDebtMillis)
        val result = DebtEngine.calculate(listOf(goal(1)), study(1 to -5L), 2500L)
        assertEquals(100L, result.outstandingDebtMillis)
    }

    @Test fun partialOldDayIsKeptSeparateFromNewDayGoal() {
        val result = DebtEngine.calculate(listOf(goal(1), goal(2)), study(1 to 30L), 3500L)
        assertEquals(70L, result.balances[0].owedMillis)
        assertEquals(100L, result.balances[1].owedMillis)
        assertEquals(170L, result.outstandingDebtMillis)
    }

    @Test fun debtOfAnOlderDayIsNeverErasedByTime() {
        val goals = (1..5).map { goal(it) }
        val result = DebtEngine.calculate(goals, emptyMap(), 100_000L)
        assertEquals(500L, result.outstandingDebtMillis)
        assertTrue(result.balances.all { it.owedMillis == 100L })
    }

    @Test fun emergencyPenaltyIsAddedExactlyOnceAndCanBeRepaid() {
        // Day 1's goal was missed (100 owed), so Restricted Mode applied; an exit during day 2 adds a penalty of 50.
        val goals = listOf(goal(1), goal(2))
        val items = listOf(PenaltyItem(1L, 2100L, 50L))
        val unpaid = DebtEngine.calculate(goals, emptyMap(), 2900L, items)
        assertEquals(150L, unpaid.outstandingDebtMillis)
        assertEquals(50L, unpaid.emergencyPenaltyMillis)
        assertTrue(unpaid.hasUnsettledPenalty)
        // Recalculating (e.g. after an app restart) must not add the penalty again.
        assertEquals(150L, DebtEngine.calculate(goals, emptyMap(), 2900L, items).outstandingDebtMillis)
        val halfPaid = DebtEngine.calculate(goals, study(2 to 125L), 2900L, items)
        assertEquals(25L, halfPaid.emergencyPenaltyMillis)
        assertEquals(25L, halfPaid.outstandingDebtMillis)
        val repaid = DebtEngine.calculate(goals, study(2 to 150L), 2900L, items)
        assertEquals(0L, repaid.outstandingDebtMillis)
        assertFalse(repaid.restrictedModeRequired)
        assertFalse(repaid.hasUnsettledPenalty)
        assertEquals(0L, repaid.balances[1].completedMillis) // paying old debt does not complete today's goal
    }

    @Test fun penaltyIsRepaidAfterOlderDebtAndBeforeNewerGoals() {
        val penalty = 30 * 60_000L
        // Day 1 goal missed (100 owed). Emergency exit during day 2 adds a penalty. Study on day 3 pays day 1 first.
        val goals = listOf(goal(1), goal(2), goal(3))
        val items = listOf(PenaltyItem(1L, 2500L, penalty))
        val result = DebtEngine.calculate(goals, study(3 to 100L + penalty / 2), 3500L, items)
        assertEquals(0L, result.balances[0].owedMillis)
        assertEquals(100L, result.balances[1].owedMillis)           // day 2's own goal is behind the penalty
        assertEquals(penalty / 2, result.emergencyPenaltyMillis)    // half of the penalty repaid
        assertEquals(0L, result.balances[2].completedMillis)
    }

    @Test fun twoPenaltiesAreTrackedSeparately() {
        val a = PenaltyItem(1L, 1500L, 50L)
        val b = PenaltyItem(2L, 2500L, 50L)
        val result = DebtEngine.calculate(listOf(goal(1), goal(2)), study(1 to 100L, 2 to 60L), 2500L, listOf(a, b))
        assertEquals(listOf(0L, 40L), result.penaltyBalances.map { it.owedMillis })
        assertEquals(40L, result.outstandingDebtMillis)
    }

    @Test fun penaltyWithoutAnyCycleIsOwedInFull() {
        val result = DebtEngine.calculate(emptyList(), emptyMap(), 10L, listOf(PenaltyItem(1L, 5L, 100L)))
        assertEquals(100L, result.outstandingDebtMillis)
        assertTrue(result.restrictedModeRequired)
    }
}
