package com.studylock.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.studylock.app.DailyGoalHoursKey
import com.studylock.app.MainActivity
import com.studylock.app.StudyLockApplication
import com.studylock.app.studyLockPreferences
import com.studylock.app.ui.dashboard.DashboardScreen
import com.studylock.app.ui.dashboard.DashboardStateBuilder
import com.studylock.app.ui.dashboard.DashboardUiState
import com.studylock.app.ui.history.HistoryScreen
import com.studylock.app.ui.settings.SettingsScreen
import com.studylock.app.ui.timer.TimerScreen
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun StudyLockNavHost(navController: NavHostController = rememberNavController()) {
    val context = LocalContext.current
    val application = context.applicationContext as StudyLockApplication
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var dashboardState by remember {
        mutableStateOf(
            DashboardUiState(
                cycleLabel = "Loading daily cycle", cycleStart = "", cycleEnd = "", cycleElapsedFraction = 0f,
                goalMinutesToday = 0, completedMinutesToday = 0, outstandingDebtMinutes = 0, debtDays = emptyList(),
                isStudySessionActive = false
            )
        )
    }
    var configuredGoalHours by remember { mutableIntStateOf(8) }

    // Recomputed from Room (never from a counter) while the app is visible; stops when it is in the background.
    LaunchedEffect(application, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                try {
                    val now = System.currentTimeMillis()
                    val goalHours = context.studyLockPreferences.data.first()[DailyGoalHoursKey] ?: 8
                    configuredGoalHours = goalHours
                    val exit = application.emergencyExitRepository.current(now, goalHours * 3_600_000L)
                    (context as? MainActivity)?.syncRestrictedMode(exit.isRestricted)
                    val sessionActive = application.studySessionRepository.openSession.first() != null
                    dashboardState = DashboardStateBuilder.build(exit, sessionActive, goalHours, now, ZoneId.systemDefault())
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Keep showing the last good state and retry on the next tick.
                }
                delay(1_000L)
            }
        }
    }

    NavHost(navController = navController, startDestination = StudyLockDestination.Dashboard.route) {
        composable(StudyLockDestination.Dashboard.route) {
            DashboardScreen(
                uiState = dashboardState,
                onStartStudyClick = { navController.navigate(StudyLockDestination.Timer.route) },
                onNavigateToTimer = { navController.navigate(StudyLockDestination.Timer.route) },
                onNavigateToHistory = { navController.navigate(StudyLockDestination.History.route) },
                onNavigateToSettings = { navController.navigate(StudyLockDestination.Settings.route) },
                onEmergencyExit = {
                    scope.launch {
                        try {
                            application.emergencyExitRepository.activate(goalMillis = configuredGoalHours * 3_600_000L)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            // The next refresh shows the real state; nothing was granted if the write failed.
                        }
                    }
                }
            )
        }
        composable(StudyLockDestination.Timer.route) { TimerScreen(onBack = { navController.popBackStack() }) }
        composable(StudyLockDestination.History.route) { HistoryScreen(onBack = { navController.popBackStack() }) }
        composable(StudyLockDestination.Settings.route) { SettingsScreen(onBack = { navController.popBackStack() }) }
    }
}
