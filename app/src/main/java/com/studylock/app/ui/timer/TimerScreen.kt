@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.studylock.app.ui.timer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.studylock.app.StudyLockApplication
import com.studylock.app.ui.dashboard.formatMinutesAsHoursMinutes
import com.studylock.app.ui.theme.BrownInkMuted
import com.studylock.app.ui.theme.RustDebt
import com.studylock.app.ui.theme.SageSuccess
import com.studylock.app.ui.theme.TerracottaAccent
import com.studylock.app.util.formatMillisAsClock
import kotlinx.coroutines.delay

/**
 * The Study Timer screen: START / PAUSE / RESUME / STOP controls over a
 * live, timestamp-derived elapsed display, plus the running total of all
 * completed sessions. Backed by [TimerViewModel] + Room, so the active
 * session survives app restart and device reboot.
 */
@Composable
fun TimerScreen(onBack: () -> Unit) {
    val application = LocalContext.current.applicationContext as StudyLockApplication
    val factory = viewModelFactory {
        initializer { TimerViewModel(application.studySessionRepository) }
    }
    val viewModel: TimerViewModel = viewModel(factory = factory)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.errorMessage) {
        if (uiState.errorMessage != null) {
            delay(3_000L)
            viewModel.dismissError()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Study Timer", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            StatusLabel(uiState.sessionState)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = formatMillisAsClock(uiState.liveElapsedMillis),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(36.dp))

            TimerControls(
                sessionState = uiState.sessionState,
                isProcessing = uiState.isProcessing,
                onStart = viewModel::onStartClicked,
                onPause = viewModel::onPauseClicked,
                onResume = viewModel::onResumeClicked,
                onStop = viewModel::onStopClicked
            )

            uiState.errorMessage?.let { message ->
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = RustDebt
                )
            }

            Spacer(modifier = Modifier.height(40.dp))
            TotalCompletedCard(totalCompletedMillis = uiState.totalCompletedMillis)
        }
    }
}

@Composable
private fun StatusLabel(sessionState: SessionDisplayState) {
    val (text, color) = when (sessionState) {
        SessionDisplayState.IDLE -> "Ready to study" to BrownInkMuted
        SessionDisplayState.RUNNING -> "Studying…" to SageSuccess
        SessionDisplayState.PAUSED -> "Paused" to TerracottaAccent
    }
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = color,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun TimerControls(
    sessionState: SessionDisplayState,
    isProcessing: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit
) {
    when (sessionState) {
        SessionDisplayState.IDLE -> {
            Button(
                onClick = onStart,
                enabled = !isProcessing,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TerracottaAccent,
                    contentColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth().height(72.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(10.dp))
                Text("START STUDY", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
        SessionDisplayState.RUNNING -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedButton(
                    onClick = onPause,
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1f).height(60.dp)
                ) {
                    Icon(Icons.Filled.Pause, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("PAUSE", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onStop,
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RustDebt,
                        contentColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.weight(1f).height(60.dp)
                ) {
                    Icon(Icons.Filled.Stop, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("STOP", fontWeight = FontWeight.Bold)
                }
            }
        }
        SessionDisplayState.PAUSED -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Button(
                    onClick = onResume,
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TerracottaAccent,
                        contentColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.weight(1f).height(60.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("RESUME", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onStop,
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RustDebt),
                    modifier = Modifier.weight(1f).height(60.dp)
                ) {
                    Icon(Icons.Filled.Stop, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("STOP", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TotalCompletedCard(totalCompletedMillis: Long) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Total completed study time (all sessions)",
                style = MaterialTheme.typography.labelLarge,
                color = BrownInkMuted
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = formatMinutesAsHoursMinutes((totalCompletedMillis / 60_000L).toInt()),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
