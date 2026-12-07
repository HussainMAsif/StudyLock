// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    id("com.android.application") version "8.5.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
    // kapt is used (instead of KSP) to generate Room's DAO implementations,
    // since kapt ships as part of the same Kotlin Gradle plugin release as
    // kotlin-android above, so the versions are guaranteed to match.
    id("org.jetbrains.kotlin.kapt") version "1.9.24" apply false
}
