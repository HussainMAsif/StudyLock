package com.studylock.app.data

import androidx.room.TypeConverter

/**
 * Stores [SessionStatus] as its enum name (e.g. "RUNNING"). Dao queries that
 * compare against string literals like `status != 'STOPPED'` rely on this
 * being a plain `.name` round-trip — don't change the format here without
 * updating [StudySessionDao]'s raw @Query strings too.
 */
class Converters {
    @TypeConverter
    fun fromSessionStatus(value: SessionStatus): String = value.name

    @TypeConverter
    fun toSessionStatus(value: String): SessionStatus = SessionStatus.valueOf(value)
}
