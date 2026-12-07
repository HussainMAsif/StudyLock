package com.studylock.app

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.studylock.app.data.EmergencyExitRepository
import com.studylock.app.data.StudyLockDatabase
import com.studylock.app.data.StudySessionRepository

val Context.studyLockPreferences by preferencesDataStore(name = "studylock_settings")
val DailyGoalHoursKey = intPreferencesKey("daily_goal_hours")

class StudyLockApplication : Application() {
    val database: StudyLockDatabase by lazy { StudyLockDatabase.getInstance(this) }
    val studySessionRepository: StudySessionRepository by lazy { StudySessionRepository(database.studySessionDao()) }
    val dailyCycleRepository by lazy { database.dailyCycleRepository() }
    val emergencyExitRepository by lazy { EmergencyExitRepository(database) }
}
