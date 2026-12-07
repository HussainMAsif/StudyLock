package com.studylock.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EmergencyExitDao {
    @Insert
    suspend fun insert(event: EmergencyExitEntity): Long

    @Query("SELECT * FROM emergency_exit_events ORDER BY activatedAtMillis")
    suspend fun getAll(): List<EmergencyExitEntity>

    @Query("SELECT * FROM emergency_exit_events ORDER BY activatedAtMillis")
    fun observeAll(): Flow<List<EmergencyExitEntity>>

    @Query("SELECT COUNT(*) FROM emergency_exit_events WHERE activatedAtMillis = :activatedAtMillis")
    suspend fun countActivatedAt(activatedAtMillis: Long): Int
}
