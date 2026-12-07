package com.studylock.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.TypeConverters

@Database(
    entities = [StudySessionEntity::class, DailyGoalEntity::class, EmergencyExitEntity::class],
    version = 4,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class StudyLockDatabase : RoomDatabase() {

    abstract fun studySessionDao(): StudySessionDao

    abstract fun dailyGoalDao(): DailyGoalDao

    abstract fun emergencyExitDao(): EmergencyExitDao

    fun dailyCycleRepository() = DailyCycleRepository(dailyGoalDao(), studySessionDao())

    companion object {
        private const val DATABASE_NAME = "studylock.db"

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS daily_goals (cycleStartMillis INTEGER NOT NULL, cycleEndMillis INTEGER NOT NULL, goalMillis INTEGER NOT NULL, zoneId TEXT NOT NULL, PRIMARY KEY(cycleStartMillis))")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS emergency_exit_events (id INTEGER NOT NULL, activatedAtMillis INTEGER NOT NULL, expiresAtMillis INTEGER NOT NULL, penaltyMillis INTEGER NOT NULL, PRIMARY KEY(id))")
            }
        }

        /** v3 stored a single emergency-exit row (id = 1); v4 allows one row per event with an auto-generated id. */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS emergency_exit_events_new (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, activatedAtMillis INTEGER NOT NULL, expiresAtMillis INTEGER NOT NULL, penaltyMillis INTEGER NOT NULL)")
                db.execSQL("INSERT INTO emergency_exit_events_new (id, activatedAtMillis, expiresAtMillis, penaltyMillis) SELECT id, activatedAtMillis, expiresAtMillis, penaltyMillis FROM emergency_exit_events")
                db.execSQL("DROP TABLE emergency_exit_events")
                db.execSQL("ALTER TABLE emergency_exit_events_new RENAME TO emergency_exit_events")
            }
        }

        @Volatile
        private var instance: StudyLockDatabase? = null

        fun getInstance(context: Context): StudyLockDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudyLockDatabase::class.java,
                    DATABASE_NAME
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build().also { instance = it }
            }
    }
}
