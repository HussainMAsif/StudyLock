package com.studylock.app.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

class EmergencyExitRepository(private val database: StudyLockDatabase) {
    private val dao = database.emergencyExitDao()
    val events: Flow<List<EmergencyExitEntity>> = dao.observeAll()

    /** Grants one 30-minute window. Runs in a transaction so double taps cannot create two penalties. */
    suspend fun activate(
        nowMillis: Long = System.currentTimeMillis(),
        goalMillis: Long = DailyCycleRepository.DEFAULT_GOAL_MILLIS
    ): EmergencyExitActivation = database.withTransaction {
        val debt = calculateDebt(nowMillis, goalMillis)
        when (val decision = EmergencyExitPolicy.decide(debt.hasUnsettledPenalty, debt.restrictedModeRequired, nowMillis)) {
            is EmergencyExitActivation.Activated -> {
                val id = dao.insert(decision.event)
                EmergencyExitActivation.Activated(decision.event.copy(id = id))
            }
            else -> decision
        }
    }

    private suspend fun calculateDebt(nowMillis: Long, goalMillis: Long): DebtSnapshot =
        database.dailyCycleRepository().calculate(
            nowMillis, goalMillis = goalMillis, penalties = dao.getAll().map { it.toPenaltyItem() }
        )

    suspend fun current(
        nowMillis: Long = System.currentTimeMillis(),
        goalMillis: Long = DailyCycleRepository.DEFAULT_GOAL_MILLIS
    ): EmergencyExitState {
        val debt = calculateDebt(nowMillis, goalMillis)
        val events = dao.getAll()
        val active = events.lastOrNull { it.isActive(nowMillis) }
        return EmergencyExitState(
            debt = debt,
            event = active ?: events.lastOrNull(),
            isTemporaryAccessActive = active != null,
            isRestricted = debt.restrictedModeRequired && active == null,
            isExitAvailable = debt.restrictedModeRequired && !debt.hasUnsettledPenalty
        )
    }
}
