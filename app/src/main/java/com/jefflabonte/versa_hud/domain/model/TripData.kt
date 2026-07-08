package com.jefflabonte.versa_hud.domain.model

/**
 * Canonical data model for trip tracking, serving as a single source of truth
 * for all parameters used across the application (HUD, services, etc.).
 */
data class TripData(
    // Core Time Tracking
    val startTime: Long = 0L,              // Timestamp when the current trip started (milliseconds)
    val lastKnownTimestamp: Long = 0L,     // Timestamp of the last data point received (milliseconds)

    // Distance and Speed
    val accumulatedDistanceKm: Float = 0.0f, // Total distance covered since startTime (kilometers)
    val speeds: List<Float> = emptyList(),       // History/list of recorded speed measurements (km/h)

    // Fuel Tracking
    val fuelLevelStart: Float = 0.0f,     // Starting fuel level for the current trip (liters)
    val fuelLevelCurrent: Float = 0.0f    // Current estimated fuel level (liters)
)