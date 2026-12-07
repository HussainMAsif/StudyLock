package com.studylock.app

import android.app.ActivityManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.studylock.app.navigation.StudyLockNavHost
import com.studylock.app.ui.theme.StudyLockTheme

class MainActivity : ComponentActivity() {
    private var lastRestricted: Boolean? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { StudyLockApp() }
    }

    /**
     * Ordinary installs can request user-confirmed screen pinning only; this never claims kiosk Lock Task.
     * Whether StudyLock started the pin is remembered on disk, so a pin it started is released when debt is
     * cleared even after the app was recreated, while a pin the user set up themselves is left alone.
     */
    fun syncRestrictedMode(restricted: Boolean) {
        if (lastRestricted == restricted) return
        lastRestricted = restricted
        val manager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        val prefs = getSharedPreferences(PIN_PREFS, Context.MODE_PRIVATE)
        if (restricted) {
            if (manager.lockTaskModeState == ActivityManager.LOCK_TASK_MODE_NONE) {
                try {
                    startLockTask() // On a non-DPC install Android offers screen pinning, which the user can exit.
                    prefs.edit().putBoolean(KEY_PIN_STARTED_BY_APP, true).apply()
                } catch (_: SecurityException) {
                    prefs.edit().putBoolean(KEY_PIN_STARTED_BY_APP, false).apply()
                }
            }
        } else if (prefs.getBoolean(KEY_PIN_STARTED_BY_APP, false)) {
            runCatching { stopLockTask() }
            prefs.edit().putBoolean(KEY_PIN_STARTED_BY_APP, false).apply()
        }
    }

    private companion object {
        const val PIN_PREFS = "studylock_pinning"
        const val KEY_PIN_STARTED_BY_APP = "pin_started_by_app"
    }
}

@Composable
private fun StudyLockApp() {
    StudyLockTheme {
        Surface(modifier = Modifier.fillMaxSize()) { StudyLockNavHost() }
    }
}
