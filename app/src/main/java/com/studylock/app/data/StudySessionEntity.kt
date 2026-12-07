package com.studylock.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A single study session, possibly spanning one or more active (un-paused)
 * stretches.
 *
 * Elapsed time is always derived from wall-clock timestamps, never from
 * counting UI ticks, so it survives process death, app restart and device
 * reboot without drift:
 *
 * - [accumulatedActiveMillis] is the sum of every active stretch that has
 *   already been closed out (by a PAUSE or STOP).
 * - [lastResumeTimestamp] is when the current active stretch began (only
 *   set while [status] is [SessionStatus.RUNNING]; null otherwise).
 * - A RUNNING session's *current* elapsed time is therefore always
 *   `accumulatedActiveMillis + (now - lastResumeTimestamp)`, computed fresh
 *   from [System.currentTimeMillis] whenever it's displayed — see
 *   [com.studylock.app.ui.timer.TimerViewModel].
 *
 * Time spent PAUSED is never added to [accumulatedActiveMillis], so paused
 * time is correctly excluded from study totals even across an app restart.
 */
@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    /** Epoch millis when this session was first started (never changes). */
    val startTimestamp: Long,

    /** Epoch millis when this session was stopped, or null while open. */
    val endTimestamp: Long? = null,

    /** Sum of all active stretches already closed out, in milliseconds. */
    val accumulatedActiveMillis: Long = 0L,

    /** Epoch millis the current active stretch resumed at, or null if not RUNNING. */
    val lastResumeTimestamp: Long? = null,

    val status: SessionStatus = SessionStatus.RUNNING
) {
    /** Active (un-paused) study time of this session as of [nowMillis], derived purely from timestamps. */
    fun activeMillisAt(nowMillis: Long): Long =
        if (status == SessionStatus.RUNNING) {
            accumulatedActiveMillis + (nowMillis - (lastResumeTimestamp ?: nowMillis)).coerceAtLeast(0L)
        } else {
            accumulatedActiveMillis
        }

    /** Wall-clock span used to attribute this session to daily cycles. */
    fun toStudyInterval(nowMillis: Long): StudyInterval =
        StudyInterval(startTimestamp, endTimestamp ?: nowMillis, activeMillisAt(nowMillis))
}
