package com.jefflabonte.versa_hud

import android.bluetooth.BluetoothDevice
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class VersahudViewModel(
    private val obdManager: ObdManager,
    private val settingsRepository: SettingsRepository,
    private val tripRepository: TripRepository
) : ViewModel() {

    // Constants for safety checks
    companion object {
        const val STALE_TIMEOUT_MS = 5000L // Data older than 5 seconds is stale.
        const val MAX_ACCUMULATION_GAP_MS = 15000L // Ignore accumulation if gap > 15s.
    }

    private val _uiState = MutableStateFlow(VersahudUiState())
    val uiState: StateFlow<VersahudUiState> = _uiState

    private var connectionJob: Job? = null

    init {
        // Initially, start monitoring with placeholder data. This loop will be cancelled
        // and restarted correctly when a device connects.
        Log.d("VersahudViewModel", "Initializing ObdManager polling flow.")
        obdManager.startDataMonitoring(viewModelScope)

        // Collect and process the flow of metrics to update state machine
        startCoreLogicFlow()
    }

    /**
     * Observes ObdManager's flow, applies business logic (state machine), and updates UIState.
     */
    private fun startCoreLogicFlow() {
        obdManager.metricsFlow.onEach { metrics ->
            if (metrics != null) {
                // Only calculate state if the device is considered connected
                val currentState = _uiState.value
                if (currentState.isConnected || obdManager.getAtzInfo().contains("Connected")) {
                    viewModelScope.launch {
                        calculateState(metrics, System.currentTimeMillis())
                    }
                } else {
                     // Update state to reflect polled data even if not fully connected yet
                    _uiState.update { currentState.copy(
                        fuelRate = metrics.fuelRate ?: "...",
                        coolantTemp = metrics.coolantTemperature ?: "--",
                        lastUpdateMillis = System.currentTimeMillis()
                    )}
                }
            }
        }.launchIn(viewModelScope)
    }

    fun connectToDevice(device: BluetoothDevice) {
        connectionJob?.cancel()
        connectionJob = viewModelScope.launch {
            // 1. Update status to show initialization has started
            _uiState.update { it.copy(
                isConnecting = true,
                atzInfo = "Connecting to ${try { device.name } catch (_: SecurityException) { null } ?: device.address}...",
                // Clear historical trip data while connecting
                tripData = TripData()
            ) }

            val result = obdManager.connect(device)
            if (result.isSuccess) {
                settingsRepository.saveLastDeviceAddress(device.address)

                // 2. If connection succeeds, we must explicitly start the monitoring loop.
                obdManager.startDataMonitoring(viewModelScope)
                Log.i("VersahudViewModel", "Successfully connected and started data monitoring.")

                _uiState.update {
                    it.copy(
                        isConnected = true,
                        isConnecting = false,
                        currentDestination = AppDestinations.DASHBOARD,
                        atzInfo = obdManager.getAtzInfo(),
                        connectedDeviceName = try { device.name } catch (_: SecurityException) { null } ?: device.address,
                        coolantTemp = obdManager.getCoolantTemperature() ?: "--",
                        // Initialize trip data with current readings immediately
                        tripData = TripData(
                            isInitialized = true,
                            fuelLevelStart = obdManager.getFuelLevel(),
                            lastKnownTimestamp = System.currentTimeMillis(),
                            startTimeMillis = System.currentTimeMillis()
                        )
                    )
                }

            } else {
                _uiState.update { it.copy(isConnected = false, isConnecting = false, atzInfo = "Connection Failed", connectedDeviceName = null) }
            }
        }
    }

    fun setDestination(destination: AppDestinations) {
        if (this@VersahudViewModel.uiState.value.currentDestination != destination && destination != AppDestinations.DASHBOARD) {
             // Only reset trip data if we are NOT going to the summary screen
             if (destination != AppDestinations.SUMMARY) {
                _uiState.update { it.copy(tripData = TripData(), accumulatedDistanceKm = 0.0, lastUpdateMillis = System.currentTimeMillis()) }
             }
        }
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
        obdManager.close()
        _uiState.update { it.copy(isConnecting = false, atzInfo = "Not Connected") }
    }

    /**
     * Primary State Machine Logic: Processes incoming real-time metrics against stored state.
     */
    private fun calculateState(metrics: ObdMetrics, now: Long) {
        val currentState = _uiState.value
        var nextDestination = currentState.currentDestination
        var nextTripData = currentState.tripData
        var newAccumulatedDistance = currentState.accumulatedDistanceKm
        var nextShowNav = currentState.showNav

        // --- 1. STALENESS CHECK ---
        val timeSinceLastUpdate = now - currentState.lastUpdateMillis
        if (timeSinceLastUpdate > STALE_TIMEOUT_MS && !currentState.isConnecting) {
            Log.w("VersahudViewModel", "State stale: Last update was ${timeSinceLastUpdate}ms ago.")
            _uiState.update { it.copy(lastUpdateMillis = now) }
            return
        }

        val connected = obdManager.isConnected() && metrics.speed != null
        val carNowOn = (metrics.rpm ?: 0) > 400
        val wasRunning = currentState.isCarOn

        // --- 2. STATE TRANSITIONS ---
        when {
            carNowOn && !wasRunning -> {
                nextDestination = AppDestinations.DASHBOARD
                nextTripData = startTrip(metrics.fuelLevel).copy(
                    coolantTempStartC = metrics.coolantTemperature ?: "--"
                )
            }
            !carNowOn && wasRunning -> {
                // Transitioning from running to parked/off state
                nextDestination = AppDestinations.SUMMARY
                nextShowNav = true
                newAccumulatedDistance += currentState.tripData.distanceKm
                nextTripData = endTrip(currentState.tripData, metrics.fuelLevel)

                // SAVE TRIP DATA TO FILE
                viewModelScope.launch {
                    tripRepository.saveTrip(nextTripData)
                }
            }
            carNowOn && wasRunning -> {
                // Continuing to run state
                val dtHours = (now - currentState.lastUpdateMillis) / 3600000.0
                if ((System.currentTimeMillis() - currentState.lastUpdateMillis) > MAX_ACCUMULATION_GAP_MS && dtHours == 0.0) {
                    // Skip accumulation if the time gap is too large
                } else if (dtHours > 0.0) {
                    val fuelRateLph = parseFuelRateToLph(metrics.fuelRate ?: "...")
                    val newCoolantTemp = metrics.coolantTemperature ?: "--"
                    nextTripData = calculateNextTripData(currentState.tripData, metrics.speed, fuelRateLph, dtHours).copy(
                        lastKnownTimestamp = now,
                        coolantTempCurrent = newCoolantTemp
                    )
                } else {
                     nextTripData = currentState.tripData.copy(
                         lastKnownTimestamp = now,
                         coolantTempCurrent = metrics.coolantTemperature ?: "--"
                     )
                }
            }
        }

        // --- 3. UI STATE UPDATE ---
        _uiState.update {
            it.copy(
                isConnected = connected,
                isCarOn = carNowOn,
                currentSpeed = metrics.speed,
                fuelRate = metrics.fuelRate ?: "...",
                coolantTemp = metrics.coolantTemperature ?: "--",
                tripData = nextTripData,
                currentDestination = nextDestination,
                showNav = nextShowNav,
                lastUpdateMillis = now,
                accumulatedDistanceKm = newAccumulatedDistance,
            )
        }
    }

    private fun startTrip(fuelLevel: Float?) = TripData(
        isInitialized = true,
        fuelLevelStart = fuelLevel,
        startTimeMillis = System.currentTimeMillis(),
        lastKnownTimestamp = System.currentTimeMillis()
    )

    private fun endTrip(data: TripData, fuelLevel: Float?) = data.copy(
        fuelLevelCurrent = fuelLevel,
        endTimeMillis = System.currentTimeMillis()
    )

    private fun parseFuelRateToLph(rate: String) = rate.filter { it.isDigit() || it == '.' }.toDoubleOrNull() ?: 0.0

    private fun calculateNextTripData(data: TripData, speed: Int?, fuelRate: Double, dtHours: Double): TripData {
        val distance = (speed ?: 0) * dtHours
        val fuel = fuelRate * dtHours
        return data.copy(
            distanceKm = data.distanceKm + distance,
            fuelConsumedLiters = data.fuelConsumedLiters + fuel
        )
    }

    class Factory(
        private val obdManager: ObdManager,
        private val settingsRepository: SettingsRepository,
        private val tripRepository: TripRepository
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(VersahudViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return VersahudViewModel(obdManager, settingsRepository, tripRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
