package com.studylock.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A fixed cycle snapshot. Boundaries are instants, so timezone changes never rewrite history. */
@Entity(tableName = "daily_goals")
data class DailyGoalEntity(
    @PrimaryKey val cycleStartMillis: Long,
    val cycleEndMillis: Long,
    val goalMillis: Long,
    val zoneId: String
)
