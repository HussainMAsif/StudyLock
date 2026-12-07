# StudyLock validation report

## Inputs
`StudyLock-Phase2.zip` (Phases 1-2) is an earlier snapshot of `StudyLock-Complete.zip` (Phases 1-7): every file in Phase 2 exists in Complete, 13 of them in an older form. Complete was used as the base and audited; nothing from Phase 2 was lost.

## Build / test status (honest)
- **Android build: NOT run.** No Android SDK/Gradle distribution was reachable here. No APK was built. Compose, Room (kapt) and manifest code was reviewed statically only.
- **Verified:** the pure-Kotlin logic (DebtEngine, CyclePlanner, StudyAttribution, DailyCycleWindow, EmergencyExitPolicy, DashboardStateBuilder, HistoryStateBuilder, BackupCrypto) compiled with kotlinc 1.9.24 and **46 JVM tests passed** using a minimal JUnit-compatible runner (not Gradle/real JUnit).
- **Not run:** instrumented tests (need device/emulator), Room migrations, UI.

## Fixed issues
Compile/build:
1. `DashboardScreen` signature was missing `)` (syntax error).
2. `EmergencyExitRepository` passed a parameter `DailyCycleRepository.calculate` did not accept (compile error); the emergency penalty position was also never forwarded to the engine.
3. `TimerScreen` imported non-existent `androidx.compose.foundation.layout.weight` and `OutlinedButtonDefaults`.
4. Experimental Material3 APIs (TopAppBar, FilterChip) lacked opt-in.
5. Missing Gradle wrapper files (`gradlew`, `gradlew.bat`, jar) added; `.gitignore` added.
6. Manifest: `ProtectedPermissions` lint suppression for the optional usage-access permission; `<queries>` for the dialer (Android 11+ package visibility).

Logic:
7. Study time was pooled across all days, so a surplus on one day silently pre-paid later days. Study is now attributed per cycle and pays oldest debt first, then that day's goal.
8. First cycle began at the previous 10 PM, charging new users for hours before install (instant Restricted Mode). It now starts at first run with a prorated goal.
9. After a timezone change cycles drifted off 10 PM; boundaries now re-align (with a prorated transition cycle).
10. Emergency exit was usable once per app lifetime; now once per restriction (available again after its penalty is repaid). Events are stored one row each (migration v3→v4); each penalty is counted exactly once and tracked individually.
11. Backup restore could resurrect an open session as RUNNING, counting days of fake study; open sessions are now closed at export time. Overlapping imported goal windows (double charging) are skipped. Restore no longer overwrites the local goal setting. Format 2 added; format 1 still readable.
12. Pinning was not released after app recreation; the "started by StudyLock" flag is now persisted.
13. Dashboard polled the database every second even in the background and could crash the composition on a DB error; now lifecycle-aware with error handling.
14. Backup crypto/file IO moved off the main thread.
15. Dashboard cards scroll so the Start button stays reachable; debt card no longer says "0 earlier days" for penalty-only debt.
16. History was a placeholder; it is now a real screen. Sample data removed from runtime code (previews only).

## Features implemented
Daily cycles, goals, timestamp timer, FIFO debt, Restricted Mode state, emergency exit, history, encrypted merge backup, screen pinning request, opt-in Accessibility helper.

## Partially implemented
- Restricted Mode enforcement (standard-install limits; best effort).
- Sessions crossing 10 PM are split proportionally (pauses not recorded).
- No background deadline notification.

## Needs real-device testing
Screen pin prompt, Accessibility return behaviour on Pixel 8a/Android 14+, call and emergency flows, process death/reboot with a running timer, DST/timezone changes, file picker backup/restore, migrations from an older installed build, the first Gradle sync.
