package com.jefflabonte.versa_hud.data

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import com.jefflabonte.versa_hud.domain.repository.ObdDataRepository
import com.jefflabonte.versa_hud.model.TelemetryReading
import com.jefflabonte.versa_hud.util.UnitConversionUtility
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
    override fun observeRawTelemetry(): Flow<TelemetryReading> =
        _rawTelemetryFlow.asStateFlow() as Flow<TelemetryReading>

    /**
     * Simulates receiving raw sensor data (e.g., from a BLE callback) and converts it
     * into the domain model using UnitConversionUtility.
     * @param rawSpeedMps Raw speed in meters per second (m/s).
     * @param rawLatencyUs Raw round-trip latency in microseconds ($\mu s$).
     */
    suspend fun processRawTelemetry(rawSpeedMps: Double, rawLatencyUs: Long) {
        // 1. Convert units using the utility object
        val speedKmh = UnitConversionUtility.convertSpeedToKmh(rawSpeedMps).toInt()
        val latencyMs = (rawLatencyUs / 1000L) // Convert micro to milli-seconds for simplicity here

        // 2. Create and emit the converted TelemetryReading
        val reading = TelemetryReading(
            speedKmh = speedKmh,
            roundTripLatencyMs = latencyMs
        )

        _rawTelemetryFlow.value = reading
    }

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
