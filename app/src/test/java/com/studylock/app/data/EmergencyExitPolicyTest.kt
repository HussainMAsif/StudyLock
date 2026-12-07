package com.studylock.app.data

import org.junit.Assert.*
import org.junit.Test

class EmergencyExitPolicyTest {
    private val start = 1_000_000L

    private fun activated(now: Long = start) =
        EmergencyExitPolicy.decide(hasUnsettledPenalty = false, isRestrictedRequired = true, nowMillis = now) as EmergencyExitActivation.Activated

    @Test fun createsExactlyThirtyMinuteGrantAndPenalty() {
        val result = activated()
        assertEquals(start, result.event.activatedAtMillis)
        assertEquals(start + 30 * 60_000L, result.event.expiresAtMillis)
        assertEquals(30 * 60_000L, result.event.penaltyMillis)
    }

    @Test fun grantIsActiveImmediatelyAndBeforeExpiry() {
        val event = activated().event
        assertTrue(event.isActive(start))
        assertTrue(event.isActive(event.expiresAtMillis - 1))
    }

    @Test fun grantExpiresAtExactThirtyMinuteBoundary() {
        val event = activated().event
        assertFalse(event.isActive(event.expiresAtMillis))
        assertFalse(event.isActive(event.expiresAtMillis + 1))
    }

    @Test fun cannotActivateWhenNotRestricted() {
        assertSame(EmergencyExitActivation.NotRestricted, EmergencyExitPolicy.decide(false, false, start))
    }

    @Test fun unpaidPenaltyPreventsASecondExitEvenAfterExpiry() {
        assertSame(EmergencyExitActivation.AlreadyUsed, EmergencyExitPolicy.decide(true, true, start + 31 * 60_000L))
    }

    @Test fun exitBecomesAvailableAgainOnceThePenaltyIsRepaidAndANewRestrictionStarts() {
        assertTrue(EmergencyExitPolicy.decide(false, true, start + 86_400_000L) is EmergencyExitActivation.Activated)
    }

    @Test fun clockBeforeActivationDoesNotGrantAccess() {
        assertFalse(activated().event.isActive(start - 1))
    }
}
