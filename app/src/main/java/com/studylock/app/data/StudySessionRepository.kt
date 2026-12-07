package com.studylock.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Single source of truth for study session state. Every state-changing
 * operation runs inside [mutex], so two rapid taps on START (or any other
 * control) can never both see "no open session" and both insert one — this
 * is what actually prevents duplicate/overlapping sessions, not just the UI
 * disabling buttons.
 */
class StudySessionRepository(private val dao: StudySessionDao) {

    private val mutex = Mutex()

    /** The one open (RUNNING or PAUSED) session, or null when idle. Drives the Timer UI. */
    val openSession: Flow<StudySessionEntity?> = dao.observeOpenSession()

    /** Total time already banked from STOPPED sessions. */
    val totalCompletedMillis: Flow<Long> = dao.observeTotalCompletedMillis()

    val allSessions: Flow<List<StudySessionEntity>> = dao.observeAllSessions()

    /** Starts a new session. Fails if one is already open. */
    suspend fun startSession(now: Long = System.currentTimeMillis()) = mutex.withLock {
        val existing = dao.getOpenSessionOnce()
        check(existing == null) { "A study session is already active — stop or resume it first." }
        dao.insert(
            StudySessionEntity(
                startTimestamp = now,
                lastResumeTimestamp = now,
                accumulatedActiveMillis = 0L,
                status = SessionStatus.RUNNING
            )
        )
        Unit
    }

    /** Pauses the current RUNNING session, folding its active stretch into [StudySessionEntity.accumulatedActiveMillis]. */
    suspend fun pauseSession(now: Long = System.currentTimeMillis()) = mutex.withLock {
        val open = dao.getOpenSessionOnce()
        check(open != null) { "There is no active session to pause." }
        check(open.status == SessionStatus.RUNNING) { "Session is already paused." }
        val resumedAt = open.lastResumeTimestamp ?: now
        dao.update(
            open.copy(
                accumulatedActiveMillis = open.accumulatedActiveMillis + (now - resumedAt).coerceAtLeast(0),
                lastResumeTimestamp = null,
                status = SessionStatus.PAUSED
            )
        )
    }

    /** Resumes a PAUSED session, opening a new active stretch from now. */
    suspend fun resumeSession(now: Long = System.currentTimeMillis()) = mutex.withLock {
        val open = dao.getOpenSessionOnce()
        check(open != null) { "There is no paused session to resume." }
        check(open.status == SessionStatus.PAUSED) { "Session is already running." }
        dao.update(
            open.copy(
                lastResumeTimestamp = now,
                status = SessionStatus.RUNNING
            )
        )
    }

    /** Stops the current session (RUNNING or PAUSED), closing out any open active stretch first. */
    suspend fun stopSession(now: Long = System.currentTimeMillis()) = mutex.withLock {
        val open = dao.getOpenSessionOnce()
        check(open != null) { "There is no active session to stop." }
        val finalAccumulated = if (open.status == SessionStatus.RUNNING) {
            val resumedAt = open.lastResumeTimestamp ?: now
            open.accumulatedActiveMillis + (now - resumedAt).coerceAtLeast(0)
        } else {
            open.accumulatedActiveMillis
        }
        dao.update(
            open.copy(
                accumulatedActiveMillis = finalAccumulated,
                lastResumeTimestamp = null,
                endTimestamp = now,
                status = SessionStatus.STOPPED
            )
        )
    }
}
