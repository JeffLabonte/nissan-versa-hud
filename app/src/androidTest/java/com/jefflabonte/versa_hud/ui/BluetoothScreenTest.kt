package com.jefflabonte.versa_hud.ui

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jefflabonte.versa_hud.DeviceUi
import com.jefflabonte.versa_hud.ConnectionFailure
import com.jefflabonte.versa_hud.CollectionLoadStatus
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BluetoothScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val devices = listOf(
        DeviceUi(address = "AA:BB:CC:DD:EE:01", name = "OBD-II Reader"),
        DeviceUi(address = "AA:BB:CC:DD:EE:02", name = null)
    )

    @Test
    fun rendersAllPairedDevices() {
        composeRule.setContent {
            BluetoothScreen(pairedDevices = devices, onDeviceSelected = {}, onCancel = {})
        }

        composeRule.onNodeWithText("Select OBD-II Device").assertIsDisplayed()
        composeRule.onNodeWithText("OBD-II Reader").assertIsDisplayed()
        composeRule.onNodeWithText("Unknown Device").assertIsDisplayed()
        composeRule.onNodeWithText("AA:BB:CC:DD:EE:02").assertIsDisplayed()
    }

    @Test
    fun deviceSelectionInvokesCallback() {
        var selected: DeviceUi? = null
        composeRule.setContent {
            BluetoothScreen(
                pairedDevices = devices,
                onDeviceSelected = { selected = it },
                onCancel = {}
            )
        }

        composeRule.onNodeWithText("OBD-II Reader").performClick()
        composeRule.waitUntil { selected != null }
        assertEquals("AA:BB:CC:DD:EE:01", selected?.address)
    }

    @Test
    fun connectingStateDisablesRowsAndShowsCancel() {
        composeRule.setContent {
            BluetoothScreen(
                pairedDevices = devices,
                onDeviceSelected = {},
                onCancel = {},
                status = "Connecting to OBD-II Reader...",
                isConnecting = true
            )
        }

        composeRule.onNodeWithText("Stop Connection").assertIsDisplayed()
        composeRule.onNodeWithText("Connecting to OBD-II Reader...").assertIsDisplayed()

        composeRule.onAllNodesWithText("OBD-II Reader")[0].assertIsNotEnabled()
    }

    @Test
    fun connectingStateShowsLabeledProgressIndicator() {
        composeRule.setContent {
            BluetoothScreen(
                pairedDevices = devices,
                onDeviceSelected = {},
                onCancel = {},
                isConnecting = true
            )
        }

        composeRule.onNodeWithContentDescription("Connection in progress").assertIsDisplayed()
    }

    @Test
    fun connectionStatusUsesPoliteLiveRegion() {
        composeRule.setContent {
            BluetoothScreen(
                pairedDevices = devices,
                onDeviceSelected = {},
                onCancel = {},
                status = "Connecting to OBD-II Reader...",
                isConnecting = true
            )
        }

        composeRule
            .onNodeWithText("Connecting to OBD-II Reader...")
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.LiveRegion,
                    LiveRegionMode.Polite
                )
            )
    }

    @Test
    fun cancelConnectionInvokesCallback() {
        var cancelled = false
        composeRule.setContent {
            BluetoothScreen(
                pairedDevices = devices,
                onDeviceSelected = {},
                onCancel = { cancelled = true },
                status = "Connecting...",
                isConnecting = true
            )
        }

        composeRule.onNodeWithText("Stop Connection").performClick()
        composeRule.waitUntil { cancelled }
        assertEquals(true, cancelled)
    }

    @Test
    fun idleStateShowsNoCancelButton() {
        composeRule.setContent {
            BluetoothScreen(pairedDevices = devices, onDeviceSelected = {}, onCancel = {})
        }

        composeRule.onAllNodesWithText("Stop Connection").assertCountEquals(0)
    }

    @Test
    fun failedConnectionShowsContextRetryAndRefreshActions() {
        var retried = false
        var refreshed = false
        composeRule.setContent {
            BluetoothScreen(
                pairedDevices = devices,
                onDeviceSelected = {},
                onCancel = {},
                onRetry = { retried = true },
                onRefreshDevices = { refreshed = true },
                connectionFailure = ConnectionFailure.TIMEOUT
            )
        }

        composeRule.onNodeWithText("The adapter did not respond in time. Check that it is powered on and try again.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Retry").performClick()
        composeRule.onNodeWithText("Refresh devices").performClick()
        composeRule.waitUntil { retried && refreshed }
    }

    @Test
    fun disabledBluetoothShowsSettingsActionAndGuidance() {
        var openedSettings = false
        composeRule.setContent {
            BluetoothScreen(
                pairedDevices = emptyList(),
                onDeviceSelected = {},
                onCancel = {},
                onOpenBluetoothSettings = { openedSettings = true },
                isBluetoothEnabled = false
            )
        }

        composeRule.onNodeWithText("Bluetooth is turned off. Enable it to select an OBD-II device.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Open Bluetooth settings").performClick()
        composeRule.waitUntil { openedSettings }
    }

    @Test
    fun emptyDevicesShowsPairingGuidanceSettingsAndRefreshActions() {
        var openedSettings = false
        var refreshed = false
        composeRule.setContent {
            BluetoothScreen(
                pairedDevices = emptyList(),
                onDeviceSelected = {},
                onCancel = {},
                onOpenBluetoothSettings = { openedSettings = true },
                onRefreshDevices = { refreshed = true }
            )
        }

        composeRule.onNodeWithText(
            "Pair your OBD-II adapter in Bluetooth settings, then return here and refresh the device list."
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Open Bluetooth settings").performClick()
        composeRule.onNodeWithText("Refresh devices").performClick()
        composeRule.waitUntil { openedSettings && refreshed }
    }

    @Test
    fun loadingDevicesShowsProgressInsteadOfEmptyState() {
        composeRule.setContent {
            BluetoothScreen(
                pairedDevices = emptyList(),
                onDeviceSelected = {},
                onCancel = {},
                pairedDevicesLoadStatus = CollectionLoadStatus.LOADING
            )
        }

        composeRule.onNodeWithText("Loading paired devices…").assertIsDisplayed()
        composeRule.onAllNodesWithText("No paired OBD-II devices found.").assertCountEquals(0)
    }

    @Test
    fun failedDeviceLoadOffersRetry() {
        var retried = false
        composeRule.setContent {
            BluetoothScreen(
                pairedDevices = emptyList(),
                onDeviceSelected = {},
                onCancel = {},
                onRefreshDevices = { retried = true },
                pairedDevicesLoadStatus = CollectionLoadStatus.ERROR
            )
        }

        composeRule.onNodeWithText("Paired devices could not be loaded.").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").performClick()
        composeRule.waitUntil { retried }
    }
}
