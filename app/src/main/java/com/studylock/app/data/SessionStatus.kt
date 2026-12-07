package com.studylock.app.data

/**
 * Lifecycle of a single [StudySessionEntity].
 *
 * Only one session may be [RUNNING] or [PAUSED] at any time across the
 * whole database — that invariant is what [StudySessionRepository] enforces
 * to prevent duplicate/overlapping sessions. Once a session is [STOPPED] it
 * is immutable and counts toward total completed study time.
 */
enum class SessionStatus {
    RUNNING,
    PAUSED,
    STOPPED
}
