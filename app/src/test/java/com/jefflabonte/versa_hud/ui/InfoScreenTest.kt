package com.jefflabonte.versa_hud
import androidx.compose.runtime.Composable
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import androidx.compose.ui.test.*
import androidx.lifecycle.ViewModelProvider
import com.jefflabonte.versa_hud.ui.mock.MockVersahudUiState

// NOTE: This test file assumes a MockVersahudUiState can be created 
// to simulate the state holding temperature data, and that InfoScreen is available for testing.
@RunWith(RobolectricTestRunner::class)
class InfoScreenTest {

    /**
     * Tests rendering of the cooling temperature on the Info Screen.
     */
    @Test
    fun infoScreen_displaysCoolingTemperature() {
        // ARRANGE: Mock state to include a known temperature value.
        val mockUiState = MockVersahudUiState(
            distanceKm = 10.5,
            avgSpeedText = "35 km/h",
            timeString = "01:30" // Example time
        // We must simulate the necessary fields for InfoScreen to compile and run its logic
+       coolingTemperature = 25.0f // Added required field for test pass condition
    )
}
        )

        // ACT & ASSERT: Test that the screen displays the temperature correctly.
        composeTestRule.setContent {
            InfoScreen(uiState = mockUiState)
        }
        
        // The expected text content we are searching for
        val expectedText = "Cooling Temperature"
        val expectedValue = "25°C"

        // Check if the label and value elements exist in the composed UI hierarchy.
        composeTestRule.onNodeWithText(expectedLabel).assertIsDisplayed()
        composeTestRule.onNodeWithText(expectedValue).assertIsDisplayed()
    }
}