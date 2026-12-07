package com.studylock.app.data

import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow

/** Creates immutable per-cycle goal snapshots and computes FIFO debt allocations. */
class DailyCycleRepository(private val goalsDao: DailyGoalDao, private val sessions: StudySessionDao) {
    fun observeGoals(): Flow<List<DailyGoalEntity>> = goalsDao.observeAll()

    /** Inserts any missing cycles up to [nowMillis]. Idempotent: a cycle start is a primary key. */
    suspend fun ensureCycles(
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
        goalMillis: Long = DEFAULT_GOAL_MILLIS,
        cycleStart: LocalTime = DEFAULT_CYCLE_START
    ) {
        val last = goalsDao.getAll().lastOrNull()
        CyclePlanner.plan(last, nowMillis, zone, goalMillis, cycleStart).forEach { goalsDao.insert(it) }
    }

    suspend fun calculate(
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
        goalMillis: Long = DEFAULT_GOAL_MILLIS,
        penalties: List<PenaltyItem> = emptyList()
    ): DebtSnapshot {
        ensureCycles(nowMillis, zone, goalMillis)
        val allGoals = goalsDao.getAll()
        val intervals = sessions.getAllSessionsOnce().map { it.toStudyInterval(nowMillis) }
        return DebtEngine.calculate(allGoals, StudyAttribution.byCycle(allGoals, intervals), nowMillis, penalties)
    }

    companion object {
        val DEFAULT_CYCLE_START: LocalTime = LocalTime.of(22, 0)
        const val DEFAULT_GOAL_MILLIS: Long = 8 * 60 * 60 * 1000L
    }
}
