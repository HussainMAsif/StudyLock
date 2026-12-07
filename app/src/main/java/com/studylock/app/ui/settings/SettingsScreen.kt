@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.studylock.app.ui.settings

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.datastore.preferences.core.edit
import com.studylock.app.DailyGoalHoursKey
import com.studylock.app.StudyLockApplication
import com.studylock.app.data.StudyLockBackup
import com.studylock.app.studyLockPreferences
import com.studylock.app.restricted.RestrictedModeAccessibilityService
import com.studylock.app.restricted.RestrictionAccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.compose.ui.text.input.PasswordVisualTransformation

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var hours by remember { mutableIntStateOf(8) }
    var custom by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(context.restrictionPrefs().getBoolean(RestrictedModeAccessibilityService.KEY_ACCESSIBILITY_CONSENT, false)) }
    var serviceEnabled by remember { mutableStateOf(false) }
    var usageEnabled by remember { mutableStateOf(false) }
    var backupPassword by remember { mutableStateOf("") }
    var backupMessage by remember { mutableStateOf<String?>(null) }
    val application = context.applicationContext as StudyLockApplication
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri: Uri? ->
        if (uri != null) scope.launch {
            runCatching {
                val encrypted = StudyLockBackup.export(context, application.database, backupPassword.toCharArray())
                withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)?.use { it.write(encrypted) } ?: error("Could not open the selected backup file.") }
                backupMessage = "Encrypted backup saved."
            }.onFailure { backupMessage = it.message ?: "Backup export failed." }
        }
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            runCatching {
                val encrypted = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Could not read the selected backup file.") }
                val result = StudyLockBackup.restore(application.database, encrypted, backupPassword.toCharArray())
                backupMessage = "Recovery merged ${result.sessionsAdded} sessions, ${result.dailyGoalsAdded} daily goals and ${result.emergencyEventsAdded} emergency exits. Existing records and your goal setting were kept."
            }.onFailure { backupMessage = it.message ?: "Backup recovery failed." }
        }
    }

    fun refreshAccess() {
        serviceEnabled = RestrictionAccess.isAccessibilityServiceEnabled(context)
        usageEnabled = RestrictionAccess.hasUsageAccess(context)
        consent = context.restrictionPrefs().getBoolean(RestrictedModeAccessibilityService.KEY_ACCESSIBILITY_CONSENT, false)
    }
    LaunchedEffect(Unit) { hours = context.studyLockPreferences.data.first()[DailyGoalHoursKey] ?: 8; refreshAccess() }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) refreshAccess() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Settings") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Daily study goal", style = MaterialTheme.typography.titleLarge)
            Text("This setting applies to cycles created from now on. Existing daily goals stay unchanged.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(7, 8, 10).forEach { value ->
                FilterChip(selected = hours == value, onClick = { hours = value; scope.launch { context.studyLockPreferences.edit { it[DailyGoalHoursKey] = value } } }, label = { Text("${value}h") })
            } }
            OutlinedTextField(value = custom, onValueChange = { custom = it.filter(Char::isDigit).take(2) }, label = { Text("Custom hours (1 to 24)") }, singleLine = true)
            Button(onClick = { custom.toIntOrNull()?.takeIf { it in 1..24 }?.let { value -> hours = value; scope.launch { context.studyLockPreferences.edit { it[DailyGoalHoursKey] = value } } } }, enabled = custom.toIntOrNull()?.let { it in 1..24 } == true) { Text("Save custom goal") }
            Text("Daily cycle: 10:00 PM to 10:00 PM")

            HorizontalDivider()
            Text("Encrypted backup and recovery", style = MaterialTheme.typography.titleLarge)
            Text("Backups contain study sessions, daily goals and emergency-exit records. They are encrypted on this device with the password you enter. Keep the password safe; there is no password reset.")
            OutlinedTextField(value = backupPassword, onValueChange = { backupPassword = it }, label = { Text("Backup password (8+ characters)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { exportPicker.launch("StudyLock-backup.slbackup") }, enabled = backupPassword.length >= 8) { Text("Export encrypted backup") }
                OutlinedButton(onClick = { importPicker.launch(arrayOf("application/octet-stream", "application/*", "*/*")) }, enabled = backupPassword.length >= 8) { Text("Recover backup") }
            }
            backupMessage?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            Text("Recovery is merge-only: it never deletes local history, and a matching cycle or emergency record already on this phone is kept.", style = MaterialTheme.typography.bodySmall)

            HorizontalDivider()
            Text("Restricted Mode on this phone", style = MaterialTheme.typography.titleLarge)
            Text("Standard Android apps cannot block other apps or enable kiosk Lock Task. StudyLock can request user-confirmed screen pinning and, if you explicitly enable its Accessibility service, return to StudyLock when another app opens. Both can be exited or disabled in Android Settings.")
            OutlinedButton(onClick = { RestrictionAccess.openSecuritySettings(context) }) { Text("Open Security settings for App pinning") }
            Text("Accessibility disclosure: when enabled, StudyLock receives foreground window package names to detect app switches. It does not read screen text, record calls, or press buttons. It returns to StudyLock while debt is outstanding. Phone, emergency, System UI, Settings and permission screens are exempt. Android always lets you disable or uninstall the service.", style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = consent, onCheckedChange = { accepted ->
                    consent = accepted
                    context.restrictionPrefs().edit().putBoolean(RestrictedModeAccessibilityService.KEY_ACCESSIBILITY_CONSENT, accepted).apply()
                })
                Text("I understand and want to enable the optional app-return service")
            }
            Text(if (serviceEnabled) "Accessibility service: enabled" else "Accessibility service: not enabled")
            Button(onClick = { RestrictionAccess.openAccessibilitySettings(context) }, enabled = consent) { Text("Open Accessibility settings") }
            Text("If you choose StudyLock in Accessibility settings, Android may show a separate system warning. You can switch it off there at any time.", style = MaterialTheme.typography.bodySmall)

            Text(if (usageEnabled) "Usage access: enabled" else "Usage access: not enabled (optional)")
            Text("Android UsageStatsManager can report app usage after special access is granted, but cannot stop apps. StudyLock does not read usage history in this build and does not require this access for Restricted Mode.", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = { RestrictionAccess.openUsageAccessSettings(context) }) { Text("Open Usage Access settings") }
        }
    }
}

private fun Context.restrictionPrefs() = getSharedPreferences(RestrictedModeAccessibilityService.PREFS_NAME, Context.MODE_PRIVATE)
