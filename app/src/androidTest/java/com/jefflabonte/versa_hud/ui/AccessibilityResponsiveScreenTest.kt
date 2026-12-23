package com.jefflabonte.versa_hud.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jefflabonte.versa_hud.DeviceUi
import com.jefflabonte.versa_hud.domain.model.TripData
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccessibilityResponsiveScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val device = DeviceUi(
        address = "AA:BB:CC:DD:EE:01",
        name = "OBD-II Reader"
    )

    private val trip = TripData(
        id = 1,
        distanceKm = 12.5,
        fuelConsumedLiters = 0.9,
        coolantTempCurrent = "90 °C"
    )

    @Test
    fun bluetoothControlsExposeAccessibleDescriptions() {
        composeRule.setContent {
            BluetoothScreen(
                pairedDevices = listOf(device),
                onDeviceSelected = {},
                onCancel = {},
                isConnecting = true
            )
        }
        composeRule.onNodeWithContentDescription(
            "Connect to OBD-II Reader at AA:BB:CC:DD:EE:01"
        ).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Connection in progress").assertIsDisplayed()
    }

    @Test
    fun settingsDeleteControlExposesAccessibleDescription() {
        composeRule.setContent {
            SettingsScreen(savedTrips = listOf(trip), onDeleteTrip = {})
        }
        composeRule.onNodeWithContentDescription("Delete trip").assertIsDisplayed()
    }

    @Test
    fun offlineControlsMeetMinimumTouchTarget() {
        composeRule.setContent {
            OfflineScreen(deviceName = "ELM327", onRetry = {}, onChooseDevice = {})
        }

        listOf("Retry", "Choose device").forEach { label ->
            val bounds = composeRule.onNodeWithText(label).getUnclippedBoundsInRoot()
            assertTrue("$label is shorter than 48dp", bounds.bottom - bounds.top >= 48.dp)
            assertTrue("$label is narrower than 48dp", bounds.right - bounds.left >= 48.dp)
        }
    }

    @Test
    fun bluetoothDeviceRowMeetsMinimumTouchTarget() {
        composeRule.setContent {
            BluetoothScreen(
                pairedDevices = listOf(device),
                onDeviceSelected = {},
                onCancel = {}
            )
        }
        val rowBounds = composeRule
            .onNodeWithContentDescription(
                "Connect to OBD-II Reader at AA:BB:CC:DD:EE:01"
            )
            .getUnclippedBoundsInRoot()
        assertTrue(rowBounds.bottom - rowBounds.top >= 48.dp)
        assertTrue(rowBounds.right - rowBounds.left >= 48.dp)
    }

    @Test
    fun compactLandscapeKeepsBluetoothScreenUsable() {
        composeRule.setContent {
            Box(Modifier.size(640.dp, 320.dp)) {
                BluetoothScreen(
                    pairedDevices = listOf(device),
                    onDeviceSelected = {},
                    onCancel = {}
                )
            }
        }
        composeRule.onNodeWithText("Select OBD-II Device").assertIsDisplayed()
        composeRule.onNodeWithText("OBD-II Reader").assertIsDisplayed()
    }

    @Test
    fun compactLandscapeKeepsInfoScreenUsable() {
        composeRule.setContent {
            Box(Modifier.size(640.dp, 320.dp)) {
                InfoScreen(tripData = trip, atzInfo = "ELM327 v1.5")
            }
        }
        composeRule.onNodeWithText("Average Speed", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun compactLandscapeKeepsSettingsScreenUsable() {
        composeRule.setContent {
            Box(Modifier.size(640.dp, 320.dp)) {
                SettingsScreen(savedTrips = listOf(trip), onDeleteTrip = {})
            }
        }
        composeRule.onNodeWithText("Saved Trips").assertIsDisplayed()
        composeRule.onNodeWithText("12.50 km").assertIsDisplayed()
    }

    @Test
    fun largeFontScaleKeepsInfoScreenReadable() {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                InfoScreen(tripData = trip, atzInfo = "ELM327 v1.5")
            }
        }
        composeRule.onNodeWithText("12.50 km", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Coolant Temperature", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun largeFontScaleKeepsBluetoothScreenReadable() {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                BluetoothScreen(
                    pairedDevices = listOf(device),
                    onDeviceSelected = {},
                    onCancel = {}
                )
            }
        }
        composeRule.onNodeWithText("OBD-II Reader").assertIsDisplayed()
    }

    @Test
    fun largeFontScaleKeepsSettingsScreenReadable() {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                SettingsScreen(savedTrips = listOf(trip), onDeleteTrip = {})
            }
        }
        composeRule.onNodeWithText("Saved Trips").assertIsDisplayed()
        composeRule.onNodeWithText("12.50 km").assertIsDisplayed()
    }
}
