package com.jefflabonte.versa_hud

import com.jefflabonte.versa_hud.domain.model.TripData

/**
 * Explicit states for the OBD-II connection.
 */
enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    STALE,      // Physical link is up, but no data received recently
    CONNECTED   // Physical link is up and receiving fresh data
}

/**
 * The single source of truth for the UI state displayed on Dashboard/Summary screens.
 */
data class VersahudUiState(
    val currentDestination: AppDestinations = AppDestinations.CONNECT,
    val connectionStatus: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val isCarOn: Boolean = false,
    val tripData: TripData = TripData(),
    val showNav: Boolean = true,
    val currentSpeed: Int? = null,
    val fuelRate: String = "...",
    val atzInfo: String = "Not Connected",
    val coolantTemp: String = "--",
    val lastUpdateMillis: Long = System.currentTimeMillis(),
    val obdProtocolLatencyMs: Long? = null,
    val connectedDeviceName: String? = null,
    val accumulatedDistanceKm: Double = 0.0
) {
    val isConnected: Boolean get() = connectionStatus == ConnectionStatus.CONNECTED || connectionStatus == ConnectionStatus.STALE
    val isConnecting: Boolean get() = connectionStatus == ConnectionStatus.CONNECTING
}

/**
 * Encapsulates all data required specifically for the Dashboard screen.
 */
data class DashboardContext(
    val speed: Int?,
    val lastUpdateMillis: Long,
    val obdProtocolLatencyMs: Long?,
    val connectionStatus: ConnectionStatus,
    val connectedDeviceName: String?
)
