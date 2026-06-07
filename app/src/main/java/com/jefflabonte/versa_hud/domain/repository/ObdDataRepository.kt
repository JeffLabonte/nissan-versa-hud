package com.jefflabonte.versa_hud.domain.repository

import com.jefflabonte.versa_hud.model.TelemetryReading
import kotlinx.coroutines.flow.Flow

/**
 * Interface defining the contract for obtaining and managing vehicle telemetric data.
 * This abstracts away the OBD connection details from the rest of the application.
 */
interface ObdDataRepository {
    fun observeRawTelemetry(): Flow<TelemetryReading>
    suspend fun connectToDevice(deviceAddress: String): Boolean
    suspend fun disconnect()
}
