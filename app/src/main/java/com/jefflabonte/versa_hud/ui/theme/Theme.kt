package com.jefflabonte.versa_hud.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

/**
 * VersaHUD is an in-vehicle head-up display: keep the UI dark and high-contrast
 * regardless of the device system theme to reduce glare while driving.
 */
private val HudDarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80,
    background = HudBackground,
    onBackground = HudOnBackground,
    surface = HudBackground,
    onSurface = HudOnBackground,
    surfaceVariant = HudBackground,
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
