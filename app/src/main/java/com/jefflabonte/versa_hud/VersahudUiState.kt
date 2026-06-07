package com.jefflabonte.versa_hud

import androidx.compose.ui.graphics.Color

/**
 * The single source of truth for the UI state displayed on Dashboard/Summary screens.
 */
data class VersahudUiState(
    val currentDestination: AppDestinations = AppDestinations.CONNECT,
    val isConnected: Boolean = false,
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
 * Tracks metrics for one continuous trip session. Reset upon transition to SUMMARY state.
 */
data class TripData(
    val distanceKm: Double = 0.0,
    val fuelConsumedLiters: Double = 0.0,
    val coolantTempStartC: String? = null,
    val coolantTempCurrent: String? = null,
    val fuelLevelStart: Float? = null,
    val fuelLevelCurrent: Float? = null,
    val lastKnownTimestamp: Long = System.currentTimeMillis()
)