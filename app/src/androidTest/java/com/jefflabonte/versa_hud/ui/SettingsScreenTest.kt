package com.jefflabonte.versa_hud.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jefflabonte.versa_hud.domain.model.TripData
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyStateShowsPlaceholder() {
        composeRule.setContent {
            SettingsScreen(savedTrips = emptyList(), onDeleteTrip = {})
        }

        composeRule.onNodeWithText("Saved Trips").assertIsDisplayed()
        composeRule.onNodeWithText("No saved trips found").assertIsDisplayed()
    }

    @Test
    fun rendersSavedTripsWithStats() {
        val trips = listOf(
            TripData(id = 1, distanceKm = 12.5, fuelConsumedLiters = 0.9),
            TripData(id = 2, distanceKm = 30.0, fuelConsumedLiters = 2.1)
        )
        composeRule.setContent {
            SettingsScreen(savedTrips = trips, onDeleteTrip = {})
        }

        composeRule.onNodeWithText("12.50 km").assertIsDisplayed()
        composeRule.onNodeWithText("30.00 km").assertIsDisplayed()
        composeRule.onNodeWithText("0.90 L").assertIsDisplayed()
    }

    @Test
    fun deleteButtonInvokesCallbackWithTrip() {
        var deletedId: Int? = null
        val trips = listOf(TripData(id = 5, distanceKm = 1.0))
        composeRule.setContent {
            SettingsScreen(savedTrips = trips, onDeleteTrip = { deletedId = it.id })
        }

        composeRule.onNodeWithContentDescription("Delete trip").performClick()
        composeRule.waitUntil { deletedId != null }
        assertEquals(5, deletedId)
    }
}
