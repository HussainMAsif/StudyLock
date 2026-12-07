package com.studylock.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One durable emergency-exit grant. Each event carries its own 30-minute penalty, and the penalty is owed
 * exactly once because it is derived from this stored row (never recomputed from "now").
 */
@Entity(tableName = "emergency_exit_events")
data class EmergencyExitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val activatedAtMillis: Long,
    val expiresAtMillis: Long,
    val penaltyMillis: Long = PENALTY_MILLIS
) {
    fun isActive(nowMillis: Long): Boolean = nowMillis >= activatedAtMillis && nowMillis < expiresAtMillis
    fun toPenaltyItem() = PenaltyItem(id, activatedAtMillis, penaltyMillis)

    companion object {
        const val DURATION_MILLIS = 30 * 60 * 1000L
        const val PENALTY_MILLIS = 30 * 60 * 1000L
    }
}
