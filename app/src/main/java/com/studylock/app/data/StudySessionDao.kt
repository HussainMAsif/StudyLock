package com.studylock.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudySessionDao {

    @Insert
    suspend fun insert(session: StudySessionEntity): Long

    @Update
    suspend fun update(session: StudySessionEntity)

    /**
     * The one session that is RUNNING or PAUSED, if any. There must never be
     * more than one row matching this query — [StudySessionRepository]
     * guarantees that by checking [getOpenSessionOnce] before inserting a
     * new RUNNING session.
     */
    @Query("SELECT * FROM study_sessions WHERE status != 'STOPPED' LIMIT 1")
    fun observeOpenSession(): Flow<StudySessionEntity?>

    @Query("SELECT * FROM study_sessions WHERE status != 'STOPPED' LIMIT 1")
    suspend fun getOpenSessionOnce(): StudySessionEntity?

    /** Sum of completed (STOPPED) sessions' active time — the running total shown on screen. */
    @Query("SELECT COALESCE(SUM(accumulatedActiveMillis), 0) FROM study_sessions WHERE status = 'STOPPED'")
    fun observeTotalCompletedMillis(): Flow<Long>

    @Query("SELECT * FROM study_sessions ORDER BY startTimestamp")
    suspend fun getAllSessionsOnce(): List<StudySessionEntity>

    /** Every session, newest first. */
    @Query("SELECT * FROM study_sessions ORDER BY startTimestamp DESC")
    fun observeAllSessions(): Flow<List<StudySessionEntity>>
}
