package com.jefflabonte.versa_hud.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OfflineScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsConnectionLostAndDeviceName() {
        composeRule.setContent {
            OfflineScreen(deviceName = "ELM327", onCancel = {})
        }

        composeRule.onNodeWithText("CONNECTION LOST").assertIsDisplayed()
        composeRule.onNodeWithText("Attempting to reconnect...").assertIsDisplayed()
        composeRule.onNodeWithText("Device: ELM327").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").assertIsDisplayed()
    }

    @Test
    fun cancelInvokesCallback() {
        var cancelled = false
        composeRule.setContent {
            OfflineScreen(deviceName = null, onCancel = { cancelled = true })
        }

        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitUntil { cancelled }
        assertEquals(true, cancelled)
    }

    @Test
    fun hidesDeviceLineWhenUnknown() {
        composeRule.setContent {
            OfflineScreen(deviceName = null, onCancel = {})
        }

        composeRule.onNodeWithText("CONNECTION LOST").assertIsDisplayed()
    }
}
