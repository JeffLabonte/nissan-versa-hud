package com.jefflabonte.versa_hud.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jefflabonte.versa_hud.domain.model.TripData
import com.jefflabonte.versa_hud.CollectionLoadStatus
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
        composeRule.onNodeWithText(
            "Completed drives are saved automatically. Return to monitoring to start a drive."
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Return to monitoring").assertIsDisplayed()
        composeRule.onNodeWithText("Capacity (litres)").assertIsDisplayed()
    }

    @Test
    fun emptyStateReturnToMonitoringInvokesCallback() {
        var returnedToMonitoring = false
        composeRule.setContent {
            SettingsScreen(
                savedTrips = emptyList(),
                onDeleteTrip = {},
                onReturnToMonitoring = { returnedToMonitoring = true }
            )
        }

        composeRule.onNodeWithText("Return to monitoring").performClick()

        assertEquals(true, returnedToMonitoring)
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
    fun deleteButtonShowsConfirmationAndCancelKeepsTrip() {
        var deletedId: Int? = null
        val trips = listOf(TripData(id = 5, distanceKm = 1.0))
        composeRule.setContent {
            SettingsScreen(savedTrips = trips, onDeleteTrip = { deletedId = it.id })
        }

        composeRule.onNodeWithContentDescription("Delete trip").performClick()
        composeRule.onNodeWithText("Delete saved trip?").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.onNodeWithText("1.00 km").assertIsDisplayed()
        assertEquals(null, deletedId)
    }

    @Test
    fun confirmingDeletionInvokesCallbackAndShowsFeedback() {
        var deletedId: Int? = null
        val trips = listOf(TripData(id = 5, distanceKm = 1.0))
        composeRule.setContent {
            SettingsScreen(savedTrips = trips, onDeleteTrip = { deletedId = it.id })
        }

        composeRule.onNodeWithContentDescription("Delete trip").performClick()
        composeRule.onNodeWithText("Delete trip").performClick()
        assertEquals(5, deletedId)
        composeRule.onNodeWithText("Trip deleted.").assertIsDisplayed()
    }

    @Test
    fun capacitySavesOnlyAfterImeAction() {
        val savedValues = mutableListOf<Double?>()
        composeRule.setContent {
            SettingsScreen(
                savedTrips = emptyList(),
                onDeleteTrip = {},
                onFuelTankCapacityChanged = { savedValues += it }
            )
        }

        val field = composeRule.onNode(hasSetTextAction())
        field.performTextInput("42")
        assertEquals(emptyList<Double?>(), savedValues)

        field.performImeAction()
        assertEquals(listOf(42.0), savedValues)
        composeRule.onNodeWithText("Fuel tank capacity saved.").assertIsDisplayed()
    }

    @Test
    fun invalidCapacityRetainsInputAndShowsFeedbackWithoutSaving() {
        val savedValues = mutableListOf<Double?>()
        composeRule.setContent {
            SettingsScreen(
                savedTrips = emptyList(),
                onDeleteTrip = {},
                onFuelTankCapacityChanged = { savedValues += it }
            )
        }

        val field = composeRule.onNode(hasSetTextAction())
        field.performTextInput("not-a-number")
        field.performImeAction()

        field.assertTextContains("not-a-number")
        composeRule.onNodeWithText(
            "Fuel tank capacity was not saved. Enter a positive capacity or leave blank."
        ).assertIsDisplayed()
        assertEquals(emptyList<Double?>(), savedValues)
    }

    @Test
    fun capacitySavesOnlyOnceWhenImeDoneAlsoClearsFocus() {
        val savedValues = mutableListOf<Double?>()
        composeRule.setContent {
            SettingsScreen(
                savedTrips = emptyList(),
                onDeleteTrip = {},
                onFuelTankCapacityChanged = { savedValues += it }
            )
        }

        val field = composeRule.onNode(hasSetTextAction())
        field.performTextInput("42")
        field.performImeAction()

        assertEquals(listOf(42.0), savedValues)
    }

    @Test
    fun blankCapacityRemovesSavedValue() {
        val savedValues = mutableListOf<Double?>()
        composeRule.setContent {
            SettingsScreen(
                savedTrips = emptyList(),
                onDeleteTrip = {},
                fuelTankCapacityLiters = 42.0,
                onFuelTankCapacityChanged = { savedValues += it }
            )
        }

        val field = composeRule.onNode(hasSetTextAction())
        field.performTextClearance()
        field.performImeAction()

        assertEquals(listOf(null), savedValues)
    }

    @Test
    fun loadingHistoryShowsProgressInsteadOfEmptyState() {
        composeRule.setContent {
            SettingsScreen(
                savedTrips = emptyList(),
                onDeleteTrip = {},
                savedTripsLoadStatus = CollectionLoadStatus.LOADING
            )
        }

        composeRule.onNodeWithText("Loading saved trips…").assertIsDisplayed()
        composeRule.onAllNodesWithText("No saved trips found").assertCountEquals(0)
    }

    @Test
    fun failedHistoryLoadOffersRetry() {
        var retried = false
        composeRule.setContent {
            SettingsScreen(
                savedTrips = emptyList(),
                onDeleteTrip = {},
                savedTripsLoadStatus = CollectionLoadStatus.ERROR,
                onRetrySavedTrips = { retried = true }
            )
        }

        composeRule.onNodeWithText("Saved trips could not be loaded.").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").performClick()
        composeRule.waitUntil { retried }
    }
}
