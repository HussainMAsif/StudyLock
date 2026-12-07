package com.studylock.app.data

/**
 * One emergency exit per restriction episode: it can only be used while Restricted Mode is required and the
 * penalty of an earlier exit has been repaid. This also makes repeated taps and app restarts idempotent,
 * because a just-created exit has an unpaid penalty.
 */
object EmergencyExitPolicy {
    fun decide(hasUnsettledPenalty: Boolean, isRestrictedRequired: Boolean, nowMillis: Long): EmergencyExitActivation {
        if (!isRestrictedRequired) return EmergencyExitActivation.NotRestricted
        if (hasUnsettledPenalty) return EmergencyExitActivation.AlreadyUsed
        return EmergencyExitActivation.Activated(
            EmergencyExitEntity(activatedAtMillis = nowMillis, expiresAtMillis = nowMillis + EmergencyExitEntity.DURATION_MILLIS)
        )
    }
}

sealed interface EmergencyExitActivation {
    data class Activated(val event: EmergencyExitEntity) : EmergencyExitActivation
    data object AlreadyUsed : EmergencyExitActivation
    data object NotRestricted : EmergencyExitActivation
}
