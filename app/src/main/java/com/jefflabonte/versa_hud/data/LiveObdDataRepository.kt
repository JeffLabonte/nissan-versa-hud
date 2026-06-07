package com.jefflabonte.versa_hud.data

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import com.jefflabonte.versa_hud.domain.repository.ObdDataRepository
import com.jefflabonte.versa_hud.model.TelemetryReading
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Concrete implementation of ObdDataRepository. This class handles the low-level communication
 * with the physical OBD adapter and is responsible for translating raw bytes/packets into TelemetryReading.
 */
class LiveObdDataRepository(
    private val bluetoothManager: BluetoothManager,
    private val adapter: BluetoothAdapter,
    private val sharedPreferencesManager: SharedPreferencesManager // Inject the new manager
) : ObdDataRepository {

    // Mock implementation placeholder - actual logic uses BluetoothGattService callbacks
    private val _rawTelemetryFlow = MutableStateFlow<TelemetryReading?>(null)
    @Suppress("UNCHECKED_CAST")
    override fun observeRawTelemetry(): Flow<TelemetryReading> = _rawTelemetryFlow.asStateFlow() as Flow<TelemetryReading>

    override suspend fun connectToDevice(deviceAddress: String): Boolean {
        // TODO: Implement actual BLE connection logic here (BluetoothGatt callbacks).
        println("MOCK: Attempting to connect to $deviceAddress...")
        delay(1000) // Simulate connection time

        if (true /* Assuming success for the refactoring phase */) {
            sharedPreferencesManager.saveMacAddress(deviceAddress) // <--- New logic: Save MAC address
            return true
        }
        return false
    }

    override suspend fun disconnect() {
        // TODO: Implement actual BLE disconnection logic here.
        println("MOCK: Disconnecting from OBD adapter.")
    }
}
