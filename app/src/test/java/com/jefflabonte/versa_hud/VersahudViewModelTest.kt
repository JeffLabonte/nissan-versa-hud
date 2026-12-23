package com.jefflabonte.versa_hud

import android.bluetooth.BluetoothDevice
import app.cash.turbine.test
import com.jefflabonte.versa_hud.domain.model.ObdMetrics
import com.jefflabonte.versa_hud.domain.model.TripData
import com.jefflabonte.versa_hud.domain.repository.TripRepository
import com.jefflabonte.versa_hud.domain.repository.SettingsRepository
import com.jefflabonte.versa_hud.domain.system.BluetoothDeviceSource
import com.jefflabonte.versa_hud.domain.system.TimeProvider
import com.jefflabonte.versa_hud.domain.usecase.CalculateTripStatsUseCase
import com.jefflabonte.versa_hud.domain.usecase.GetObdMetricsUseCase
import com.jefflabonte.versa_hud.domain.usecase.ManageConnectionUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.slot
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import com.jefflabonte.versa_hud.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.net.SocketTimeoutException
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VersahudViewModelTest {

    private val getObdMetricsUseCase: GetObdMetricsUseCase = mockk(relaxed = true)
    private val manageConnectionUseCase: ManageConnectionUseCase = mockk(relaxed = true)
    private val tripRepository: TripRepository = mockk(relaxed = true)
    private val settingsRepository: SettingsRepository = mockk(relaxed = true)
    private val bluetoothDeviceSource: BluetoothDeviceSource = mockk(relaxed = true)

    // The trip state machine is pure logic: use the real implementation so
    // scenario tests exercise realistic trip lifecycle behavior.
    private val calculateTripStatsUseCase = CalculateTripStatsUseCase()

    private lateinit var metricsFlow: MutableStateFlow<ObdMetrics?>
    private lateinit var capacityFlow: MutableStateFlow<Double?>
    private lateinit var viewModel: VersahudViewModel
    private val testDispatcher = StandardTestDispatcher()
    private var testNowMillis = 0L
    private val timeProvider = TimeProvider { testNowMillis }

    private val testDevice: BluetoothDevice = mockk {
        every { address } returns "AA:BB:CC:DD:EE:FF"
    }

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        testNowMillis = System.currentTimeMillis()
        metricsFlow = MutableStateFlow(null)
        capacityFlow = MutableStateFlow(null)
        every { tripRepository.getAllTrips() } returns flowOf(emptyList())
        every { getObdMetricsUseCase() } returns metricsFlow
        every { settingsRepository.fuelTankCapacityLiters } returns capacityFlow
        every { bluetoothDeviceSource.displayName(any()) } returns "Mock OBD"
        every { bluetoothDeviceSource.isEnabled() } returns true
        every { bluetoothDeviceSource.pairedDevices() } returns emptyList()
        every { testDevice.name } returns "Mock OBD"

        viewModel = createViewModel()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): VersahudViewModel = VersahudViewModel(
        getObdMetricsUseCase,
        manageConnectionUseCase,
        settingsRepository,
        calculateTripStatsUseCase,
        tripRepository,
        bluetoothDeviceSource,
        timeProvider,
        testDispatcher as CoroutineDispatcher
    )

    @Test
    fun `initial state is CONNECT tab and disconnected`() = runTest(testDispatcher) {
        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(AppDestinations.CONNECT, state.currentDestination)
            assertEquals(ConnectionStatus.DISCONNECTED, state.connectionStatus)
            assertNull(state.currentSpeed)
            assertTrue(state.showNav)
            assertFalse(state.isStartupReady)
        }
    }

    @Test
    fun `denied permissions complete startup without waiting for device refresh`() =
        runTest(testDispatcher) {
            viewModel.onPermissionsResult(false)
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.permissionsChecked)
            assertTrue(viewModel.uiState.value.isStartupReady)
        }

    @Test
    fun `startup waits for initial paired device refresh after permissions`() =
        runTest(testDispatcher) {
            viewModel.onPermissionsResult(true)
            assertFalse(viewModel.uiState.value.isStartupReady)
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.isStartupReady)
            assertEquals(CollectionLoadStatus.LOADED, viewModel.uiState.value.pairedDevicesLoadStatus)

            viewModel.refreshPairedDevices()
            assertTrue(viewModel.uiState.value.isStartupReady)
        }

    @Test
    fun `loads and persists fuel tank capacity setting`() = runTest(testDispatcher) {
        capacityFlow.value = 42.0
        advanceUntilIdle()

        assertEquals(42.0, viewModel.uiState.value.fuelTankCapacityLiters)

        viewModel.setFuelTankCapacityLiters(45.0)
        advanceUntilIdle()

        coVerify { settingsRepository.saveFuelTankCapacityLiters(45.0) }
    }

    @Test
    fun `savedTrips is fed from repository`() = runTest(testDispatcher) {
        every { tripRepository.getAllTrips() } returns flowOf(listOf(TripData(id = 7, distanceKm = 3.0)))
        val vm = createViewModel()
        vm.savedTrips.test {
            assertEquals(0, awaitItem().size) // stateIn's initial value
            assertEquals(1, awaitItem().size) // repository emission
        }
    }

    @Test
    fun `paired device load exposes error and retry reloads devices`() = runTest(testDispatcher) {
        every { bluetoothDeviceSource.pairedDevices() } throws IllegalStateException("discovery failed")
        viewModel.onPermissionsResult(true)
        advanceUntilIdle()

        assertEquals(CollectionLoadStatus.ERROR, viewModel.uiState.value.pairedDevicesLoadStatus)

        every { bluetoothDeviceSource.pairedDevices() } returns listOf(testDevice)
        viewModel.refreshPairedDevices()
        advanceUntilIdle()

        assertEquals(CollectionLoadStatus.LOADED, viewModel.uiState.value.pairedDevicesLoadStatus)
        assertEquals("AA:BB:CC:DD:EE:FF", viewModel.uiState.value.pairedDevices.first().address)
    }

    @Test
    fun `saved trip load exposes error and retry reloads history`() = runTest(testDispatcher) {
        every { tripRepository.getAllTrips() } returns flow {
            throw IllegalStateException("history failed")
        }
        val vm = createViewModel()
        vm.savedTripsState.test {
            assertEquals(CollectionLoadStatus.LOADING, awaitItem().status)
            advanceUntilIdle()
            assertEquals(CollectionLoadStatus.ERROR, awaitItem().status)

            every { tripRepository.getAllTrips() } returns flowOf(
                listOf(TripData(id = 8, distanceKm = 4.0))
            )
            vm.refreshSavedTrips()
            advanceUntilIdle()

            val loaded = awaitItem()
            assertEquals(CollectionLoadStatus.LOADING, loaded.status)
            assertEquals(CollectionLoadStatus.LOADED, awaitItem().status)
            assertEquals(8, vm.savedTripsState.value.items.single().id)
        }
    }

    @Test
    fun `successful connect becomes CONNECTED on dashboard and starts monitoring`() =
        runTest(testDispatcher) {
            coEvery { manageConnectionUseCase.connect(testDevice) } returns Result.success("ATZ OK")

            viewModel.connectToDevice(testDevice)
            advanceUntilIdle()

            viewModel.uiState.test {
                val state = awaitItem()
                assertEquals(ConnectionStatus.CONNECTED, state.connectionStatus)
                assertEquals(AppDestinations.DASHBOARD, state.currentDestination)
                assertEquals("Mock OBD", state.connectedDeviceName)
            }
            verify { getObdMetricsUseCase.startMonitoring() }
        }

    @Test
    fun `failed connect reports DISCONNECTED with safe timeout context`() = runTest(testDispatcher) {
        coEvery { manageConnectionUseCase.connect(testDevice) } returns Result.failure(SocketTimeoutException())

        viewModel.connectToDevice(testDevice)
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(ConnectionStatus.DISCONNECTED, state.connectionStatus)
            assertEquals(ConnectionFailure.TIMEOUT, state.connectionFailure)
            assertEquals("Not Connected", state.atzInfo)
        }
        verify(exactly = 0) { getObdMetricsUseCase.startMonitoring() }
    }

    @Test
    fun `retry reconnects the last selected device`() = runTest(testDispatcher) {
        coEvery { manageConnectionUseCase.connect(testDevice) } returnsMany listOf(
            Result.failure(SocketTimeoutException()),
            Result.success("OK")
        )

        viewModel.connectToDevice(testDevice)
        advanceUntilIdle()
        viewModel.retryConnection()
        advanceUntilIdle()

        coVerify(exactly = 2) { manageConnectionUseCase.connect(testDevice) }
        assertEquals(ConnectionStatus.CONNECTED, viewModel.uiState.value.connectionStatus)
        assertNull(viewModel.uiState.value.connectionFailure)
    }

    @Test
    fun `unresolvable device reports pairing failure`() = runTest(testDispatcher) {
        every { bluetoothDeviceSource.getRemoteDevice("missing") } returns null

        viewModel.connectToDeviceUi(DeviceUi(address = "missing", name = "Missing adapter"))
        advanceUntilIdle()

        assertEquals(ConnectionFailure.PAIRING, viewModel.uiState.value.connectionFailure)
    }

    @Test
    fun `retry after pairing failure resolves and connects the attempted device`() =
        runTest(testDispatcher) {
            every { bluetoothDeviceSource.getRemoteDevice("missing") } returnsMany listOf(null, testDevice)
            coEvery { manageConnectionUseCase.connect(testDevice) } returns Result.success("OK")

            viewModel.connectToDeviceUi(DeviceUi(address = "missing", name = "Missing adapter"))
            advanceUntilIdle()
            viewModel.retryConnection()
            advanceUntilIdle()

            coVerify(exactly = 1) { manageConnectionUseCase.connect(testDevice) }
            assertEquals(ConnectionStatus.CONNECTED, viewModel.uiState.value.connectionStatus)
            assertNull(viewModel.uiState.value.connectionFailure)
        }

    @Test
    fun `retry without a prior device reports a safe failure`() = runTest(testDispatcher) {
        viewModel.retryConnection()
        advanceUntilIdle()

        coVerify(exactly = 0) { manageConnectionUseCase.connect(any()) }
        assertEquals(ConnectionFailure.UNKNOWN, viewModel.uiState.value.connectionFailure)
    }

    @Test
    fun `unresolvable selection cancels an active connection attempt`() =
        runTest(testDispatcher) {
            var cancelled = false
            coEvery { manageConnectionUseCase.connect(testDevice) } coAnswers {
                try {
                    awaitCancellation()
                } finally {
                    cancelled = true
                }
            }
            every { bluetoothDeviceSource.getRemoteDevice("missing") } returns null

            viewModel.connectToDevice(testDevice)
            advanceUntilIdle()
            viewModel.connectToDeviceUi(DeviceUi(address = "missing", name = "Missing adapter"))
            advanceUntilIdle()

            assertTrue(cancelled)
            assertEquals(ConnectionFailure.PAIRING, viewModel.uiState.value.connectionFailure)
        }

    @Test
    fun `incoming metrics update speed and become CONNECTED`() = runTest(testDispatcher) {
        coEvery { manageConnectionUseCase.isConnected() } returns true
        metricsFlow.value = ObdMetrics(speed = 87, rpm = 2500, communicationDelayMs = 42L)
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(87, state.currentSpeed)
            assertEquals(ConnectionStatus.CONNECTED, state.connectionStatus)
            assertEquals(42L, state.obdProtocolLatencyMs)
        }
    }

    @Test
    fun `engine turning on starts a trip`() = runTest(testDispatcher) {
        coEvery { manageConnectionUseCase.isConnected() } returns true
        metricsFlow.value = ObdMetrics(rpm = 1000, speed = 0, fuelLevel = 50f)
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.tripData.isInitialized)
            assertEquals(AppDestinations.DASHBOARD, state.currentDestination)
            assertTrue(state.isCarOn)
        }
    }

    @Test
    fun `engine turning off ends trip, navigates to summary and saves once`() =
        runTest(testDispatcher) {
            coEvery { manageConnectionUseCase.isConnected() } returns true
            metricsFlow.value = ObdMetrics(rpm = 1000, speed = 0, fuelLevel = 50f)
            advanceUntilIdle()

            // Drive for a bit: 1s at 3600 km/h = 1 km.
            testNowMillis += 1000
            metricsFlow.value = ObdMetrics(rpm = 2000, speed = 3600, fuelRate = 10.0)
            advanceUntilIdle()

            testNowMillis += 1000
            metricsFlow.value = ObdMetrics(rpm = 0, speed = 0)
            advanceUntilIdle()

            viewModel.uiState.test {
                val state = awaitItem()
                assertEquals(AppDestinations.SUMMARY, state.currentDestination)
                assertTrue(state.showNav)
                assertNotNull(state.tripData.endTimeMillis)
                assertTrue(state.tripData.distanceKm > 0.0)
            }
            coVerify(exactly = 1) { tripRepository.insertTrip(any()) }
        }

    @Test
    fun `engine-off persistence uses finalized trip state`() = runTest(testDispatcher) {
        val savedTrip = slot<TripData>()
        coEvery { manageConnectionUseCase.isConnected() } returns true

        metricsFlow.value = ObdMetrics(rpm = 1000, speed = 0)
        advanceUntilIdle()
        testNowMillis += 1000L
        metricsFlow.value = ObdMetrics(rpm = 2000, speed = 3600, fuelRate = 10.0)
        advanceUntilIdle()
        testNowMillis += 1000L
        metricsFlow.value = ObdMetrics(rpm = 0, speed = 0)
        advanceUntilIdle()

        coVerify { tripRepository.insertTrip(capture(savedTrip)) }
        assertEquals(testNowMillis, savedTrip.captured.endTimeMillis)
        assertTrue(savedTrip.captured.distanceKm > 0.0)
    }

    @Test
    fun `mid-trip link loss finalizes partial trip, goes OFFLINE and auto-reconnects`() =
        runTest(testDispatcher) {
            coEvery { manageConnectionUseCase.isConnected() } returns true
            metricsFlow.value = ObdMetrics(rpm = 1000, speed = 0, fuelLevel = 50f)
            advanceUntilIdle()
            testNowMillis += 1000
            metricsFlow.value = ObdMetrics(rpm = 2000, speed = 3600, fuelRate = 10.0)
            advanceUntilIdle()

            // Link drops mid-trip; first reconnect attempt fails, second succeeds.
            coEvery { manageConnectionUseCase.isConnected() } returns false
            coEvery { manageConnectionUseCase.getSavedDevice() } returns testDevice
            var attempts = 0
            coEvery { manageConnectionUseCase.connect(any()) } coAnswers {
                if (attempts++ < 1) {
                    Result.failure(Exception("nope"))
                } else {
                    Result.success("OK")
                }
            }

            metricsFlow.value = ObdMetrics(speed = null, rpm = null)
            advanceTimeBy(50L) // let the OFFLINE transition + failed attempt land

            viewModel.uiState.test {
                assertEquals(ConnectionStatus.OFFLINE, awaitItem().connectionStatus)
            }
            coVerify { tripRepository.insertTrip(any()) }

            advanceTimeBy(VersahudViewModel.RECONNECT_DELAY_MS + 100L)
            advanceUntilIdle()

            viewModel.uiState.test {
                assertEquals(ConnectionStatus.CONNECTED, awaitItem().connectionStatus)
            }
        }

    @Test
    fun `mid-trip link loss with no saved device remains visible as reconnect stopped`() =
        runTest(testDispatcher) {
            coEvery { manageConnectionUseCase.isConnected() } returns true
            metricsFlow.value = ObdMetrics(rpm = 1500, speed = 20, fuelLevel = 60f, fuelRate = 10.0)
            advanceUntilIdle()
            testNowMillis += 1000L
            metricsFlow.value = ObdMetrics(rpm = 1500, speed = 20, fuelLevel = 59f, fuelRate = 10.0)
            advanceUntilIdle()

            coEvery { manageConnectionUseCase.isConnected() } returns false
            coEvery { manageConnectionUseCase.getSavedDevice() } returns null
            metricsFlow.value = ObdMetrics(speed = null, rpm = null)
            advanceUntilIdle()

            assertEquals(
                ConnectionStatus.RECONNECT_STOPPED,
                viewModel.uiState.value.connectionStatus
            )
            assertTrue(viewModel.uiState.value.isReconnectRecoveryVisible)
            coVerify { tripRepository.insertTrip(any()) }
        }

    @Test
    fun `retry after reconnect stopped reuses the last reconnect device`() =
        runTest(testDispatcher) {
            coEvery { manageConnectionUseCase.isConnected() } returns true
            metricsFlow.value = ObdMetrics(rpm = 1500, speed = 20, fuelLevel = 60f, fuelRate = 10.0)
            advanceUntilIdle()

            coEvery { manageConnectionUseCase.isConnected() } returns false
            coEvery { manageConnectionUseCase.getSavedDevice() } returns testDevice
            coEvery { manageConnectionUseCase.connect(testDevice) } returns Result.failure(Exception("nope"))
            metricsFlow.value = ObdMetrics(speed = null, rpm = null)
            advanceTimeBy(50L)

            viewModel.retryConnection()
            advanceUntilIdle()

            coVerify(atLeast = 2) { manageConnectionUseCase.connect(testDevice) }
            assertEquals(
                ConnectionStatus.RECONNECT_STOPPED,
                viewModel.uiState.value.connectionStatus
            )
        }

    @Test
    fun `cancelReconnect stops OFFLINE reconnect loop and reports DISCONNECTED`() =
        runTest(testDispatcher) {
            // Enter OFFLINE mid-trip with an always-failing adapter.
            coEvery { manageConnectionUseCase.isConnected() } returns true
            metricsFlow.value = ObdMetrics(rpm = 1000, speed = 3600, fuelLevel = 50f, fuelRate = 10.0)
            advanceUntilIdle()
            coEvery { manageConnectionUseCase.isConnected() } returns false
            coEvery { manageConnectionUseCase.getSavedDevice() } returns testDevice
            coEvery { manageConnectionUseCase.connect(any()) } returns Result.failure(Exception("nope"))
            metricsFlow.value = ObdMetrics(speed = null, rpm = null)
            advanceTimeBy(50L)

            viewModel.cancelReconnect()
            advanceUntilIdle()

            viewModel.uiState.test {
                assertEquals(ConnectionStatus.DISCONNECTED, awaitItem().connectionStatus)
            }
        }

    @Test
    fun `link loss without active trip is plain DISCONNECTED`() = runTest(testDispatcher) {
        coEvery { manageConnectionUseCase.isConnected() } returns false
        metricsFlow.value = ObdMetrics(speed = null, rpm = null)
        advanceUntilIdle()

        viewModel.uiState.test {
            assertEquals(ConnectionStatus.DISCONNECTED, awaitItem().connectionStatus)
        }
        coVerify(exactly = 0) { tripRepository.insertTrip(any()) }
    }

    @Test
    fun `repeated link-loss notifications finalise and save the trip only once`() =
        runTest(testDispatcher) {
            coEvery { manageConnectionUseCase.isConnected() } returns true
            metricsFlow.value = ObdMetrics(rpm = 1500, speed = 20, fuelLevel = 60f)
            advanceUntilIdle()
            testNowMillis += 1000L
            metricsFlow.value = ObdMetrics(
                rpm = 1500,
                speed = 20,
                fuelLevel = 59f,
                fuelRate = 10.0
            )
            advanceUntilIdle()

            coEvery { manageConnectionUseCase.isConnected() } returns false
            metricsFlow.value = ObdMetrics(communicationDelayMs = 1L)
            advanceUntilIdle()
            metricsFlow.value = ObdMetrics(communicationDelayMs = 2L)
            advanceUntilIdle()

            coVerify(exactly = 1) { tripRepository.insertTrip(any()) }
        }

    @Test
    fun `connected link with empty metrics is reported as stale`() = runTest(testDispatcher) {
        coEvery { manageConnectionUseCase.isConnected() } returns true
        metricsFlow.value = ObdMetrics(speed = null, rpm = null, communicationDelayMs = 9L)
        advanceUntilIdle()

        viewModel.uiState.test {
            assertEquals(ConnectionStatus.STALE, awaitItem().connectionStatus)
        }
    }

    @Test
    fun `startup auto reconnect connects to saved device when permissions granted`() =
        runTest(testDispatcher) {
            coEvery { manageConnectionUseCase.getSavedDevice() } returns testDevice
            coEvery { manageConnectionUseCase.connect(testDevice) } returns Result.success("OK")

            viewModel.onPermissionsResult(granted = true)
            advanceUntilIdle()

            viewModel.uiState.test {
                val state = awaitItem()
                assertEquals(ConnectionStatus.CONNECTED, state.connectionStatus)
                assertEquals(AppDestinations.DASHBOARD, state.currentDestination)
            }
            verify { getObdMetricsUseCase.startMonitoring() }
        }

    @Test
    fun `permissions granted refresh paired devices`() = runTest(testDispatcher) {
        every { bluetoothDeviceSource.pairedDevices() } returns listOf(testDevice)

        viewModel.onPermissionsResult(granted = true)
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(1, state.pairedDevices.size)
            assertEquals("AA:BB:CC:DD:EE:FF", state.pairedDevices.first().address)
            assertEquals("Mock OBD", state.pairedDevices.first().name)
        }
    }

    @Test
    fun `disabled Bluetooth clears paired devices`() = runTest(testDispatcher) {
        every { bluetoothDeviceSource.isEnabled() } returns false
        every { bluetoothDeviceSource.pairedDevices() } returns listOf(testDevice)

        viewModel.onPermissionsResult(granted = true)
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.bluetoothEnabled)
            assertTrue(state.pairedDevices.isEmpty())
        }
        verify(exactly = 0) { bluetoothDeviceSource.pairedDevices() }
    }

    @Test
    fun `permissions denied does not list devices or reconnect`() = runTest(testDispatcher) {
        viewModel.onPermissionsResult(granted = false)
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state.pairedDevices.isEmpty())
            assertEquals(ConnectionStatus.DISCONNECTED, state.connectionStatus)
        }
        verify(exactly = 0) { getObdMetricsUseCase.startMonitoring() }
    }

    @Test
    fun `navigation methods update destination and nav visibility`() = runTest(testDispatcher) {
        viewModel.setDestination(AppDestinations.SUMMARY)
        advanceUntilIdle()
        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(AppDestinations.SUMMARY, state.currentDestination)
            assertTrue(state.showNav)
        }

        viewModel.hideNav()
        advanceUntilIdle()
        viewModel.uiState.test {
            assertFalse(awaitItem().showNav)
        }

        viewModel.toggleNav()
        advanceUntilIdle()
        viewModel.uiState.test {
            assertTrue(awaitItem().showNav)
        }
    }

    @Test
    fun `save guard skips uninitialized trip`() = runTest(testDispatcher) {
        viewModel.saveTripSummary()
        advanceUntilIdle()
        coVerify(exactly = 0) { tripRepository.insertTrip(any()) }
    }

    @Test
    fun `save guard skips zero-distance trip`() = runTest(testDispatcher) {
        // Trip initialized but no movement/fuel recorded.
        coEvery { manageConnectionUseCase.isConnected() } returns true
        metricsFlow.value = ObdMetrics(rpm = 1000, speed = 0)
        advanceUntilIdle()

        viewModel.saveTripSummary()
        advanceUntilIdle()
        coVerify(exactly = 0) { tripRepository.insertTrip(any()) }
    }

    @Test
    fun `concurrent save requests insert a trip once`() = runTest(testDispatcher) {
        coEvery { manageConnectionUseCase.isConnected() } returns true
        metricsFlow.value = ObdMetrics(rpm = 1000, speed = 0)
        advanceUntilIdle()
        testNowMillis += 1000
        metricsFlow.value = ObdMetrics(rpm = 2000, speed = 3600)
        advanceUntilIdle()

        viewModel.saveTripSummary()
        viewModel.saveTripSummary()
        advanceUntilIdle()

        coVerify(exactly = 1) { tripRepository.insertTrip(any()) }
    }

    @Test
    fun `deleteTrip delegates to repository`() = runTest(testDispatcher) {
        val trip = TripData(id = 3)
        viewModel.deleteTrip(trip)
        advanceUntilIdle()
        coVerify(exactly = 1) { tripRepository.deleteTrip(trip) }
    }

    @Test
    fun `connectToDeviceUi resolves device from source`() = runTest(testDispatcher) {
        every { bluetoothDeviceSource.getRemoteDevice("AA:BB:CC:DD:EE:FF") } returns testDevice
        coEvery { manageConnectionUseCase.connect(testDevice) } returns Result.success("OK")

        viewModel.connectToDeviceUi(DeviceUi(address = "AA:BB:CC:DD:EE:FF", name = "Mock OBD"))
        advanceUntilIdle()

        viewModel.uiState.test {
            assertEquals(ConnectionStatus.CONNECTED, awaitItem().connectionStatus)
        }
    }
}
