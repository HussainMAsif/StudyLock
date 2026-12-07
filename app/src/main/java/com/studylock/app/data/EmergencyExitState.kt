package com.studylock.app.data

data class EmergencyExitState(
    val debt: DebtSnapshot,
    val event: EmergencyExitEntity?,
    val isTemporaryAccessActive: Boolean,
    val isRestricted: Boolean,
    val isExitAvailable: Boolean
)
