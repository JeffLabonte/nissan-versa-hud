package com.jefflabonte.versa_hud.model

/**
 * Simple DTO representing a single trip’s aggregate telemetry.
 * The fields are intentionally minimal; additional metrics can be added later.
 */

data class TripData(
    /** Total distance covered during the trip, in kilometres */
    val distanceKm: Double = 0.0,

    /** Average speed over the entire trip (km/h). May be null if no data yet */
    val avgSpeedKmh: Double? = null,

    /** Total duration of the trip in seconds */
    val totalTimeSeconds: Long = 0L
)
