@file:OptIn(ExperimentalMaterial3Api::class)

package com.studylock.app.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.studylock.app.DailyGoalHoursKey
import com.studylock.app.StudyLockApplication
import com.studylock.app.studyLockPreferences
import com.studylock.app.ui.dashboard.formatMinutesAsHoursMinutes
import com.studylock.app.ui.theme.BrownInkMuted
import com.studylock.app.ui.theme.RustDebt
import com.studylock.app.ui.theme.SageSuccess
import com.studylock.app.ui.theme.TerracottaAccent
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/** Day-by-day record of each daily cycle's goal, completed time and debt (oldest debt is paid first), plus emergency exits. */
@Composable
fun HistoryScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val application = context.applicationContext as StudyLockApplication
    val lifecycleOwner = LocalLifecycleOwner.current
    var state by remember { mutableStateOf<HistoryUiState?>(null) }
    var loadFailed by remember { mutableStateOf(false) }

    LaunchedEffect(application, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                try {
                    val now = System.currentTimeMillis()
                    val goalHours = context.studyLockPreferences.data.first()[DailyGoalHoursKey] ?: 8
                    val current = application.emergencyExitRepository.current(now, goalHours * 3_600_000L)
                    val events = application.database.emergencyExitDao().getAll()
                    state = HistoryStateBuilder.build(current, events, now, ZoneId.systemDefault())
                    loadFailed = false
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    loadFailed = true
                }
                delay(5_000L)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("History", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        val current = state
        when {
            current == null -> Text(
                if (loadFailed) "Could not load your history." else "Loading…",
                modifier = Modifier.padding(innerPadding).padding(24.dp),
                color = BrownInkMuted
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = if (current.totalDebtMinutes > 0) "Outstanding debt: ${formatMinutesAsHoursMinutes(current.totalDebtMinutes)}" else "No outstanding debt",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (current.totalDebtMinutes > 0) RustDebt else SageSuccess
                    )
                }
                if (current.days.isEmpty()) item { Text("Your first daily cycle will appear here.", color = BrownInkMuted) }
                items(current.days) { day -> HistoryDayCard(day) }
                if (current.emergencyExits.isNotEmpty()) {
                    item { Text("Emergency exits", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
                    items(current.emergencyExits) { exit -> HistoryExitCard(exit) }
                }
                item { Text("", modifier = Modifier.padding(bottom = 12.dp)) }
            }
        }
    }
}

@Composable
private fun HistoryDayCard(day: HistoryDay) {
    val (statusText, statusColor) = when (day.status) {
        HistoryDayStatus.GOAL_MET -> "Goal met" to SageSuccess
        HistoryDayStatus.IN_PROGRESS -> "In progress" to TerracottaAccent
        HistoryDayStatus.DEBT -> "Debt ${formatMinutesAsHoursMinutes(day.owedMinutes)}" to RustDebt
    }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(day.dateLabel, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${formatMinutesAsHoursMinutes(day.completedMinutes)} of ${formatMinutesAsHoursMinutes(day.goalMinutes)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BrownInkMuted
                )
            }
            Text(statusText, color = statusColor, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun HistoryExitCard(exit: HistoryEmergencyExit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(exit.whenLabel, style = MaterialTheme.typography.titleMedium)
            Text(
                "Penalty ${exit.penaltyMinutes}m" + if (exit.penaltyOwedMinutes > 0) " · ${exit.penaltyOwedMinutes}m still owed" else " · repaid",
                style = MaterialTheme.typography.bodyMedium,
                color = BrownInkMuted
            )
        }
    }
}
