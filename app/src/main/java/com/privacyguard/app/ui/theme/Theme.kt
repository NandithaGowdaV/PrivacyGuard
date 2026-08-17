package com.privacyguard.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val PrivacyGuardColorScheme = darkColorScheme(
    primary = AccentCyan,
    onPrimary = BackgroundDark,
    secondary = AccentCyanMuted,
    background = BackgroundDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    error = RiskHigh,
    outline = Divider
)

@Composable
fun PrivacyGuardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PrivacyGuardColorScheme,
        typography = PrivacyGuardTypography,
        content = content
    )
}
