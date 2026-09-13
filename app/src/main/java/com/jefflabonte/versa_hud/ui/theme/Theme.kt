package com.jefflabonte.versa_hud.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * Versahud is an in-vehicle head-up display: the UI must stay high-contrast
 * black-on-white regardless of system theme to remain legible in daylight.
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

private val HudLightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

@Composable
fun VersahudTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) HudDarkColorScheme else HudLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
