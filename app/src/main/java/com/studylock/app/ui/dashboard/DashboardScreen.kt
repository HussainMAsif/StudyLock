@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.studylock.app.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.studylock.app.ui.theme.BrownInkMuted
import com.studylock.app.ui.theme.CreamCardAlt
import com.studylock.app.ui.theme.RustDebt
import com.studylock.app.ui.theme.SageSuccess
import com.studylock.app.ui.theme.StudyLockTheme
import com.studylock.app.ui.theme.TerracottaAccent

/**
 * The home screen of StudyLock: today's goal, progress, outstanding debt,
 * the primary Start Study action, and navigation to the other top-level
 * screens.
 *
 * [uiState] is produced from Room data (daily cycles, study sessions and
 * emergency-exit events) by the navigation host.
 */
@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onStartStudyClick: () -> Unit = {},
    onNavigateToTimer: () -> Unit = {},
    onNavigateToHistory: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onEmergencyExit: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "StudyLock",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            DashboardBottomBar(
                onNavigateToTimer = onNavigateToTimer,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToSettings = onNavigateToSettings
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Cards scroll if the screen is small or the font is large; the Start/Stop button below stays reachable.
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(modifier = Modifier.height(4.dp))
                DailyCycleCard(uiState = uiState)
                StudyGoalCard(uiState = uiState)
                StudyDebtCard(uiState = uiState)
                if (uiState.isRestricted || uiState.isEmergencyAccessActive) EmergencyAccessCard(uiState, onEmergencyExit)
            }
            StartStudyButton(
                isActive = uiState.isStudySessionActive,
                onClick = onStartStudyClick
            )
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun DailyCycleCard(uiState: DashboardUiState) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = uiState.cycleLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = BrownInkMuted
                )
                Text(
                    text = "${uiState.cycleStart} → ${uiState.cycleEnd}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { uiState.cycleElapsedFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = CreamCardAlt
            )
        }
    }
}

@Composable
private fun StudyGoalCard(uiState: DashboardUiState) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "Today's Study Goal",
                style = MaterialTheme.typography.labelLarge,
                color = BrownInkMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = formatMinutesAsHoursMinutes(uiState.goalMinutesToday),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = { uiState.todayProgressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = TerracottaAccent,
                trackColor = CreamCardAlt
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricColumn(
                    label = "Completed",
                    value = formatMinutesAsHoursMinutes(uiState.completedMinutesToday),
                    valueColor = SageSuccess
                )
                MetricColumn(
                    label = "Remaining",
                    value = if (uiState.isTodayGoalMet) "Goal met"
                            else formatMinutesAsHoursMinutes(uiState.remainingMinutesToday),
                    valueColor = if (uiState.isTodayGoalMet) SageSuccess
                                 else MaterialTheme.colorScheme.onSurface,
                    alignEnd = true
                )
            }
        }
    }
}

@Composable
private fun MetricColumn(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    alignEnd: Boolean = false
) {
    Column(
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = BrownInkMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = valueColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun StudyDebtCard(uiState: DashboardUiState) {
    val caughtUp = uiState.isCaughtUpOnDebt
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (caughtUp) MaterialTheme.colorScheme.surface
                             else RustDebt.copy(alpha = 0.10f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Study Debt",
                style = MaterialTheme.typography.labelLarge,
                color = BrownInkMuted
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (caughtUp) {
                Text(
                    text = "All caught up — no outstanding debt",
                    style = MaterialTheme.typography.bodyLarge,
                    color = SageSuccess,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Text(
                    text = buildString {
                        append(formatMinutesAsHoursMinutes(uiState.outstandingDebtMinutes))
                        append(" owed")
                        if (uiState.debtDays.isNotEmpty()) append(" from ${uiState.debtDays.size} earlier day(s)")
                        if (uiState.debtDays.sumOf { it.owedMinutes } < uiState.outstandingDebtMinutes) append(" + emergency-exit penalty")
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = RustDebt,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(10.dp))
                uiState.debtDays.forEach { day ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = day.dateLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrownInkMuted
                        )
                        Text(
                            text = formatMinutesAsHoursMinutes(day.owedMinutes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = RustDebt
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StartStudyButton(
    isActive: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = TerracottaAccent,
            contentColor = MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
    ) {
        Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = if (isActive) "RESUME STUDY" else "START STUDY",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun DashboardBottomBar(
    onNavigateToTimer: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        NavigationBarItem(
            selected = false,
            onClick = onNavigateToTimer,
            icon = { Icon(Icons.Filled.Timer, contentDescription = "Timer") },
            label = { Text("Timer") }
        )
        NavigationBarItem(
            selected = false,
            onClick = onNavigateToHistory,
            icon = { Icon(Icons.Filled.History, contentDescription = "History") },
            label = { Text("History") }
        )
        NavigationBarItem(
            selected = false,
            onClick = onNavigateToSettings,
            icon = { Icon(Icons.Filled.Settings, contentDescription = "Settings") },
            label = { Text("Settings") }
        )
    }
}

/** Design-time data for Android Studio previews only; never used at runtime. */
private val previewState = DashboardUiState(
    cycleLabel = "Today's Cycle", cycleStart = "10:00 PM", cycleEnd = "10:00 PM", cycleElapsedFraction = 0.42f,
    goalMinutesToday = 8 * 60, completedMinutesToday = 3 * 60 + 45, outstandingDebtMinutes = 90,
    debtDays = listOf(DebtDayEntry("Dec 5", 60), DebtDayEntry("Dec 6", 30)), isStudySessionActive = false
)

@Preview(showBackground = true, heightDp = 780)
@Composable
private fun DashboardScreenPreview() {
    StudyLockTheme {
        DashboardScreen(uiState = previewState)
    }
}

@Preview(showBackground = true, heightDp = 780, name = "Caught up on debt")
@Composable
private fun DashboardScreenCaughtUpPreview() {
    StudyLockTheme {
        DashboardScreen(uiState = previewState.copy(outstandingDebtMinutes = 0, debtDays = emptyList()))
    }
}

@Composable
private fun EmergencyAccessCard(uiState: DashboardUiState, onEmergencyExit: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (uiState.isEmergencyAccessActive) "Emergency access is active" else "Restricted Mode", style = MaterialTheme.typography.titleMedium)
            if (uiState.isEmergencyAccessActive) {
                val minutes = (uiState.emergencyAccessRemainingMillis / 60_000L).toInt().coerceAtLeast(0)
                Text("Access ends in about $minutes min. Restricted Mode returns automatically.")
            } else {
                Text("One 30-minute access window. It adds exactly 30 minutes to your study debt.")
                Button(onClick = onEmergencyExit, enabled = uiState.emergencyExitAvailable) {
                    Text(if (uiState.emergencyExitAvailable) "Use 30-minute emergency exit" else "Emergency exit already used")
                }
                if (!uiState.emergencyExitAvailable) Text("Repay its 30-minute penalty and your debt to end Restricted Mode.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
