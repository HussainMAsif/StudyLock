package com.studylock.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// StudyLock intentionally ships ONE cozy light scheme rather than
// following system dark mode or dynamic color: the "premium cream and brown"
// look is a deliberate brand choice for a focus app, not a Material default.
// A dark variant can be added later by branching on isSystemInDarkTheme().

private val StudyLockColorScheme = lightColorScheme(
    primary = BrownPrimary,
    onPrimary = CreamCard,
    primaryContainer = CreamCardAlt,
    onPrimaryContainer = BrownInk,

    secondary = TerracottaAccent,
    onSecondary = CreamCard,
    secondaryContainer = TerracottaAccent,
    onSecondaryContainer = CreamCard,

    background = CreamBackground,
    onBackground = BrownInk,

    surface = CreamCard,
    onSurface = BrownInk,
    surfaceVariant = CreamCardAlt,
    onSurfaceVariant = BrownInkMuted,

    outline = DividerCream,
    error = RustDebt,
    onError = CreamCard
)

@Composable
fun StudyLockTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StudyLockColorScheme,
        typography = StudyLockTypography,
        content = content
    )
}
