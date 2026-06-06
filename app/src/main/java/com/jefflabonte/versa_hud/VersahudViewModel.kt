package com.jefflabonte.versa_hud

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

// --- Data Models ---

/**
 * Tracks metrics for one continuous trip session. Reset upon transition to SUMMARY state.
 */
data class TripData(
    val distanceKm: Double = 0.0,
    val fuelConsumedLiters: Double = 0.0,
    val coolantTempStartC: String? = null,
    val coolantTempCurrent: String? = null,
    val fuelLevelStart: Float? = null,
    val fuelLevelCurrent: Float? = null,
    val lastKnownTimestamp: Long = System.currentTimeMillis()
)

/**
 * The single source of truth for the UI state displayed on Dashboard/Summary screens.
 */
data class VersahudUiState(
    val currentDestination: AppDestinations = AppDestinations.CONNECT,
    val isConnected: Boolean = false,
    val isCarOn: Boolean = false,
    val tripData: TripData = TripData(),
    val showNav: Boolean = true,
    val currentSpeed: Int? = null,
    val fuelRate: String = "...",
    val atzInfo: String = "Not Connected",
    val coolantTemp: String = "--",
    val lastUpdateMillis: Long = System.currentTimeMillis(),
    val connectedDeviceName: String? = null,
    val accumulatedDistanceKm: Double = 0.0
)

// --- View Model Class ---

class VersahudViewModel(
    private val obdManager: ObdManager,
    private val settingsRepository: SettingsRepository,
    private val bluetoothAdapter: BluetoothAdapter?,
    private val startLoop: Boolean = true
) : ViewModel() {

    private val _uiState = MutableStateFlow(VersahudUiState())
    val uiState: StateFlow<VersahudUiState> = _uiState

    init {
        viewModelScope.launch {
            if (startLoop) startCoreLogicLoop()
        }
    }

    fun connectToDevice(device: BluetoothDevice) {
        viewModelScope.launch {
            val result = obdManager.connect(device)
            if (result.isSuccess) {
                settingsRepository.saveLastDeviceAddress(device.address)
                _uiState.update {
                    it.copy(
                        isConnected = true,
                        currentDestination = AppDestinations.DASHBOARD,
                        atzInfo = obdManager.getAtzInfo(),
                        connectedDeviceName = device.name ?: device.address,
                        coolantTemp = obdManager.getCoolantTemperature() ?: "--"
                    )
                }
            } else {
                _uiState.update { it.copy(isConnected = false, atzInfo = "Connection Failed", connectedDeviceName = null) }
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            obdManager.close()
            _uiState.update { it.copy(isConnected = false, currentDestination = AppDestinations.CONNECT, connectedDeviceName = null) }
        }
    }

    fun setDestination(destination: AppDestinations) {
        _uiState.update { it.copy(currentDestination = destination, showNav = true) }
    }

    fun toggleNav() {
        _uiState.update { it.copy(showNav = !it.showNav) }
    }

    fun hideNav() {
        _uiState.update { it.copy(showNav = false) }
    }

    fun resetTripMetrics() {
        _uiState.update { it.copy(tripData = TripData(), accumulatedDistanceKm = 0.0) }
    }

    private fun startCoreLogicLoop() {
        viewModelScope.launch {
            while (true) {
                delay(2000)

                val connected = obdManager.isConnected()
                val currentCoolantTemp: String? = if (connected) obdManager.getCoolantTemperature() else null
                val rpm = if (connected) obdManager.getRPM() else null
                val speed = if (connected) obdManager.getSpeed() else null
                val fuelRateStr = if (connected) obdManager.getFuelRate() else "..."
                val carNowOn = (rpm ?: 0) > 400
                val now = System.currentTimeMillis()

                _uiState.update { currentState ->
                    if (!connected) {
                        return@update currentState.copy(isConnected = false, isCarOn = false, coolantTemp = "--")
                    }

                    var nextDestination = currentState.currentDestination
                    var nextTripData = currentState.tripData
                    var newAccumulatedDistance = currentState.accumulatedDistanceKm
                    val nextIsCarOn = carNowOn

                    val wasRunning = currentState.isCarOn

                    when {
                        carNowOn && !wasRunning -> {
                            nextDestination = AppDestinations.DASHBOARD
                            nextTripData = startTrip(if (connected) obdManager.getFuelLevel() else null).copy(
                                coolantTempStartC = currentCoolantTemp ?: "--"
                            )
                        }
                        !carNowOn && wasRunning -> {
                            nextDestination = AppDestinations.SUMMARY
                            newAccumulatedDistance += currentState.tripData.distanceKm
                            nextTripData = endTrip(currentState.tripData, if (connected) obdManager.getFuelLevel() else null)
                        }
                        carNowOn && wasRunning -> {
                            val dtHours = (now - currentState.lastUpdateMillis) / 3600000.0
                            val fuelRateLph = parseFuelRateToLph(fuelRateStr)
                            nextTripData = calculateNextTripData(currentState.tripData, speed, fuelRateLph, dtHours).copy(
                                lastKnownTimestamp = now,
                                coolantTempCurrent = currentCoolantTemp
                            )
                        }
                    }

                    currentState.copy(
                        isConnected = connected,
                        isCarOn = nextIsCarOn,
                        currentSpeed = speed,
                        fuelRate = fuelRateStr,
                        coolantTemp = currentCoolantTemp ?: "--",
                        tripData = nextTripData,
                        currentDestination = nextDestination,
                        lastUpdateMillis = now,
                        accumulatedDistanceKm = newAccumulatedDistance
                    )
                }
            }
        }
    }

    // Factory for ViewModel
    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[APPLICATION_KEY])
                val bluetoothManager = application.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
                VersahudViewModel(
                    obdManager = ObdManager(),
                    settingsRepository = DataStoreSettingsRepository(application),
                    bluetoothAdapter = bluetoothManager.adapter
                )
            }
        }
    }
}
