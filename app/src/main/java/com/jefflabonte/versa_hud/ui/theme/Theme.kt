package com.jefflabonte.versa_hud.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * VersaHUD is an in-vehicle head-up display: keep the UI dark and high-contrast
 * regardless of the device system theme to reduce glare while driving.
 */
private val HudDarkColorScheme = darkColorScheme(
    primary = HudAccent,
    onPrimary = Color.White,
    secondary = HudAccentBright,
    onSecondary = Color.White,
    tertiary = ConnectionYellow,
    background = HudBackground,
    onBackground = HudOnBackground,
    surface = HudSurface,
    onSurface = HudOnBackground,
    surfaceVariant = HudSurfaceElevated,
    onSurfaceVariant = HudMuted,
    outline = HudDivider
)

@Composable
fun VersahudTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HudDarkColorScheme,
        typography = Typography,
        content = content
    )
}
