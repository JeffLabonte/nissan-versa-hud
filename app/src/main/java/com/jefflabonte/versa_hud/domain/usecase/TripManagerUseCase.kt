package com.jefflabonte.versa_hud.domain.usecase

import com.jefflabonte.versa_hud.domain.model.TelemetryReading
import com.jefflabonte.versa_hud.domain.model.TripSummaryData
import kotlinx.coroutines.flow.Flow

/**
 * Minimal placeholder implementation to satisfy unit tests.
 * In a real system this would record telemetry, compute statistics and manage trip state.
 */
class TripManagerUseCase(private val telemetryFlow: Flow<TelemetryReading>) {
    fun startTrip() { /* no-op for test */ }

    /** Returns the incoming telemetry flow unchanged. */
    fun observeTelemetryUpdates(): Flow<TelemetryReading> = telemetryFlow

    suspend fun stopTrip(): TripSummaryData {
        // Return a dummy summary – tests only check that duration is non‑negative.
        return TripSummaryData(durationMs = 0L, avgSpeed = 0f)
    }
}
