package com.studylock.app.navigation

/**
 * Top-level destinations for StudyLock.
 *
 * The four top-level screens of StudyLock.
 */
sealed class StudyLockDestination(val route: String) {
    data object Dashboard : StudyLockDestination("dashboard")
    data object Timer : StudyLockDestination("timer")
    data object History : StudyLockDestination("history")
    data object Settings : StudyLockDestination("settings")
}
