package com.jefflabonte.versa_hud

import android.bluetooth.BluetoothDevice
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class VersahudViewModel(
    private val obdManager: ObdManager,
    private val settingsRepository: SettingsRepository,
    startLoopScope: CoroutineScope // Accepts an external scope to start monitoring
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
        // Start monitoring OBD data immediately using the passed scope
        obdManager.startDataMonitoring(startLoopScope)

        // Collect and process the flow of metrics to update state machine
        startCoreLogicFlow()
    }

    /**
     * Observes ObdManager's flow, applies business logic (state machine), and updates UIState.
     */
    private fun startCoreLogicFlow() {
        obdManager.metricsFlow.onEach { metrics ->
            if (metrics != null) {
                viewModelScope.launch {
                    calculateState(metrics, System.currentTimeMillis())
                }
            }
        }.launchIn(viewModelScope)
    }

    fun connectToDevice(device: BluetoothDevice) {
        connectionJob?.cancel()
        connectionJob = viewModelScope.launch {
            // Update status to show initialization has started
            _uiState.update { it.copy(
                isConnecting = true,
                atzInfo = "Connecting to ${try { device.name } catch (_: SecurityException) { null } ?: device.address}..."
            ) }

            val result = obdManager.connect(device)
            if (result.isSuccess) {
                settingsRepository.saveLastDeviceAddress(device.address)
                _uiState.update {
                    it.copy(
                        isConnected = true,
                        isConnecting = false,
                        currentDestination = AppDestinations.DASHBOARD,
                        atzInfo = obdManager.getAtzInfo(),
                        connectedDeviceName = try { device.name } catch (_: SecurityException) { null } ?: device.address,
                        coolantTemp = obdManager.getCoolantTemperature() ?: "--",
                        tripData = TripData(isInitialized = true, fuelLevelStart = obdManager.getFuelLevel(), lastKnownTimestamp = System.currentTimeMillis())
                    )
                }
            } else {
                _uiState.update { it.copy(isConnected = false, isConnecting = false, atzInfo = "Connection Failed", connectedDeviceName = null) }
            }
        }
    }

    fun setDestination(destination: AppDestinations) {
        if (this@VersahudViewModel.uiState.value.currentDestination != destination && destination != AppDestinations.DASHBOARD) {
             _uiState.update { it.copy(tripData = TripData(), accumulatedDistanceKm = 0.0, lastUpdateMillis = System.currentTimeMillis()) }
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

        // --- 1. STALENESS CHECK (INTEGRITY CHECK 1) ---
        val timeSinceLastUpdate = now - currentState.lastUpdateMillis
        if (timeSinceLastUpdate > STALE_TIMEOUT_MS) {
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
                nextDestination = AppDestinations.SUMMARY
                nextShowNav = true
                newAccumulatedDistance += currentState.tripData.distanceKm
                nextTripData = endTrip(currentState.tripData, metrics.fuelLevel)
            }
            carNowOn && wasRunning -> {
                val dtHours = (now - currentState.lastUpdateMillis) / 3600000.0
                if ((System.currentTimeMillis() - currentState.lastUpdateMillis) > MAX_ACCUMULATION_GAP_MS && dtHours == 0.0) {
                    // Skip accumulation
                } else if (dtHours > 0.0) {
                    val fuelRateLph = parseFuelRateToLph(metrics.fuelRate ?: "...")
                    val newCoolantTemp = metrics.coolantTemperature ?: "--"
                    nextTripData = calculateNextTripData(currentState.tripData, metrics.speed, fuelRateLph, dtHours).copy(
                        lastKnownTimestamp = now,
                        coolantTempCurrent = newCoolantTemp // Update current temp here
                    )
                }
            }
        }

        // --- 3. UI STATE UPDATE ---
        _uiState.update {
            it.copy(
                isConnected = connected,
                isCarOn = (metrics.rpm ?: 0) > 400, // Syncing with local logic
                currentSpeed = metrics.speed,
                fuelRate = metrics.fuelRate ?: "...",
                coolantTemp = metrics.coolantTemperature ?: "--",
                tripData = nextTripData, // Use the updated trip data which now contains current temp
                currentDestination = nextDestination,
                showNav = nextShowNav,
                lastUpdateMillis = now,
                accumulatedDistanceKm = newAccumulatedDistance,
            )
        }
    }

    private fun startTrip(fuelLevel: Float?) = TripData(isInitialized = true, fuelLevelStart = fuelLevel, lastKnownTimestamp = System.currentTimeMillis())
    private fun endTrip(data: TripData, fuelLevel: Float?) = data.copy(fuelLevelCurrent = fuelLevel)
    private fun parseFuelRateToLph(rate: String) = rate.filter { it.isDigit() || it == '.' }.toDoubleOrNull() ?: 0.0
    private fun calculateNextTripData(data: TripData, speed: Int?, fuelRate: Double, dtHours: Double): TripData {
        val distance = (speed ?: 0) * dtHours
        val fuel = fuelRate * dtHours
        // The coolant temperature is handled by the caller's copy() function to ensure it reflects the most current state.
        return data.copy(
            distanceKm = data.distanceKm + distance,
            fuelConsumedLiters = data.fuelConsumedLiters + fuel
        )
    }

    class Factory(
        private val obdManager: ObdManager,
        private val settingsRepository: SettingsRepository,
        private val startLoopScope: CoroutineScope
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(VersahudViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return VersahudViewModel(obdManager, settingsRepository, startLoopScope) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
