package com.studylock.app.restricted

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.studylock.app.DailyGoalHoursKey
import com.studylock.app.StudyLockApplication
import com.studylock.app.studyLockPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Best-effort self-discipline aid. It never inspects view text or clicks controls;
 * it reads only the package name of the foreground window and returns to StudyLock.
 */
class RestrictedModeAccessibilityService : AccessibilityService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var busy = false
    private var lastCheckAt = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val packageName = event?.packageName?.toString() ?: return
        val defaultDialer = runCatching {
            packageManager.resolveActivity(Intent(Intent.ACTION_DIAL), 0)?.activityInfo?.packageName
        }.getOrNull()
        if (packageName == this.packageName || packageName == defaultDialer || packageName in CRITICAL_PACKAGES) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED) return

        val nowElapsed = android.os.SystemClock.elapsedRealtime()
        if (busy || nowElapsed - lastCheckAt < EVENT_THROTTLE_MILLIS) return
        lastCheckAt = nowElapsed
        if (!getSharedPreferences(PREFS_NAME, MODE_PRIVATE).getBoolean(KEY_ACCESSIBILITY_CONSENT, false)) return

        busy = true
        serviceScope.launch {
            try {
                val app = application as StudyLockApplication
                val hours = studyLockPreferences.data.first()[DailyGoalHoursKey] ?: 8
                val state = app.emergencyExitRepository.current(goalMillis = hours * 3_600_000L)
                if (state.isRestricted && !state.isTemporaryAccessActive) {
                    withContext(Dispatchers.Main) { returnToStudyLock() }
                }
            } catch (_: Exception) {
                // Fail open if local state cannot be read: never trap calls or system UI.
            } finally {
                busy = false
            }
        }
    }

    private fun returnToStudyLock() {
        val intent = packageManager.getLaunchIntentForPackage(packageName) ?:
            Intent(this, com.studylock.app.MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        runCatching { startActivity(intent) }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val PREFS_NAME = "restricted_mode_consent"
        const val KEY_ACCESSIBILITY_CONSENT = "foreground_package_enforcement_consented"
        const val EVENT_THROTTLE_MILLIS = 750L

        /** Packages that must remain usable for calls, emergency response and essential OS control. */
        val CRITICAL_PACKAGES = setOf(
            "com.android.phone", "com.android.server.telecom", "com.google.android.dialer",
            "com.google.android.apps.emergencyassist", "com.android.emergency",
            "com.android.systemui", "com.android.settings", "com.google.android.permissioncontroller",
            "com.android.permissioncontroller", "com.google.android.packageinstaller"
        )

        fun component(context: android.content.Context) =
            ComponentName(context, RestrictedModeAccessibilityService::class.java)
    }
}
