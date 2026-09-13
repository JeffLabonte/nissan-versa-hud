package com.jefflabonte.versa_hud.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jefflabonte.versa_hud.ConnectionStatus
import com.jefflabonte.versa_hud.DashboardContext
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DashboardScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val disconnectedContext = DashboardContext(
        speed = null,
        lastUpdateMillis = System.currentTimeMillis(),
        obdProtocolLatencyMs = null,
        connectionStatus = ConnectionStatus.DISCONNECTED,
        connectedDeviceName = null
    )

    private val connectedContext = DashboardContext(
        speed = 88,
        lastUpdateMillis = System.currentTimeMillis(),
        obdProtocolLatencyMs = 35L,
        connectionStatus = ConnectionStatus.CONNECTED,
        connectedDeviceName = "ELM327"
    )

    @Test
    fun disconnected_showsDashSpeedAndStatus() {
        composeRule.setContent {
            DashboardScreen(context = disconnectedContext, onToggleNav = {})
        }

        composeRule.onNodeWithText("--").assertIsDisplayed()
        composeRule.onNodeWithText("DISCONNECTED").assertIsDisplayed()
        composeRule.onNodeWithText("km/h").assertIsDisplayed()
    }

    @Test
    fun connected_showsSpeedDeviceNameAndLatency() {
        composeRule.setContent {
            DashboardScreen(context = connectedContext, onToggleNav = {})
        }

        composeRule.onNodeWithText("88").assertIsDisplayed()
        composeRule.onNodeWithText("ELM327").assertIsDisplayed()
        composeRule.onNodeWithText("Latency: 0 ms", substring = true).assertIsDisplayed()
    }

    @Test
    fun tapAnywhereTogglesNavigation() {
        var toggled = false
        composeRule.setContent {
            DashboardScreen(context = connectedContext, onToggleNav = { toggled = true })
        }

        composeRule.onNodeWithText("km/h").performClick()
        composeRule.waitUntil { toggled }
        assertTrue(toggled)
    }

    @Test
    fun staleStatusIsDisplayed() {
        val staleContext = connectedContext.copy(connectionStatus = ConnectionStatus.STALE, speed = null)
        composeRule.setContent {
            DashboardScreen(context = staleContext, onToggleNav = {})
        }

        composeRule.onNodeWithText("STALE").assertIsDisplayed()
        composeRule.onNodeWithText("--").assertIsDisplayed()
    }

    @Test
    fun offlineStatusIsDisplayed() {
        val offlineContext = connectedContext.copy(connectionStatus = ConnectionStatus.OFFLINE, speed = null)
        composeRule.setContent {
            DashboardScreen(context = offlineContext, onToggleNav = {})
        }

        composeRule.onNodeWithText("OFFLINE - RECONNECTING").assertIsDisplayed()
    }
}
