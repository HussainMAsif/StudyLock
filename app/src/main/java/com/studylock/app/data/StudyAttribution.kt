package com.studylock.app.data

/** One study session's wall-clock span and the active (un-paused) time it contains. */
data class StudyInterval(val startMillis: Long, val endMillis: Long, val activeMillis: Long)

/**
 * Attributes active study time to the daily cycle in which it happened, so surplus study on one day can
 * never silently pre-pay a later day (each cycle stays independent).
 *
 * A session that lies inside one cycle is attributed to it exactly. A session crossing a cycle boundary is
 * split in proportion to the wall-clock overlap with each cycle (pause positions are not stored, so this is
 * exact only when the session has no pauses across the boundary). The split always sums to the session total.
 */
object StudyAttribution {
    fun byCycle(goals: List<DailyGoalEntity>, intervals: List<StudyInterval>): Map<Long, Long> {
        if (goals.isEmpty()) return emptyMap()
        val ordered = goals.sortedBy { it.cycleStartMillis }
        val totals = HashMap<Long, Long>()
        fun add(cycleStart: Long, amount: Long) { totals[cycleStart] = (totals[cycleStart] ?: 0L) + amount }

        for (interval in intervals) {
            val active = interval.activeMillis.coerceAtLeast(0L)
            if (active == 0L) continue
            val span = interval.endMillis - interval.startMillis
            val pieces = if (span <= 0L) emptyList() else ordered.mapNotNull { goal ->
                val overlap = minOf(interval.endMillis, goal.cycleEndMillis) - maxOf(interval.startMillis, goal.cycleStartMillis)
                if (overlap > 0L) goal.cycleStartMillis to overlap else null
            }
            if (pieces.isEmpty()) {
                add(containingOrNearest(ordered, interval.startMillis), active)
                continue
            }
            val covered = pieces.sumOf { it.second }
            var assigned = 0L
            pieces.forEachIndexed { index, (cycleStart, overlap) ->
                val share = if (index == pieces.lastIndex) active - assigned else active * overlap / covered
                assigned += share
                add(cycleStart, share)
            }
        }
        return totals
    }

    private fun containingOrNearest(ordered: List<DailyGoalEntity>, at: Long): Long =
        ordered.lastOrNull { it.cycleStartMillis <= at }?.cycleStartMillis ?: ordered.first().cycleStartMillis
}
