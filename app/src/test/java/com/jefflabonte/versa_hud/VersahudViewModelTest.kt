package com.jefflabonte.versa_hud

import app.cash.turbine.test
import com.jefflabonte.versa_hud.domain.model.ObdMetrics
import com.jefflabonte.versa_hud.domain.model.TripData
import com.jefflabonte.versa_hud.domain.model.TripStateResult
import com.jefflabonte.versa_hud.domain.repository.TripRepository
import com.jefflabonte.versa_hud.domain.system.BluetoothDeviceSource
import com.jefflabonte.versa_hud.domain.usecase.CalculateTripStatsUseCase
import com.jefflabonte.versa_hud.domain.usecase.GetObdMetricsUseCase
import com.jefflabonte.versa_hud.domain.usecase.ManageConnectionUseCase
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VersahudViewModelTest {

    private val getObdMetricsUseCase: GetObdMetricsUseCase = mockk(relaxed = true)
    private val manageConnectionUseCase: ManageConnectionUseCase = mockk(relaxed = true)
    private val calculateTripStatsUseCase: CalculateTripStatsUseCase = mockk(relaxed = true)
    private val tripRepository: TripRepository = mockk(relaxed = true)
    private val bluetoothDeviceSource: BluetoothDeviceSource = mockk(relaxed = true)

    private lateinit var viewModel: VersahudViewModel
    private val testDispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { tripRepository.getAllTrips() } returns flowOf(emptyList())
        every { getObdMetricsUseCase() } returns MutableStateFlow(null)
        every { bluetoothDeviceSource.displayName(any()) } returns "Mock Device"

        viewModel = VersahudViewModel(
            getObdMetricsUseCase,
            manageConnectionUseCase,
            calculateTripStatsUseCase,
            tripRepository,
            bluetoothDeviceSource
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is correct`() = runTest {
        viewModel.uiState.test {
            val initialState = awaitItem()
            assertEquals(AppDestinations.CONNECT, initialState.currentDestination)
            assertEquals(ConnectionStatus.DISCONNECTED, initialState.connectionStatus)
        }
    }

    @Test
    fun `setDestination updates uiState`() = runTest {
        viewModel.setDestination(AppDestinations.DASHBOARD)
        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(AppDestinations.DASHBOARD, state.currentDestination)
            assertEquals(true, state.showNav)
        }
    }

    @Test
    fun `calculateState updates speed and connection status`() = runTest {
        val metrics = ObdMetrics(speed = 60, rpm = 2000)
        val metricsFlow = MutableStateFlow<ObdMetrics?>(null)
        every { getObdMetricsUseCase() } returns metricsFlow
        every { manageConnectionUseCase.isConnected() } returns true
        every { calculateTripStatsUseCase.calculateNextTripState(any(), any(), any(), any(), any()) } answers {
            TripStateResult(tripData = it.invocation.args[1] as TripData)
        }

        // Re-init to use the new flow
        viewModel = VersahudViewModel(
            getObdMetricsUseCase,
            manageConnectionUseCase,
            calculateTripStatsUseCase,
            tripRepository,
            bluetoothDeviceSource
        )

        metricsFlow.value = metrics
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(60, state.currentSpeed)
            assertEquals(ConnectionStatus.CONNECTED, state.connectionStatus)
        }
    }
}
