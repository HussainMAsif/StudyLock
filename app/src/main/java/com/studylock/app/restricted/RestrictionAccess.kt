package com.studylock.app.restricted

import android.app.AppOpsManager
import android.content.Context
import android.os.Process
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.accessibilityservice.AccessibilityServiceInfo

object RestrictionAccess {
    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        return manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK).any {
            it.resolveInfo.serviceInfo.packageName == context.packageName &&
                it.resolveInfo.serviceInfo.name == RestrictedModeAccessibilityService::class.java.name
        }
    }

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        @Suppress("DEPRECATION")
        return appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED
    }

    fun openAccessibilitySettings(context: Context) =
        context.startActivity(Settings.ACTION_ACCESSIBILITY_SETTINGS.asSettingsIntent())

    fun openUsageAccessSettings(context: Context) =
        context.startActivity(Settings.ACTION_USAGE_ACCESS_SETTINGS.asSettingsIntent())

    fun openSecuritySettings(context: Context) =
        context.startActivity(Settings.ACTION_SECURITY_SETTINGS.asSettingsIntent())

    private fun String.asSettingsIntent() = android.content.Intent(this).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
}
