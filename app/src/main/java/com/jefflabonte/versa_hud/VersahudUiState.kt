package com.jefflabonte.versa_hud

/**
 * The single source of truth for the UI state displayed on Dashboard/Summary screens.
 */
data class VersahudUiState(
    val currentDestination: AppDestinations = AppDestinations.CONNECT,
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val isCarOn: Boolean = false,
    val tripData: TripData = TripData(),
    val showNav: Boolean = true,
    val currentSpeed: Int? = null,
    val fuelRate: String = "...",
    val atzInfo: String = "Not Connected",
    val coolantTemp: String = "--",
    val lastUpdateMillis: Long = System.currentTimeMillis(),
    val connectedDeviceName: String? = null,
    val accumulatedDistanceKm: Double = 0.0
)

/**
 * Encapsulates all data required specifically for the Dashboard screen.
 */
data class DashboardContext(
    val speed: Int?,
    val lastUpdateMillis: Long,
    val isConnected: Boolean,
    val connectedDeviceName: String?
)

/**
 * Tracks metrics for one continuous trip session. Reset upon transition to SUMMARY state.
 */
data class TripData(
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
