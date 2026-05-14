package com.jefflabonte.versa_hud

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TripData(
    val distanceKm: Double = 0.0,
    val fuelConsumedLiters: Double = 0.0,
    val fuelLevelStart: Float? = null,
    val fuelLevelCurrent: Float? = null
)

data class VersahudUiState(
    val currentDestination: AppDestinations = AppDestinations.CONNECT,
    val isConnected: Boolean = false,
    val isCarOn: Boolean = false,
    val tripData: TripData = TripData(),
    val showNav: Boolean = true,
    val currentSpeed: Int? = null,
    val fuelRate: String = "...",
    val atzInfo: String = "Not Connected",
    val lastUpdateMillis: Long = System.currentTimeMillis(),
    val connectedDeviceName: String? = null
)

class VersahudViewModel(
  private val obdManager: ObdManager,
  private val settingsRepository: SettingsRepository,
  private val bluetoothAdapter: BluetoothAdapter?,
  private val startLoop: Boolean = true
) : ViewModel() {

  private val _uiState = MutableStateFlow(VersahudUiState())
  val uiState: StateFlow<VersahudUiState> = _uiState.asStateFlow()

  init {
    checkAutoConnect()
    if (startLoop) startCoreLogicLoop()
  }

  @SuppressLint("MissingPermission")
  private fun checkAutoConnect() {
    viewModelScope.launch {
      val lastAddress = settingsRepository.lastDeviceAddress.first()
      if (lastAddress != null && bluetoothAdapter?.isEnabled == true) {
        try {
          val device = bluetoothAdapter.getRemoteDevice(lastAddress)
          connectToDevice(device)
        } catch (e: Exception) {
          // Handle failure
        }
      }
    }
  }

  @SuppressLint("MissingPermission")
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
            connectedDeviceName = device.name ?: device.address
          )
        }
      }
    }
  }

  fun disconnect() {
    obdManager.close()
    _uiState.update {
      it.copy(
        isConnected = false,
        currentDestination = AppDestinations.CONNECT,
        connectedDeviceName = null
      )
    }
  }

  fun setDestination(destination: AppDestinations) {
    _uiState.update {
      it.copy(currentDestination = destination, showNav = true)
    }
  }

  fun toggleNav() {
    _uiState.update { it.copy(showNav = !it.showNav) }
  }

  fun hideNav() {
    _uiState.update { it.copy(showNav = false) }
  }

  private fun startCoreLogicLoop() {
    viewModelScope.launch {
      while (true) {
        val connected = obdManager.isConnected()

        if (connected) {
        // Read suspendable sensor values outside the state update block
        val rpm = obdManager.getRPM()
        val speed = obdManager.getSpeed()
        val fuelRateStr = obdManager.getFuelRate()
        val fuelLevelNow = obdManager.getFuelLevel()
        val carNowOn = (rpm ?: 0) > 400
        val now = System.currentTimeMillis()

        _uiState.update { currentState ->
          var nextTripData = currentState.tripData
          var nextDestination = currentState.currentDestination

          // Trip start
          if (carNowOn && !currentState.isCarOn) {
            nextDestination = AppDestinations.DASHBOARD
            nextTripData = startTrip(fuelLevelNow)
          // Trip end
          } else if (!carNowOn && currentState.isCarOn) {
            nextDestination = AppDestinations.SUMMARY
            nextTripData = endTrip(nextTripData, fuelLevelNow)
          }

          // Accumulate while car is on
          if (carNowOn) {
            val dt = (now - currentState.lastUpdateMillis) / 3600000.0 // hours
            if (dt > 0) {
              val rate = parseFuelRateToLph(fuelRateStr)
              nextTripData = calculateNextTripData(nextTripData, speed, rate, dt)
            }
          }

          currentState.copy(
            isConnected = true,
            isCarOn = carNowOn,
            currentSpeed = speed,
            fuelRate = fuelRateStr,
            tripData = nextTripData,
            currentDestination = nextDestination,
            lastUpdateMillis = now
          )
        }
      } else {
        _uiState.update { currentState ->
          // If the connection drops while the car was on, we likely reached destination.
          // Show summary automatically.
          if (currentState.isCarOn) {
            currentState.copy(
              isConnected = false,
              isCarOn = false,
              currentDestination = AppDestinations.SUMMARY,
              connectedDeviceName = null
            )
          } else {
            currentState.copy(
              isConnected = false,
              isCarOn = false,
              connectedDeviceName = null
            )
          }
        }
      }
      delay(1000)
    }
    }
  }

  companion object {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
      initializer {
        val application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!
        val bluetoothManager = application.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        VersahudViewModel(
          obdManager = ObdManager(),
          settingsRepository = SettingsRepository(application),
          bluetoothAdapter = bluetoothManager.adapter
        )
      }
    }
  }
}
