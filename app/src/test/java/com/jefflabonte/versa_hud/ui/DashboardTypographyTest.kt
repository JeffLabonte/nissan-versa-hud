package com.jefflabonte.versa_hud.ui

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jefflabonte.versa_hud.ui.theme.Typography
import com.jefflabonte.versa_hud.ui.theme.hudSpeed
import com.jefflabonte.versa_hud.ui.theme.hudSpeedUnit
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DashboardTypographyTest {

    @Test
    fun adaptiveSpeedFontSizeScalesWithAvailableSpaceAndFontScale() {
        assertEquals(67.2f.sp, adaptiveSpeedFontSize(240.dp, 320.dp, 1f))
        assertEquals(55.sp, adaptiveSpeedFontSize(500.dp, 500.dp, 2f))
    }

    @Test
    fun hudTokensProvideSemanticSpeedStyles() {
        assertEquals(32.sp, Typography.hudSpeed.fontSize)
        assertEquals(24.sp, Typography.hudSpeedUnit.fontSize)
    }
}
