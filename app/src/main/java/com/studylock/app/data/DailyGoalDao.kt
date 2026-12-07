package com.studylock.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyGoalDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(goal: DailyGoalEntity)

    @Query("SELECT * FROM daily_goals ORDER BY cycleStartMillis")
    fun observeAll(): Flow<List<DailyGoalEntity>>

    @Query("SELECT * FROM daily_goals ORDER BY cycleStartMillis")
    suspend fun getAll(): List<DailyGoalEntity>
}
