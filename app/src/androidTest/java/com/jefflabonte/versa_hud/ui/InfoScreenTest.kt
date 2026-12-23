package com.jefflabonte.versa_hud.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jefflabonte.versa_hud.domain.model.TripData
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InfoScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersTripMetrics() {
        val trip = TripData(
            isInitialized = true,
            distanceKm = 42.5,
            fuelConsumedLiters = 2.85,
            coolantTempStartC = "60 °C",
            coolantTempCurrent = "90 °C",
            fuelLevelCurrent = 75f,
            startTimeMillis = 0L,
            lastKnownTimestamp = 3_600_000L // 1 hour
        )
        composeRule.setContent {
            InfoScreen(tripData = trip, atzInfo = "ELM327 v1.5")
        }

        composeRule.onNodeWithText("42.50 km").assertIsDisplayed()
        composeRule.onNodeWithText("Average Speed", useUnmergedTree = true)
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Driving Time", useUnmergedTree = true)
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Fuel Consumed", useUnmergedTree = true)
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Coolant Temperature", useUnmergedTree = true)
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("ATZ Status", useUnmergedTree = true)
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun rendersPlaceholdersWhenNoTripData() {
        composeRule.setContent {
            InfoScreen(tripData = TripData(), atzInfo = "Not Connected")
        }

        composeRule.onNodeWithText("0.00 km").assertIsDisplayed()
        composeRule.onAllNodesWithText("--", useUnmergedTree = true).assertCountEquals(3)
        composeRule.onNodeWithText("Not Connected").assertIsDisplayed()
    }
}
