package com.jefflabonte.versa_hud

import com.jefflabonte.versa_hud.domain.model.TripData

/**
 * Explicit states for the OBD-II connection.
 */
enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    STALE,      // Physical link is up, but no data received recently
    CONNECTED,  // Physical link is up and receiving fresh data
    OFFLINE,    // Unexpected link loss during an active trip; auto-reconnecting
    RECONNECT_STOPPED // Reconnect is no longer running and needs user action
}

enum class ConnectionFailure {
    PAIRING,
    TIMEOUT,
    ADAPTER,
    UNKNOWN
}

enum class CollectionLoadStatus {
    LOADING,
    LOADED,
    ERROR
}

/**
 * UI-facing model for a paired Bluetooth device. Keeps framework types
 * (BluetoothDevice) out of the composable layer.
 */
data class DeviceUi(
    val address: String,
    val name: String?
) {
    val displayName: String get() = name ?: "Unknown Device"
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
    val atzInfo: String = "Not Connected",
    val connectionFailure: ConnectionFailure? = null,
    val lastUpdateMillis: Long = System.currentTimeMillis(),
    val obdProtocolLatencyMs: Long? = null,
    val connectedDeviceName: String? = null,
    val permissionsChecked: Boolean = false,
    val startupInitializationComplete: Boolean = false,
    val permissionsGranted: Boolean = false,
    val bluetoothEnabled: Boolean = true,
    val pairedDevices: List<DeviceUi> = emptyList(),
    val pairedDevicesLoadStatus: CollectionLoadStatus = CollectionLoadStatus.LOADING,
    val pairedDevicesLoadError: Boolean = false,
    val fuelTankCapacityLiters: Double? = null
) {
    val isStartupReady: Boolean
        get() = permissionsChecked && startupInitializationComplete
    val isConnected: Boolean get() = connectionStatus == ConnectionStatus.CONNECTED || connectionStatus == ConnectionStatus.STALE
    val isConnecting: Boolean get() = connectionStatus == ConnectionStatus.CONNECTING
    val isReconnectRecoveryVisible: Boolean
        get() = connectionStatus == ConnectionStatus.OFFLINE ||
            connectionStatus == ConnectionStatus.RECONNECT_STOPPED
}

/**
 * Encapsulates all data required specifically for the Dashboard screen.
 */
data class DashboardContext(
    val speed: Int?,
    val lastUpdateMillis: Long,
    val obdProtocolLatencyMs: Long?,
    val connectionStatus: ConnectionStatus,
    val connectedDeviceName: String?,
    val tripData: TripData
)
