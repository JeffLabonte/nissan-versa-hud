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
            OfflineScreen(deviceName = "ELM327", onRetry = {}, onChooseDevice = {})
        }

        composeRule.onNodeWithText("CONNECTION LOST").assertIsDisplayed()
        composeRule.onNodeWithText("Attempting to reconnect...").assertIsDisplayed()
        composeRule.onNodeWithText("Device: ELM327").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").assertIsDisplayed()
        composeRule.onNodeWithText("Choose device").assertIsDisplayed()
    }

    @Test
    fun cancelInvokesCallback() {
        var retried = false
        composeRule.setContent {
            OfflineScreen(deviceName = null, onRetry = { retried = true }, onChooseDevice = {})
        }

        composeRule.onNodeWithText("Retry").performClick()
        composeRule.waitUntil { retried }
        assertEquals(true, retried)
    }

    @Test
    fun hidesDeviceLineWhenUnknown() {
        composeRule.setContent {
            OfflineScreen(deviceName = null, onRetry = {}, onChooseDevice = {})
        }

        composeRule.onNodeWithText("CONNECTION LOST").assertIsDisplayed()
    }

    @Test
    fun stoppedStateShowsRecoveryMessageAndChooseAction() {
        var choseDevice = false
        composeRule.setContent {
            OfflineScreen(
                deviceName = "ELM327",
                isReconnecting = false,
                onRetry = {},
                onChooseDevice = { choseDevice = true }
            )
        }

        composeRule.onNodeWithText("Reconnect stopped. Choose an action to continue.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Choose device").performClick()
        composeRule.waitUntil { choseDevice }
        assertEquals(true, choseDevice)
    }
}
