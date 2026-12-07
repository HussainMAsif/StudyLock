# StudyLock: Restricted Mode on a standard Android install

## Implemented behavior

- StudyLock derives Restricted Mode from its Room debt and emergency-exit records. Its dashboard continues to host the StudyLock timer, so study controls remain available.
- While restricted, the activity requests `startLockTask()`. Because StudyLock is not a Device Owner or eligible Profile Owner, Android can offer only user-confirmed screen pinning. The user may unpin at any time.
- If the user separately consents in StudyLock and enables its Accessibility service in Android Settings, the service observes only foreground window package names (not view content) and launches StudyLock after a non-exempt app opens while debt remains. The service exempts phone/dialer, emergency, System UI, Settings, permission and package-installer surfaces.
- Accessibility access is disabled unless the user first accepts the in-app disclosure and then enables the service in Android Settings. The user may disable or uninstall it at any time.
- Usage access is informational only in this build. StudyLock does not query app history; UsageStatsManager cannot block launches.
- No Device Admin receiver, Device Owner claim, overlay permission, call permission, lock-screen suppression or factory reset is used.

## Limits on a stock Pixel 8a

- Ordinary apps cannot silently enter kiosk Lock Task, set the Lock Task allowlist, block Settings, prevent app uninstall/force-stop, prevent safe mode or factory reset, or guarantee that users cannot bypass enforcement. Device Owner provisioning generally requires a managed-device setup; this app does not request or simulate it.
- Screen pinning is user-exitable, may be disabled in Pixel settings and is not equivalent to kiosk mode. Android/OEM system UI can vary.
- Accessibility enforcement is best-effort: the app may briefly appear before StudyLock returns; Android may stop/restart services; users can disable the service; and Settings/permission surfaces are intentionally exempt. Background-activity launch rules or OEM behavior may prevent a return in some cases.
- Incoming call and emergency interfaces are not intercepted by the service. Screen pinning and Android's system call UI interaction can vary by OS/OEM version; StudyLock cannot guarantee every call presentation path.
- The device lock screen, biometric unlock, power menu, Quick Settings, emergency SOS and other critical system functions are left under Android's control.
- Google Play distribution of an AccessibilityService for app-return behavior requires policy review, prominent disclosure, affirmative consent and applicable Play declarations; StudyLock must not label itself an accessibility tool because disability assistance is not its primary purpose.

## User setup

1. In StudyLock Settings, review and accept the Accessibility disclosure if you want best-effort app-return behavior.
2. Open Android Accessibility settings and enable **StudyLock app return helper**. This separate system step is mandatory.
3. Optionally enable App pinning in Android Security settings. When a debt restriction begins, Android may show a pinning confirmation.
4. Usage Access is not required. Granting it does not make the restriction stronger.
