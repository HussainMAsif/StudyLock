# StudyLock: data protection, backup and testing notes

## Local persistence

- Sessions, daily-cycle goal snapshots and emergency-exit events live in Room (`studylock.db`). A running timer is stored as timestamps, so after an app/process/device restart elapsed time is recomputed from its resume timestamp. This is wall-clock time: changing the phone clock can change measured time, and a forgotten running timer keeps counting until you stop it.
- Migrations are additive and there is no destructive fallback: v1 → v2 adds daily goals, v2 → v3 adds the emergency-exit table, v3 → v4 converts that table from a single fixed row to one row per event (existing rows are copied).
- Debt is derived from these rows on every read, never stored as a mutable counter, so it cannot drift or be silently erased by a restart.
- The daily goal setting is stored in DataStore (`studylock_settings`).

## Encrypted backup and recovery

- Export is user initiated through Android's document picker. The file uses AES-256-GCM with a per-file random salt and nonce; the key is derived from your password with PBKDF2-HMAC-SHA256 (210,000 iterations). Use at least 8 characters. A forgotten password cannot be recovered.
- Backup format 2 stores sessions, daily goals and **every** emergency-exit event. Format 1 files (single event) can still be restored.
- Restore is merge-only and validates/decrypts everything before writing. It runs in one Room transaction, never deletes or overwrites local rows, and never changes your local goal setting.
  - Sessions are matched by start timestamp. A session that was still open when exported is restored as a *stopped* session closed at the export time, so a restore can never resurrect a timer that keeps counting.
  - Daily goals that overlap a cycle already on the phone are skipped so one stretch of time is never charged twice.
  - Emergency exits are matched by activation time.
- Android cloud/device-transfer backup excludes the database so an older cloud copy cannot overwrite current history. The encrypted file is the explicit backup path.

## Tests

- JVM unit tests (`app/src/test`): debt allocation, per-day study attribution, cycle planning (first run, missed days, DST, timezone change), cycle boundaries, emergency-exit policy, dashboard/history state builders and backup encryption.
- Instrumented tests (`app/src/androidTest`): session persistence/duplicate prevention and backup/restore merge behaviour against Room. They need an emulator or phone.
- Run from Android Studio's Gradle tool window: `:app:testDebugUnitTest`, then `:app:connectedDebugAndroidTest` with a device attached; or `./gradlew testDebugUnitTest connectedDebugAndroidTest`.

## Limits

Encryption protects backup contents when stored elsewhere, but an unlocked app can export data and a weak password is easier to guess. It is not tamper-proof against a rooted/compromised device. Uninstalling the app or a factory reset erases local data; keep an encrypted backup off the phone.
