package com.jefflabonte.versa_hud

import android.bluetooth.BluetoothDevice
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jefflabonte.versa_hud.domain.model.ObdMetrics
import com.jefflabonte.versa_hud.domain.model.TripData
import com.jefflabonte.versa_hud.domain.model.TripTransition
import com.jefflabonte.versa_hud.domain.repository.TripRepository
import com.jefflabonte.versa_hud.domain.usecase.CalculateTripStatsUseCase
import com.jefflabonte.versa_hud.domain.usecase.GetObdMetricsUseCase
import com.jefflabonte.versa_hud.domain.usecase.ManageConnectionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VersahudViewModel @Inject constructor(
    private val getObdMetricsUseCase: GetObdMetricsUseCase,
    private val manageConnectionUseCase: ManageConnectionUseCase,
    private val calculateTripStatsUseCase: CalculateTripStatsUseCase,
    private val tripRepository: TripRepository
) : ViewModel() {

    private val TAG = "VersahudViewModel"

    companion object {
        const val STALE_TIMEOUT_MS = 2000L
    }

    private val _uiState = MutableStateFlow(VersahudUiState())
    val uiState: StateFlow<VersahudUiState> = _uiState.asStateFlow()

    val savedTrips: StateFlow<List<TripData>> = tripRepository.getAllTrips()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var connectionJob: Job? = null

    /** True once the current trip has been persisted; prevents duplicate rows. */
    private var tripSaved = false

    init {
        Log.d(TAG, "ViewModel initialized")
        startCoreLogicFlow()
    }

    private fun startCoreLogicFlow() {
        Log.d(TAG, "Starting core logic flow")
        getObdMetricsUseCase().onEach { metrics ->
            val now = System.currentTimeMillis()
            if (metrics != null) {
                calculateState(metrics, now)
            } else {
                val timeSinceLastUpdate = now - _uiState.value.lastUpdateMillis
                val isStale = timeSinceLastUpdate > STALE_TIMEOUT_MS
                val status = when {
                    !manageConnectionUseCase.isConnected() -> ConnectionStatus.DISCONNECTED
                    _uiState.value.connectionStatus == ConnectionStatus.CONNECTING -> ConnectionStatus.CONNECTING
                    isStale -> ConnectionStatus.STALE
                    else -> _uiState.value.connectionStatus
                }
                _uiState.update { it.copy(connectionStatus = status) }
            }
        }.launchIn(viewModelScope)
    }

    fun connectToDevice(device: BluetoothDevice) {
        Log.i(TAG, "Connecting to device: ${device.address}")
        connectionJob?.cancel()
        connectionJob = viewModelScope.launch {
            _uiState.update { it.copy(
                connectionStatus = ConnectionStatus.CONNECTING,
                atzInfo = "Connecting to ${try { device.name } catch (_: SecurityException) { null } ?: device.address}...",
                lastUpdateMillis = System.currentTimeMillis()
            ) }

            val result = manageConnectionUseCase.connect(device)
            if (result.isSuccess) {
                Log.i(TAG, "Connection successful")
                getObdMetricsUseCase.startMonitoring()

                _uiState.update {
                    it.copy(
                        connectionStatus = ConnectionStatus.CONNECTED,
                        currentDestination = AppDestinations.DASHBOARD,
                        atzInfo = manageConnectionUseCase.getAtzInfo(),
                        connectedDeviceName = try { device.name } catch (_: SecurityException) { null } ?: device.address,
                        lastUpdateMillis = System.currentTimeMillis()
                    )
                }
            } else {
                Log.e(TAG, "Connection failed: ${result.exceptionOrNull()?.message}")
                _uiState.update { it.copy(
                    connectionStatus = ConnectionStatus.DISCONNECTED,
                    atzInfo = "Connection Failed",
                    connectedDeviceName = null
                ) }
            }
        }
    }

    fun setDestination(destination: AppDestinations) {
        _uiState.update { it.copy(currentDestination = destination, showNav = true) }
    }

    fun hideNav() {
        _uiState.update { it.copy(showNav = false) }
    }

    fun toggleNav() {
        _uiState.update { it.copy(showNav = !it.showNav) }
    }

    fun cancelReconnect() {
        connectionJob?.cancel()
        connectionJob = null
        viewModelScope.launch {
            manageConnectionUseCase.close()
        }
        _uiState.update { it.copy(connectionStatus = ConnectionStatus.DISCONNECTED, atzInfo = "Not Connected") }
    }

    /**
     * Persists the current trip once. Guarded so that:
     * - never-initialized or zero-distance trips are never written (no garbage rows),
     * - the same trip cannot be saved twice (END transition + disconnect fallback).
     */
    fun saveTripSummary() {
        val trip = _uiState.value.tripData
        if (!trip.isInitialized || tripSaved) return
        if (trip.distanceKm <= 0.0 && trip.fuelConsumedLiters <= 0.0) return

        tripSaved = true
        viewModelScope.launch {
            tripRepository.insertTrip(trip)
            Log.i(TAG, "Trip summary saved: ${trip.distanceKm} km")
        }
    }

    private fun calculateState(metrics: ObdMetrics, now: Long) {
        val currentState = _uiState.value
        val result = calculateTripStatsUseCase.calculateNextTripState(
            metrics = metrics,
            currentState = currentState.tripData,
            lastUpdateMillis = currentState.lastUpdateMillis,
            now = now,
            isCarOn = currentState.isCarOn
        )

        when (result.transition) {
            TripTransition.STARTED -> {
                tripSaved = false
                Log.i(TAG, "Trip started")
            }
            TripTransition.ENDED -> {
                Log.i(TAG, "Trip ended: ${result.tripData.distanceKm} km")
                saveTripSummary()
            }
            null -> Unit
        }

        val timeSinceLastUpdate = now - currentState.lastUpdateMillis
        val isStale = timeSinceLastUpdate > STALE_TIMEOUT_MS
        val physicallyConnected = manageConnectionUseCase.isConnected()
        val hasData = metrics.speed != null || metrics.rpm != null

        val status = when {
            !physicallyConnected -> ConnectionStatus.DISCONNECTED
            isStale || !hasData -> ConnectionStatus.STALE
            else -> ConnectionStatus.CONNECTED
        }

        val nextDestination = when (result.transition) {
            TripTransition.STARTED -> AppDestinations.DASHBOARD
            TripTransition.ENDED -> AppDestinations.SUMMARY
            null -> currentState.currentDestination
        }
        val nextShowNav = when (result.transition) {
            TripTransition.ENDED -> true
            else -> currentState.showNav
        }

        _uiState.update {
            it.copy(
                connectionStatus = status,
                isCarOn = (metrics.rpm ?: 0) > CalculateTripStatsUseCase.ENGINE_ON_RPM_THRESHOLD,
                currentSpeed = metrics.speed,
                tripData = result.tripData,
                currentDestination = nextDestination,
                showNav = nextShowNav,
                lastUpdateMillis = now,
                obdProtocolLatencyMs = metrics.communicationDelayMs
            )
        }
    }
}
