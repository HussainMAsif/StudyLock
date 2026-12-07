package com.studylock.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StudySessionPersistenceTest {
    @Test fun concurrentStartsCreateOnlyOneOpenSession() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, StudyLockDatabase::class.java).allowMainThreadQueries().build()
        try {
            val repository = StudySessionRepository(db.studySessionDao())
            val results = (1..2).map { async { runCatching { repository.startSession(1_000L) } } }.awaitAll()
            assertEquals(1, results.count { it.isSuccess })
            assertEquals(1, db.studySessionDao().getAllSessionsOnce().size)
        } finally { db.close() }
    }

    @Test fun runningSessionSurvivesDatabaseReopenAndUsesTimestamps() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "study-session-reboot-test.db"
        context.deleteDatabase(dbName)
        try {
            var db = Room.databaseBuilder(context, StudyLockDatabase::class.java, dbName).allowMainThreadQueries().build()
            StudySessionRepository(db.studySessionDao()).startSession(10_000L)
            db.close() // Simulated process/device restart: durable Room row remains.
            db = Room.databaseBuilder(context, StudyLockDatabase::class.java, dbName).allowMainThreadQueries().build()
            val open = db.studySessionDao().observeOpenSession().first()!!
            assertEquals(SessionStatus.RUNNING, open.status)
            val elapsedAfterReboot = open.accumulatedActiveMillis + (70_000L - open.lastResumeTimestamp!!).coerceAtLeast(0L)
            assertEquals(60_000L, elapsedAfterReboot)
            db.close()
        } finally { context.deleteDatabase(dbName) }
    }
}
