package com.jefflabonte.versa_hud

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.jefflabonte.versa_hud.ui.theme.VersahudTheme
import org.junit.Rule
import org.junit.Test

class MainActivityTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun startupSplashExposesAccessibleLoadingState() {
        composeRule.setContent {
            VersahudTheme {
                StartupSplash()
            }
        }

        composeRule
            .onNodeWithContentDescription("Loading Open Car HUD")
            .assertIsDisplayed()
    }
}
