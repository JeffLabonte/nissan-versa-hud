package com.jefflabonte.versa_hud.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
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
        composeRule.onNodeWithText("100.0 km/h").assertIsDisplayed()
        composeRule.onNodeWithText("01:00:00").assertIsDisplayed()
        composeRule.onNodeWithText("2.850 L").assertIsDisplayed()
        composeRule.onNodeWithText("90 °C").assertIsDisplayed()
        composeRule.onNodeWithText("ELM327 v1.5").assertIsDisplayed()
    }

    @Test
    fun rendersPlaceholdersWhenNoTripData() {
        composeRule.setContent {
            InfoScreen(tripData = TripData(), atzInfo = "Not Connected")
        }

        composeRule.onNodeWithText("0.00 km").assertIsDisplayed()
        composeRule.onNodeWithText("--").assertIsDisplayed()
        composeRule.onNodeWithText("Not Connected").assertIsDisplayed()
    }
}
