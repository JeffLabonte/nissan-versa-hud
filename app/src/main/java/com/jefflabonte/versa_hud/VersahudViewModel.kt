package com.jefflabonte.versa_hud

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
                        connectedDeviceName = try { device.name } catch (e: SecurityException) { null } ?: device.address,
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

    fun hideNav() {
        _uiState.update { it.copy(showNav = false) }
    }

    fun toggleNav() {
        _uiState.update { it.copy(showNav = !it.showNav) }
    }

    fun cancelReconnect() {
        setDestination(AppDestinations.CONNECT)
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
                        return@update currentState.copy(isConnected = false, isCarOn = false, coolantTemp = "--", currentDestination = AppDestinations.OFFLINE)
                    }

                    var nextDestination = currentState.currentDestination
                    var nextTripData = currentState.tripData
                    var newAccumulatedDistance = currentState.accumulatedDistanceKm
                    var nextShowNav = currentState.showNav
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
                            nextShowNav = true // Always show nav when trip ends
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
                        showNav = nextShowNav,
                        lastUpdateMillis = now,
                        accumulatedDistanceKm = newAccumulatedDistance
                    )
                }
            }
        }
    }

    private fun startTrip(fuelLevel: Float?) = TripData(isInitialized = true, fuelLevelStart = fuelLevel)
    private fun endTrip(data: TripData, fuelLevel: Float?) = data.copy(fuelLevelCurrent = fuelLevel)
    private fun parseFuelRateToLph(rate: String) = rate.filter { it.isDigit() || it == '.' }.toDoubleOrNull() ?: 0.0
    private fun calculateNextTripData(data: TripData, speed: Int?, fuelRate: Double, dtHours: Double): TripData {
        val distance = (speed ?: 0) * dtHours
        val fuel = fuelRate * dtHours
        return data.copy(
            distanceKm = data.distanceKm + distance,
            fuelConsumedLiters = data.fuelConsumedLiters + fuel
        )
    }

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
