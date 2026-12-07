package com.studylock.app.ui.timer

/** What the Timer screen's controls should show. */
enum class SessionDisplayState {
    IDLE,    // no open session — show START
    RUNNING, // open session actively counting — show PAUSE + STOP
    PAUSED   // open session exists but not counting — show RESUME + STOP
}

data class TimerUiState(
    val sessionState: SessionDisplayState = SessionDisplayState.IDLE,
    /** Live elapsed time of the current session, recomputed from timestamps every tick. 0 when IDLE. */
    val liveElapsedMillis: Long = 0L,
    /** Sum of all previously STOPPED sessions. */
    val totalCompletedMillis: Long = 0L,
    /** True while a start/pause/resume/stop action is in flight, to debounce double-taps in the UI. */
    val isProcessing: Boolean = false,
    /** Set when a control was tapped in an invalid state (e.g. two rapid START taps); cleared after being shown. */
    val errorMessage: String? = null
) {
    companion object {
        val initial = TimerUiState()
    }
}
