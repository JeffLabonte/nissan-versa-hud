package com.jefflabonte.versa_hud

import android.bluetooth.BluetoothDevice
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jefflabonte.versa_hud.domain.model.TripData
import com.jefflabonte.versa_hud.domain.repository.TripRepository
import com.jefflabonte.versa_hud.domain.usecase.CalculateTripStatsUseCase
import com.jefflabonte.versa_hud.domain.usecase.GetObdMetricsUseCase
import com.jefflabonte.versa_hud.domain.usecase.ManageConnectionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject
import com.jefflabonte.versa_hud.domain.model.ObdMetrics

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

    init {
        Log.d(TAG, "ViewModel initialized")
        getObdMetricsUseCase.startMonitoring()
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
        manageConnectionUseCase.close()
        _uiState.update { it.copy(connectionStatus = ConnectionStatus.DISCONNECTED, atzInfo = "Not Connected") }
    }

    fun saveTripSummary() {
        viewModelScope.launch {
            tripRepository.insertTrip(_uiState.value.tripData)
        }
    }

    private fun calculateState(metrics: ObdMetrics, now: Long) {
        val currentState = _uiState.value
        val nextTripData = calculateTripStatsUseCase.calculateNextTripState(
            metrics = metrics,
            currentState = currentState.tripData,
            lastUpdateMillis = currentState.lastUpdateMillis,
            now = now,
            isCarOn = currentState.isCarOn
        )

        var nextDestination = currentState.currentDestination
        var nextShowNav = currentState.showNav
        var newAccumulatedDistance = currentState.accumulatedDistanceKm

        // Detect transitions for navigation
        if (nextTripData.startTimeMillis == now && !currentState.isCarOn) {
            nextDestination = AppDestinations.DASHBOARD
        } else if (nextTripData.endTimeMillis == now && currentState.isCarOn) {
            nextDestination = AppDestinations.SUMMARY
            nextShowNav = true
            newAccumulatedDistance += currentState.tripData.distanceKm
            saveTripSummary()
        }

        val timeSinceLastUpdate = now - currentState.lastUpdateMillis
        val isStale = timeSinceLastUpdate > STALE_TIMEOUT_MS
        val physicallyConnected = manageConnectionUseCase.isConnected()
        val hasData = metrics.speed != null || metrics.rpm != null

        val status = when {
            !physicallyConnected -> ConnectionStatus.DISCONNECTED
            isStale -> ConnectionStatus.STALE
            !hasData -> ConnectionStatus.STALE
            else -> ConnectionStatus.CONNECTED
        }

        _uiState.update {
            it.copy(
                connectionStatus = status,
                isCarOn = (metrics.rpm ?: 0) > 400,
                currentSpeed = metrics.speed,
                fuelRate = metrics.fuelRate?.let { r -> String.format(Locale.US, "%.1f L/h", r) } ?: "...",
                coolantTemp = metrics.coolantTemperature?.let { c -> "$c °C" } ?: "--",
                tripData = nextTripData,
                currentDestination = nextDestination,
                showNav = nextShowNav,
                lastUpdateMillis = now,
                accumulatedDistanceKm = newAccumulatedDistance,
                obdProtocolLatencyMs = metrics.communicationDelayMs
            )
        }
    }
}
