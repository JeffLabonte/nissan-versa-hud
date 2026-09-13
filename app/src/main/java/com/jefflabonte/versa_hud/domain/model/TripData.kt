package com.jefflabonte.versa_hud.domain.model

/**
 * Tracks metrics for one continuous trip session. Reset only upon new engine start.
 */
data class TripData(
    val id: Int = 0,
    val isInitialized: Boolean = false,
    val distanceKm: Double = 0.0,
    val fuelConsumedLiters: Double = 0.0,
    val coolantTempStartC: String? = null,
    val coolantTempCurrent: String? = null,
    val fuelLevelStart: Float? = null,
    val fuelLevelCurrent: Float? = null,
    val startTimeMillis: Long? = null,
    val endTimeMillis: Long? = null,
    val lastKnownTimestamp: Long? = null
)
