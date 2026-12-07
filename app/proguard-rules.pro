# Release builds ship with isMinifyEnabled = false, so no keep rules are required today.
# If you enable minification later, Room, DataStore and AndroidX ship their own consumer rules;
# keep the Accessibility service class named in AndroidManifest.xml:
# -keep class com.studylock.app.restricted.RestrictedModeAccessibilityService
