package com.studylock.app.data

/** An emergency-exit penalty, owed from the cycle in which the exit was activated. */
data class PenaltyItem(val eventId: Long, val activatedAtMillis: Long, val penaltyMillis: Long)

/**
 * Study Debt allocation.
 *
 * Cycles are processed oldest to newest. Study done during a cycle first pays the oldest outstanding debt
 * (earlier missed goals and emergency penalties, in the order they arose) and only then that cycle's own
 * goal. Surplus beyond every outstanding amount is not carried forward, so a new day's goal always stays
 * separate from earlier days. Debt is never erased: an old goal stays owed until study actually pays it.
 */
object DebtEngine {
    private class Owed(val goalIndex: Int?, val penaltyIndex: Int?, var remaining: Long)

    fun calculate(
        goals: List<DailyGoalEntity>,
        studyByCycleStart: Map<Long, Long>,
        nowMillis: Long,
        penalties: List<PenaltyItem> = emptyList()
    ): DebtSnapshot {
        val ordered = goals.sortedBy { it.cycleStartMillis }
        val orderedPenalties = penalties.sortedBy { it.activatedAtMillis }
        val goalOwed = LongArray(ordered.size)
        val penaltyOwed = LongArray(orderedPenalties.size) { orderedPenalties[it].penaltyMillis.coerceAtLeast(0L) }
        val queue = mutableListOf<Owed>()

        // A penalty is owed from the cycle containing its activation (or the first cycle if it predates all of them).
        fun cycleIndexOf(penalty: PenaltyItem): Int =
            ordered.indexOfLast { it.cycleStartMillis <= penalty.activatedAtMillis }.coerceAtLeast(0)

        ordered.forEachIndexed { index, goal ->
            orderedPenalties.forEachIndexed { p, penalty ->
                if (cycleIndexOf(penalty) == index && penaltyOwed[p] > 0L) queue += Owed(null, p, penaltyOwed[p])
            }
            var available = (studyByCycleStart[goal.cycleStartMillis] ?: 0L).coerceAtLeast(0L)
            val iterator = queue.iterator()
            while (available > 0L && iterator.hasNext()) {
                val item = iterator.next()
                val paid = minOf(item.remaining, available)
                item.remaining -= paid
                available -= paid
                item.goalIndex?.let { goalOwed[it] = item.remaining }
                item.penaltyIndex?.let { penaltyOwed[it] = item.remaining }
                if (item.remaining == 0L) iterator.remove()
            }
            val amount = goal.goalMillis.coerceAtLeast(0L)
            val ownPaid = minOf(amount, available)
            goalOwed[index] = amount - ownPaid
            if (goalOwed[index] > 0L) queue += Owed(index, null, goalOwed[index])
        }
        // Without any cycle there is nothing to order a penalty against: it is simply owed in full.

        val rows = ordered.mapIndexed { index, goal ->
            val amount = goal.goalMillis.coerceAtLeast(0L)
            GoalBalance(goal, amount - goalOwed[index], goalOwed[index])
        }
        val penaltyBalances = orderedPenalties.mapIndexed { i, penalty ->
            PenaltyBalance(penalty.eventId, penalty.penaltyMillis.coerceAtLeast(0L), penaltyOwed[i])
        }
        val overdue = rows.filter { it.goal.cycleEndMillis <= nowMillis && it.owedMillis > 0L }
        val totalPenaltyOwed = penaltyBalances.sumOf { it.owedMillis }
        val totalDebt = overdue.sumOf { it.owedMillis } + totalPenaltyOwed
        return DebtSnapshot(rows, totalDebt, overdue.isNotEmpty() || totalPenaltyOwed > 0L, totalPenaltyOwed, penaltyBalances)
    }
}

data class GoalBalance(val goal: DailyGoalEntity, val completedMillis: Long, val owedMillis: Long)

data class PenaltyBalance(val eventId: Long, val penaltyMillis: Long, val owedMillis: Long)

data class DebtSnapshot(
    val balances: List<GoalBalance>,
    val outstandingDebtMillis: Long,
    val restrictedModeRequired: Boolean,
    val emergencyPenaltyMillis: Long = 0L,
    val penaltyBalances: List<PenaltyBalance> = emptyList()
) {
    /** True while an emergency-exit penalty has not been fully repaid; a new exit is not allowed until then. */
    val hasUnsettledPenalty: Boolean get() = penaltyBalances.any { it.owedMillis > 0L }
}
