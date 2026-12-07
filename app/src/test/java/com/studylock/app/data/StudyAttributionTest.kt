package com.studylock.app.data

import org.junit.Assert.*
import org.junit.Test

class StudyAttributionTest {
    private fun goal(day: Int) = DailyGoalEntity(day * 1000L, (day + 1) * 1000L, 100L, "UTC")

    @Test fun sessionInsideOneCycleIsAttributedToIt() {
        val result = StudyAttribution.byCycle(listOf(goal(1), goal(2)), listOf(StudyInterval(1100L, 1500L, 400L)))
        assertEquals(mapOf(1000L to 400L), result)
    }

    @Test fun sessionCrossingMidnightIsSplitByOverlapAndSumsExactly() {
        val result = StudyAttribution.byCycle(listOf(goal(1), goal(2)), listOf(StudyInterval(1900L, 2100L, 101L)))
        assertEquals(101L, result.values.sum())
        assertEquals(50L, result[1000L])
        assertEquals(51L, result[2000L])
    }

    @Test fun pausedSessionOnlyCountsItsActiveTime() {
        val result = StudyAttribution.byCycle(listOf(goal(1)), listOf(StudyInterval(1000L, 1900L, 300L)))
        assertEquals(300L, result[1000L])
    }

    @Test fun zeroLengthAndEmptyInputsAreSafe() {
        assertTrue(StudyAttribution.byCycle(emptyList(), listOf(StudyInterval(0, 10, 10))).isEmpty())
        assertEquals(mapOf(1000L to 5L), StudyAttribution.byCycle(listOf(goal(1)), listOf(StudyInterval(1200L, 1200L, 5L))))
        assertTrue(StudyAttribution.byCycle(listOf(goal(1)), listOf(StudyInterval(1100L, 1200L, 0L))).isEmpty())
    }

    @Test fun timeBeforeTheFirstCycleFallsIntoTheFirstCycle() {
        val result = StudyAttribution.byCycle(listOf(goal(5)), listOf(StudyInterval(100L, 200L, 50L)))
        assertEquals(mapOf(5000L to 50L), result)
    }
}
