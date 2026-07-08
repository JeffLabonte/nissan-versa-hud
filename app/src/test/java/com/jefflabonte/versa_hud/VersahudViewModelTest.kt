package com.jefflabonte.versa_hud

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.*

/**
 * Unit tests for VersahudViewModel focusing on state machine transitions
 * and correct use of the canonical TripData model.
 */
class VersahudViewModelTest {

    // Mock dependencies
    private lateinit var mockObdManager: ObdManager
    private lateinit var mockSettingsRepository: SettingsRepository
    private var mockBluetoothAdapter: BluetoothAdapter? = null
    
    // Test scope and ViewModel instance
    private lateinit var testScope: CoroutineScope
    private lateinit var viewModel: VersahudViewModel

    @Before
    fun setup() {
        // Initialize mocks
        mockObdManager = mock(ObdManager::class.java)
        mockSettingsRepository = mock(SettingsRepository::class.java)
        mockBluetoothAdapter = mock(BluetoothAdapter::class.java)
        
        // Setup CoroutineScope for testing
        testScope = TestCoroutineScope() 

        // Initialize ViewModel with mocks and test scope
        viewModel = VersahudViewModel(
            obdManager = mockObdManager,
            settingsRepository = mockSettingsRepository,
            bluetoothAdapter = mockBluetoothAdapter,
            startLoopScope = testScope
        )
    }

    @Test
    fun `test ViewModel initialization state`() = runTest {
        // Assert initial state
        val initialState = viewModel.uiState.value
        assertEquals(AppDestinations.CONNECT, initialState.currentDestination)
        assertFalse(initialState.tripData.isInitialized)
        assertEquals(0.0, initialState.accumulatedDistanceKm, 0.001)
    }

    @Test
    fun `test successful device connection and initial state setup`() = runTest {
        // Arrange
        val mockDevice = mock(BluetoothDevice::class.java)
        `when`(mockObdManager.connect(any())).thenReturn(Result.success(Unit))
        `when`(mockObdManager.getAtzInfo()).thenReturn("Connected")
        `when`(mockObdManager.getCoolantTemperature()).thenReturn("78C")
        `when`(mockObdManager.getFuelLevel()).thenReturn(0.75f)

        // Act
        viewModel.connectToDevice(mockDevice)

        // Assert - Check if state was updated correctly with canonical TripData model
        val state = viewModel.uiState.value
        assertTrue(state.isConnected)
        assertEquals("DASHBOARD", state.currentDestination.name)
        assertEquals("Connected", state.atzInfo)
        assertEquals(0.75f, state.tripData.fuelLevelStart, 0.001)
        assertNotNull(state.tripData.lastKnownTimestamp)
    }

    @Test
    fun `test starting trip transitions to DASHBOARD and initializes TripData`() = runTest {
        // Arrange: Set up initial connected state (like after connectToDevice)
        val initialMetrics = ObdMetrics(speed = 10, fuelRate = "2.5", coolantTemperature = "80C", rpm = 3000, fuelLevel = 0.6f)
        // Mock the flow to emit metrics
        whenever(mockObdManager.metricsFlow).thenReturn(MutableStateFlow(initialMetrics))

        // Set initial state manually (simulating connection)
        viewModel.connectToDevice(mock(BluetoothDevice::class.java))

        // Act: Simulate the transition logic (which runs automatically via flow collection in init block)
        // We need to force the update by triggering calculateState logic with a running metric.
        // Since the flow is set up, we just wait for the next emission cycle in a real test scenario.
        // For testing purposes, we manually trigger the state calculation sequence:

        val now = System.currentTimeMillis()
        viewModel["calculateState"](initialMetrics, now) // Reflection trick for private method access

        // Assert - Check if trip started correctly
        val state = viewModel.uiState.value
        assertEquals(AppDestinations.DASHBOARD, state.currentDestination)
        assertTrue(state.tripData.isInitialized)
        assertEquals(0.6f, state.tripData.fuelLevelStart, 0.001)
        // Check that the first metrics were used to set up temp data correctly
        assertEquals("80C", state.coolantTemp)
    }

            // Mock state with initial trip data (simulating pre-existing running state)
            viewModel["uiState"] = MutableStateFlow(VersahudUiState(tripData = runningTripData))
        }

        @Test
        fun `test updating metrics advances TripData distance, fuel AND coolant temp`() = runTest {
            val startDistance = 100.0
            var initialTripData = TripData(distanceKm = startDistance, fuelConsumedLiters = 5.0, coolTStartC = "78C", isInitialized = true)
            // Initialize ViewModel state with a running trip data containing start temp and distance
            viewModel["uiState"] = MutableStateFlow(VersahudUiState(tripData = initialTripData))

            val metrics1 = ObdMetrics(speed = 50, fuelRate = "3.0", coolantTemperature = "82C", rpm = 3500, fuelLevel = 0.5f)
            // Simulate calculation for the first interval (e.g., 1 hour) - Temp change
            val now1 = System.currentTimeMillis()
            viewModel["invokeCalculateState"](metrics1, now1)

            var state1 = viewModel.uiState.value
            assertEquals(initialDistance + 50 * 1.0, state1.tripData.distanceKm, 1.0); // Expected distance increase (50km at 1 hr)
            // Verify that the coolant temperature was updated correctly for continuous monitoring
            assertEquals("82C", state1.coolantTemp);
            assertEquals(metrics1.coolantTemperature, state1.tripData.coolantTempCurrent);

            // Simulate second interval: lower speed, more time elapsed - Temp change
            val metrics2 = ObdMetrics(speed = 20, fuelRate = "1.0", coolantTemperature = "85C", rpm = 3000, fuelLevel = 0.4f) // Changed temp to 85C
            val now2 = now1 + (1 * 3600 * 1000L); // Simulate 1 hour passing again

            viewModel["invokeCalculateState"](metrics2, now2)

            // Assert - Check cumulative update and new temperature
            var state2 = viewModel.uiState.value
            assertTrue(state2.tripData.distanceKm > initialDistance + 50 * 1.0); // Distance should increase further
            assertEquals("85C", state2.coolantTemp); // Verify ViewModel UI State reflects the latest temp
            assertEquals("85C", state2.tripData.coolantTempCurrent); // Verify TripData correctly captures the new temp
        }

        @Test
        fun `test ending trip transitions to SUMMARY and finalizes TripData with current Coolant Temp`() = runTest {
            // Arrange: Set up state representing a running trip (pre-stop)
            val runningTripData = TripData(distanceKm = 350.5, fuelConsumedLiters = 25.0, coolantTempCurrent = "82C", isInitialized = true)
            viewModel["uiState"] = MutableStateFlow(VersahudUiState(tripData = runningTripData))

            // Act: Simulate transition to SUMMARY state (i.e., car stops). Use metrics with the final known temp.
            val metricsAtEnd = ObdMetrics(speed = 5, fuelRate = "0.1", coolantTemperature = "79C", rpm = 500, fuelLevel = 0.2f)

            // Manually trigger state calculation simulating the transition logic path when car turns off
            val now = System.currentTimeMillis()
            viewModel["invokeCalculateState"](metricsAtEnd, now)


            // Assert - Check final state
            val state = viewModel.uiState.value
            assertEquals(AppDestinations.SUMMARY, state.currentDestination)
            assertTrue(state.tripData.fuelLevelCurrent != null)

            // Verify that the TripData was finalized using the metrics available at stop time
            assertEquals("79C", state.coolantTemp); // Should reflect the last known temp from OBD flow
            assertEquals("79C", state.tripData.coolantTempCurrent); // The final trip data should capture this temperature
        }
    // Simplified utility wrappers for private method invocation needed in the test methods above:
    private fun <T> VersahudViewModel.setUiState(state: MutableStateFlow<VersahudUiState>) {
        val field = this::class.java.getDeclaredField("uiState")
        field.isAccessible = true
        field.set(this, state)
    }

    private fun <T> VersahudViewModel.invokeCalculateState(metrics: ObdMetrics, now: Long): Unit {
        this.invokePrivateMethod("calculateState", metrics, now)
    }
    }


    /**
     * Utility function to access private method for testing purposes.
     * NOTE: In a real project, we would use dependency injection or specific test methods.
     */
    private fun <T> VersahudViewModel.getPrivateMethod(name: String): (vararg args: Any?) -> T {
        val method = this::class.java.getDeclaredMethod(name, *Array(args?.size ?: 0) {
            if (args == null) Any::class.java else args!!::class.java
        }.toTypedArray())
        method.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        return method as (vararg Any?) -> T
    }

    private fun <T> VersahudViewModel.setPrivateField(field: String, value: T) {
        val fieldObj = this::class.java.getDeclaredField(field)
        fieldObj.isAccessible = true
        try {
            fieldObj.set(this, value)
        } catch (e: NoSuchFieldException) {
            println("Warning: Could not find private field '$field'")
        }
    }

    private fun <T> VersahudViewModel.invokePrivateMethod(methodName: String, vararg args: Any?): T {
         val method = this::class.java.getDeclaredMethod(methodName, *Array(args?.size ?: 0) {
            if (args == null) Any::class.java else args!!::class.java
        }.toTypedArray())
        method.isAccessible = true
        return method.invoke(this, *args) as T
    }

    // Overloading to simplify private method calls in the test functions
    private var <T> VersahudViewModel.uiState: MutableStateFlow<VersahudUiState>
        get() = this::class.java.getDeclaredField("uiState").apply { isAccessible = true }.get(this) as MutableStateFlow<VersahudUiState>

    private fun <T> VersahudViewModel.invokeMethod(methodName: String, vararg args: Any?): T {
        return this::class.java.getDeclaredMethod(methodName, *Array(args?.size ?: 0) {
            if (args == null) Any::class.java else args!!::class.java
        }.toTypedArray()).apply { isAccessible = true }.invoke(this, *args) as T
    }

    // Simplified utility wrappers for private method invocation needed in the test methods above:
    private fun <T> VersahudViewModel.setUiState(state: MutableStateFlow<VersahudUiState>) {
         val field = this::class.java.getDeclaredField("uiState")
         field.isAccessible = true
         field.set(this, state)
    }

    private fun <T> VersahudViewModel.invokeCalculateState(metrics: ObdMetrics, now: Long): Unit {
        this.invokePrivateMethod("calculateState", metrics, now)
    }

}