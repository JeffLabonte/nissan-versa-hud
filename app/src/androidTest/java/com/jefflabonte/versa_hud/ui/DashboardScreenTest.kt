package com.jefflabonte.versa_hud.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.size
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jefflabonte.versa_hud.ConnectionStatus
import com.jefflabonte.versa_hud.DashboardContext
import com.jefflabonte.versa_hud.domain.model.TripData
import org.junit.Assert.assertFalse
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
        connectedDeviceName = null,
        tripData = TripData()
    )

    private val connectedContext = DashboardContext(
        speed = 88,
        lastUpdateMillis = System.currentTimeMillis(),
        obdProtocolLatencyMs = 35L,
        connectionStatus = ConnectionStatus.CONNECTED,
        connectedDeviceName = "ELM327",
        tripData = TripData(
            isInitialized = true,
            distanceKm = 12.34,
            fuelConsumedLiters = 1.23,
            fuelLevelCurrent = 67f,
            startTimeMillis = System.currentTimeMillis() - 3_661_000L
        )
    )

    @Test
    fun disconnected_showsDashSpeedAndStatusIcon() {
        composeRule.setContent {
            DashboardScreen(context = disconnectedContext, onToggleNav = {})
        }

        composeRule.onNodeWithText("--").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Connection status: DISCONNECTED").assertIsDisplayed()
        composeRule.onNodeWithText("DISCONNECTED").assertIsDisplayed()
        composeRule.onNodeWithText("km/h").assertIsDisplayed()
    }

    @Test
    fun connected_showsSpeedDeviceNameAndLatencyIcons() {
        composeRule.setContent {
            DashboardScreen(context = connectedContext, onToggleNav = {})
        }

        composeRule.onNodeWithText("88").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Connection status: ELM327").assertIsDisplayed()
        composeRule.onNodeWithText("ELM327").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Response latency: 35 ms").assertIsDisplayed()
        composeRule.onNodeWithText("Distance:", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Average:", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Fuel used:", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Fuel level:", substring = true).assertIsDisplayed()
    }

    @Test
    fun navigationButtonTogglesNavigation() {
        var toggled = false
        composeRule.setContent {
            DashboardScreen(context = connectedContext, onToggleNav = { toggled = true })
        }

        composeRule.onNodeWithContentDescription("Show or hide navigation menu")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitUntil { toggled }
        assertTrue(toggled)
    }

    @Test
    fun metricContentIsNotNavigationToggle() {
        var toggled = false
        composeRule.setContent {
            DashboardScreen(context = connectedContext, onToggleNav = { toggled = true })
        }

        composeRule.onNodeWithText("88").assertHasNoClickAction()
        assertFalse(toggled)
    }

    @Test
    fun staleStatusIsDisplayed() {
        val staleContext = connectedContext.copy(connectionStatus = ConnectionStatus.STALE, speed = null)
        composeRule.setContent {
            DashboardScreen(context = staleContext, onToggleNav = {})
        }

        composeRule.onNodeWithContentDescription("Connection status: STALE").assertIsDisplayed()
        composeRule.onNodeWithText("DATA UNAVAILABLE", substring = true).assertIsDisplayed()
    }

    @Test
    fun compactLayoutKeepsDashboardMetricsVisible() {
        composeRule.setContent {
            DashboardScreen(
                context = connectedContext,
                onToggleNav = {},
                modifier = androidx.compose.ui.Modifier.size(240.dp, 320.dp)
            )
        }

        composeRule.onNodeWithText("88").assertIsDisplayed()
        composeRule.onNodeWithText("Distance:", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Fuel used:", substring = true).assertIsDisplayed()
    }

    @Test
    fun landscapeLayoutKeepsDashboardMetricsVisible() {
        composeRule.setContent {
            DashboardScreen(
                context = connectedContext,
                onToggleNav = {},
                modifier = androidx.compose.ui.Modifier.size(640.dp, 320.dp)
            )
        }

        composeRule.onNodeWithText("88").assertIsDisplayed()
        composeRule.onNodeWithText("Distance:", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Fuel used:", substring = true).assertIsDisplayed()
    }

    @Test
    fun largeFontScaleKeepsDashboardMetricsVisible() {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                DashboardScreen(context = connectedContext, onToggleNav = {})
            }
        }

        composeRule.onNodeWithText("88").assertIsDisplayed()
        composeRule.onNodeWithText("Average:", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Fuel level:", substring = true).assertIsDisplayed()
    }

    @Test
    fun offlineStatusIsDisplayed() {
        val offlineContext = connectedContext.copy(connectionStatus = ConnectionStatus.OFFLINE, speed = null)
        composeRule.setContent {
            DashboardScreen(context = offlineContext, onToggleNav = {})
        }

        composeRule.onNodeWithContentDescription(
            "Connection status: OFFLINE - RECONNECTING"
        ).assertIsDisplayed()
    }
}
