# StudyLock

An offline Android study-discipline app. You set a daily goal, start and stop study sessions manually, and any shortfall at the 10 PM deadline becomes **Study Debt** that must be repaid (oldest first) before Restricted Mode ends.

- Package: `com.studylock.app` · Kotlin · Jetpack Compose · Material 3 · Room · DataStore
- minSdk 26, targetSdk/compileSdk 34 · Gradle Kotlin DSL · Target device: Google Pixel 8a
- No internet, accounts, analytics, paid APIs or cloud services. The app declares no INTERNET permission.

## 1. How it works

| Area | Behaviour |
|---|---|
| Daily cycle | 10:00 PM → next day 10:00 PM (local time). Goal is 7 h, 8 h, 10 h or custom 1–24 h (Settings). Each cycle stores its own goal snapshot, so changing the goal only affects cycles created later. |
| First run / timezone change | The first cycle starts when you first open the app (not at the previous 10 PM) with a prorated goal. After a timezone change one short transition cycle re-aligns to 10 PM local time. Normal days, including 23/25-hour DST days, carry the full goal. |
| Timer | Start / pause / resume / stop. Elapsed time is computed from stored timestamps, so it survives closing the app, process death and reboot. Only one open session can exist; rapid double taps cannot create duplicates. |
| Study Debt | When a cycle ends with its goal unmet, the missing time stays attached to that day. Study done during a cycle first repays the oldest outstanding debt, then that cycle's own goal. Surplus never pre-pays future days, and debt is never erased by time. |
| Restricted Mode | Active while any earlier day (or an emergency-exit penalty) is still owed. It ends only when all of that is repaid. Repaying old debt does not mark today's separate goal as done. The Timer and Dashboard stay usable. |
| Emergency exit | One 30-minute access window per restriction. It adds exactly 30 minutes of debt, stored once in Room (restarts cannot add it again). A new exit is available only after its penalty is repaid. |
| History | Day-by-day goal, completed time and debt, plus emergency exits and their repayment status. |
| Backup | Password-encrypted export/import (AES-256-GCM), merge-only restore. |

### What Restricted Mode can and cannot do

A normal Android app **cannot** block the whole phone. StudyLock does only what a standard install is allowed to do, and never uses Device Owner provisioning, factory reset or other risky device control:

1. **Screen pinning** (`startLockTask`): Android asks you to confirm; you can always unpin.
2. **Optional Accessibility helper**: if you accept the in-app disclosure *and* enable the service in Android Settings, StudyLock reads only the foreground app's package name and brings itself back while debt is owed. Phone/dialer, emergency, System UI, Settings and permission screens are exempt. It is best-effort and you can switch it off at any time.

Details: [`docs/RESTRICTED_MODE_LIMITATIONS.md`](docs/RESTRICTED_MODE_LIMITATIONS.md). StudyLock is a self-discipline aid, not tamper-proof security.

## 2. Required software

- **Android Studio** Koala (2024.1.1) or newer (AGP 8.5.2 requires it). It bundles the needed JDK (17 or newer).
- Android SDK Platform 34 and Build-Tools 34 (Android Studio offers to install them).
- Internet **for the first Gradle sync only** (downloads Gradle 8.7 and libraries).
- A Pixel 8a (or any Android 8.0+ phone) with a USB cable, or an emulator.

## 3. Open the project

1. Extract `StudyLock_Final_AndroidStudio_Project.zip`.
2. Android Studio → **File → Open** → select the extracted `StudyLock` folder (the one containing `settings.gradle.kts`).
3. Choose **Trust Project** if asked.

## 4. Gradle Sync

Sync starts automatically. If not: **File → Sync Project with Gradle Files**. The Gradle wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`) is included, and Android Studio creates `local.properties` with your SDK path. If sync reports a missing SDK, install Platform 34 via **Tools → SDK Manager**.

## 5. Connect your phone

1. On the phone: **Settings → About phone** → tap **Build number** 7 times.
2. **Settings → System → Developer options** → enable **USB debugging** (or **Wireless debugging** on Android 11+ and pair via **Device Manager → Pair using Wi-Fi**).
3. Connect by USB and accept the "Allow USB debugging?" prompt.
4. The phone should appear in Android Studio's device drop-down.

## 6. Run

Select the **app** configuration and your phone, then press **Run ▶**. Or from a terminal: `./gradlew installDebug` (Windows: `gradlew.bat installDebug`).

## 7. Permissions and setup on the phone

| Item | Required? | Notes |
|---|---|---|
| Notifications, location, storage, internet | Not used | Nothing to grant. Backup uses Android's file picker. |
| Screen pinning | Optional | Android Settings → Security (or Security & privacy) → **App pinning**. Enable it if you want Restricted Mode to request pinning. |
| Accessibility service | Optional | StudyLock Settings → accept disclosure → **Open Accessibility settings** → **StudyLock app return helper** → On. Android shows its own warning. |
| Usage access | Not needed | Shown for information only; StudyLock does not read usage history. |
| Battery | Recommended | Allow unrestricted battery use if Android stops the Accessibility service. |

## 8. Build a debug APK

- Android Studio: **Build → Build Bundle(s) / APK(s) → Build APK(s)**, or terminal `./gradlew assembleDebug`.
- Output: `app/build/outputs/apk/debug/app-debug.apk`. Install it with `adb install -r app-debug.apk` or copy it to the phone.

## 9. Build a signed release APK

1. **Build → Generate Signed Bundle / APK… → APK → Next**.
2. **Create new…** keystore, save it **outside** the project (a `.jks` is git-ignored), and record the passwords and alias. Losing the keystore prevents future updates.
3. Choose the **release** variant, keep signature versions V1 and V2 enabled, **Finish**.
4. Output: `app/release/app-release.apk` (Android Studio shows a **locate** link). Install with `adb install -r app-release.apk`.

No keystore or credentials are stored in this project.

## 10. Known limitations and remaining tasks

- **Not compiled or run in the environment that produced this ZIP** (no Android SDK there). The pure-Kotlin logic (debt engine, cycles, attribution, policy, state builders, backup crypto) was compiled and its 46 unit tests were run. The Android/Compose/Room code was reviewed statically only. See [`docs/VALIDATION_REPORT.md`](docs/VALIDATION_REPORT.md). Expect to do a first sync/build yourself and report any compiler message.
- Restricted Mode is best-effort on a standard install (see above). Users can unpin, disable the service or uninstall.
- Enforcement is checked when StudyLock is open or when the Accessibility helper receives a window event. There is no background deadline notification yet.
- Timer uses wall-clock time. Changing the phone clock, or leaving a session running, affects measured time. Setting the clock forward creates past cycles and therefore debt; nothing erases it automatically.
- A study session that crosses a 10 PM boundary is split between the two days in proportion to wall-clock time (pause positions are not stored).
- A forgotten backup password cannot be recovered. Uninstall or factory reset erases local data unless you keep an exported backup.
- Light theme only. The History screen lists all days (no filtering or paging).

## Project layout

```
app/src/main/java/com/studylock/app/
  MainActivity.kt, StudyLockApplication.kt
  data/        Room entities/DAOs, repositories, DebtEngine, CyclePlanner, StudyAttribution, backup
  navigation/  NavHost and destinations
  restricted/  Accessibility helper and settings shortcuts
  ui/          dashboard, timer, history, settings, theme
  util/        formatting helpers
app/src/test/        JVM unit tests
app/src/androidTest/ instrumented tests (device/emulator)
docs/                limitations, backup/testing notes, validation report
```
