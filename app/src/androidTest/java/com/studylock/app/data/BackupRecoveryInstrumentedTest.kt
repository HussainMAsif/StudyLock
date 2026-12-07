package com.studylock.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupRecoveryInstrumentedTest {
    @Test fun restoreMergesRecordsAndKeepsExistingRows() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = Room.inMemoryDatabaseBuilder(context, StudyLockDatabase::class.java).allowMainThreadQueries().build()
        val target = Room.inMemoryDatabaseBuilder(context, StudyLockDatabase::class.java).allowMainThreadQueries().build()
        try {
            source.studySessionDao().insert(StudySessionEntity(startTimestamp = 10L, endTimestamp = 20L, accumulatedActiveMillis = 10L, status = SessionStatus.STOPPED))
            source.dailyGoalDao().insert(DailyGoalEntity(100L, 200L, 80L, "UTC"))
            source.emergencyExitDao().insert(EmergencyExitEntity(activatedAtMillis = 200L, expiresAtMillis = 300L))
            target.studySessionDao().insert(StudySessionEntity(startTimestamp = 30L, endTimestamp = 40L, accumulatedActiveMillis = 10L, status = SessionStatus.STOPPED))

            val encrypted = StudyLockBackup.export(context, source, "backup-password".toCharArray())
            val summary = StudyLockBackup.restore(target, encrypted, "backup-password".toCharArray())

            assertEquals(1, summary.sessionsAdded)
            assertEquals(1, summary.dailyGoalsAdded)
            assertEquals(1, summary.emergencyEventsAdded)
            assertEquals(2, target.studySessionDao().getAllSessionsOnce().size)
            assertEquals(1, target.dailyGoalDao().getAll().size)
            assertEquals(1, target.emergencyExitDao().getAll().size)
        } finally { source.close(); target.close() }
    }

    @Test fun restoreOfSameBackupDoesNotDuplicateHistory() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, StudyLockDatabase::class.java).allowMainThreadQueries().build()
        try {
            db.studySessionDao().insert(StudySessionEntity(startTimestamp = 10L, endTimestamp = 20L, accumulatedActiveMillis = 10L, status = SessionStatus.STOPPED))
            val backup = StudyLockBackup.export(context, db, "backup-password".toCharArray())
            StudyLockBackup.restore(db, backup, "backup-password".toCharArray())
            StudyLockBackup.restore(db, backup, "backup-password".toCharArray())
            assertEquals(1, db.studySessionDao().getAllSessionsOnce().size)
        } finally { db.close() }
    }

    @Test fun restoredOpenSessionIsClosedSoItCannotKeepCountingForever() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = Room.inMemoryDatabaseBuilder(context, StudyLockDatabase::class.java).allowMainThreadQueries().build()
        val target = Room.inMemoryDatabaseBuilder(context, StudyLockDatabase::class.java).allowMainThreadQueries().build()
        try {
            // A session that was RUNNING when exported: 5 s already banked, resumed at t=1000.
            source.studySessionDao().insert(StudySessionEntity(startTimestamp = 500L, accumulatedActiveMillis = 5_000L, lastResumeTimestamp = 1_000L, status = SessionStatus.RUNNING))
            val backup = StudyLockBackup.export(context, source, "backup-password".toCharArray())
            StudyLockBackup.restore(target, backup, "backup-password".toCharArray())
            val restored = target.studySessionDao().getAllSessionsOnce().single()
            assertEquals(SessionStatus.STOPPED, restored.status)
            assertNull(target.studySessionDao().getOpenSessionOnce())
            assertTrue(restored.accumulatedActiveMillis >= 5_000L)
        } finally { source.close(); target.close() }
    }

    @Test fun overlappingGoalWindowsAreNotImportedTwice() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = Room.inMemoryDatabaseBuilder(context, StudyLockDatabase::class.java).allowMainThreadQueries().build()
        val target = Room.inMemoryDatabaseBuilder(context, StudyLockDatabase::class.java).allowMainThreadQueries().build()
        try {
            source.dailyGoalDao().insert(DailyGoalEntity(100L, 200L, 80L, "UTC"))
            target.dailyGoalDao().insert(DailyGoalEntity(150L, 250L, 80L, "UTC"))
            val summary = StudyLockBackup.restore(target, StudyLockBackup.export(context, source, "backup-password".toCharArray()), "backup-password".toCharArray())
            assertEquals(0, summary.dailyGoalsAdded)
            assertEquals(1, target.dailyGoalDao().getAll().size)
        } finally { source.close(); target.close() }
    }
}
