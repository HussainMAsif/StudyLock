package com.studylock.app.ui.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studylock.app.data.SessionStatus
import com.studylock.app.data.StudySessionEntity
import com.studylock.app.data.StudySessionRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class TimerViewModel(
    private val repository: StudySessionRepository
) : ViewModel() {

    private val isProcessing = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)

    /**
     * Emits once immediately, then once a second, purely to trigger
     * recomputation of elapsed time from real timestamps — it never counts
     * ticks itself, it just asks [buildUiState] to re-read
     * [System.currentTimeMillis] each time. This is what "reliable
     * elapsed-time calculation" means per the project's development rules.
     */
    private val ticker: Flow<Unit> = flow {
        while (true) {
            emit(Unit)
            delay(1_000L)
        }
    }

    val uiState: StateFlow<TimerUiState> = combine(
        repository.openSession,
        repository.totalCompletedMillis,
        ticker,
        isProcessing
    ) { openSession, totalCompletedMillis, _, processing ->
        buildUiState(openSession, totalCompletedMillis, processing)
    }
        .combine(errorMessage) { state, error -> state.copy(errorMessage = error) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000L),
            initialValue = TimerUiState.initial
        )

    private fun buildUiState(
        openSession: StudySessionEntity?,
        totalCompletedMillis: Long,
        processing: Boolean
    ): TimerUiState {
        val now = System.currentTimeMillis()
        val (displayState, liveElapsed) = when (openSession?.status) {
            null -> SessionDisplayState.IDLE to 0L
            SessionStatus.RUNNING -> {
                val resumedAt = openSession.lastResumeTimestamp ?: now
                val elapsed = openSession.accumulatedActiveMillis + (now - resumedAt).coerceAtLeast(0L)
                SessionDisplayState.RUNNING to elapsed
            }
            SessionStatus.PAUSED -> SessionDisplayState.PAUSED to openSession.accumulatedActiveMillis
            SessionStatus.STOPPED -> SessionDisplayState.IDLE to 0L // excluded by the DAO query; defensive only
        }
        return TimerUiState(
            sessionState = displayState,
            liveElapsedMillis = liveElapsed,
            totalCompletedMillis = totalCompletedMillis,
            isProcessing = processing
        )
    }

    fun onStartClicked() = runGuarded { repository.startSession() }

    fun onPauseClicked() = runGuarded { repository.pauseSession() }

    fun onResumeClicked() = runGuarded { repository.resumeSession() }

    fun onStopClicked() = runGuarded { repository.stopSession() }

    fun dismissError() {
        errorMessage.update { null }
    }

    private fun runGuarded(action: suspend () -> Unit) {
        if (isProcessing.value) return // debounce double-taps while a prior action is still in flight
        viewModelScope.launch {
            isProcessing.value = true
            try {
                action()
                errorMessage.value = null
            } catch (e: IllegalStateException) {
                errorMessage.value = e.message
            } finally {
                isProcessing.value = false
            }
        }
    }
}
