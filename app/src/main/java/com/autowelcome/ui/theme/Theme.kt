package com.autowelcome.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val HudBackground = Color(0xFF0B0F14)
val HudSurface = Color(0xFF131A22)
val HudSurfaceElevated = Color(0xFF1A2430)
val HudBorder = Color(0xFF253241)
val HudGreen = Color(0xFF00E676)
val HudCyan = Color(0xFF00B0FF)
val HudRed = Color(0xFFFF5252)
val HudTextPrimary = Color(0xFFE6EDF3)
val HudTextSecondary = Color(0xFF8B98A5)

private val AutoWelcomeColorScheme = darkColorScheme(
    primary = HudGreen,
    onPrimary = Color(0xFF00210E),
    secondary = HudCyan,
    onSecondary = Color(0xFF001E2B),
    background = HudBackground,
    onBackground = HudTextPrimary,
    surface = HudSurface,
    onSurface = HudTextPrimary,
    surfaceVariant = HudSurfaceElevated,
    onSurfaceVariant = HudTextSecondary,
    error = HudRed,
    onError = Color.White,
)

@Composable
fun AutoWelcomeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AutoWelcomeColorScheme,
        content = content,
    )
}
