package com.autowelcome.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val HudBackground = Color(0xFF070B10)
val HudSurface = Color(0xFF111821)
val HudSurfaceElevated = Color(0xFF18222D)
val HudSurfaceHigh = Color(0xFF202C39)
val HudBorder = Color(0xFF233040)
val HudGreen = Color(0xFF00E676)
val HudGreenDeep = Color(0xFF00210E)
val HudCyan = Color(0xFF00B0FF)
val HudCyanDeep = Color(0xFF001E2B)
val HudAmber = Color(0xFFFFB74D)
val HudRed = Color(0xFFFF5252)
val HudTextPrimary = Color(0xFFE6EDF3)
val HudTextSecondary = Color(0xFF8B98A5)
val HudTextMuted = Color(0xFF5C6B7A)

/** Subtle top glow used behind the main screen. */
val HudBackdrop = Brush.verticalGradient(
    0f to Color(0xFF0C1A17),
    0.35f to HudBackground,
    1f to HudBackground,
)

private val AutoWelcomeColorScheme = darkColorScheme(
    primary = HudGreen,
    onPrimary = HudGreenDeep,
    secondary = HudCyan,
    onSecondary = HudCyanDeep,
    tertiary = HudAmber,
    background = HudBackground,
    onBackground = HudTextPrimary,
    surface = HudSurface,
    onSurface = HudTextPrimary,
    surfaceVariant = HudSurfaceElevated,
    onSurfaceVariant = HudTextSecondary,
    surfaceContainer = HudSurface,
    surfaceContainerLow = HudSurface,
    surfaceContainerHigh = HudSurfaceElevated,
    surfaceContainerHighest = HudSurfaceHigh,
    outline = HudBorder,
    outlineVariant = HudBorder,
    error = HudRed,
    onError = Color.White,
)

/** Monospace "HUD label" style used for section titles and status tags. */
val HudLabelStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Bold,
    fontSize = 12.sp,
    letterSpacing = 1.2.sp,
)

private val AutoWelcomeTypography = Typography().let { base ->
    base.copy(
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    )
}

@Composable
fun AutoWelcomeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AutoWelcomeColorScheme,
        typography = AutoWelcomeTypography,
        content = content,
    )
}
