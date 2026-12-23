package com.jefflabonte.versa_hud.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.pow

class ColorContrastTest {
    @Test
    fun `muted and connection gray colors meet AA against HUD surfaces`() {
        val mutedSurfaces = listOf(
            "background" to HudBackground,
            "surface" to HudSurface,
            "elevated surface" to HudSurfaceElevated
        )
        val connectionGraySurfaces = mutedSurfaces

        (mutedSurfaces.map { Triple("HudMuted on ${it.first}", HudMuted, it.second) } +
            connectionGraySurfaces.map {
                Triple("ConnectionGray on ${it.first}", ConnectionGray, it.second)
            }).forEach { (description, foreground, background) ->
            assertTrue(
                contrastRatio(foreground, background) >= 4.5,
                "$description must meet WCAG AA (ratio was ${
                    "%.2f".format(contrastRatio(foreground, background))
                })"
            )
        }
    }

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val foregroundLuminance = relativeLuminance(foreground)
        val backgroundLuminance = relativeLuminance(background)
        return (maxOf(foregroundLuminance, backgroundLuminance) + 0.05) /
            (minOf(foregroundLuminance, backgroundLuminance) + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun linearize(channel: Float): Double {
            val value = channel.toDouble()
            return if (value <= 0.04045) {
                value / 12.92
            } else {
                (value + 0.055).div(1.055).pow(2.4)
            }
        }

        return 0.2126 * linearize(color.red) +
            0.7152 * linearize(color.green) +
            0.0722 * linearize(color.blue)
    }

}
