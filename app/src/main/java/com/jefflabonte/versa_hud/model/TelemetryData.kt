package com.jefflabonte.versa_hud.model

import java.util.Date

/**
 * Represents a single, timestamped, and measured telemetry reading.
 * This is the primary immutable Domain Entity used across the application.
 */
data class TelemetryReading(
    val timestampMillis: Long = System.currentTimeMillis(),
    val speedKmh: Int? = null,
    val rpm: Int? = null,
    val fuelLevel: Float? = null, // 0.0 to 1.0 range assumed
    val fuelRateLph: Double? = null,
    val coolantTempC: Int? = null,
    val coolantTempStartC: Int? = null,
    val roundTripLatencyMs: Long? = null // NEW: Crucial for Phase 1 requirement
)

/**
 * Represents the result of a single OBD command execution attempt.
 * This combines raw data and timing information.
 */
data class ObdReadResult(
    val success: Boolean,
    val errorMessage: String?,
    val reading: TelemetryReading? = null
)
