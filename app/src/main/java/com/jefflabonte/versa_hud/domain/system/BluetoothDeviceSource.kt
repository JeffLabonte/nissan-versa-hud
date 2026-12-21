package com.jefflabonte.versa_hud.domain.system

import android.bluetooth.BluetoothDevice

/**
 * Domain-facing abstraction over system Bluetooth so presentation logic
 * never touches [android.bluetooth.BluetoothManager] or raw permissions.
 */
interface BluetoothDeviceSource {
    /** Whether the system Bluetooth adapter is currently enabled. */
    fun isEnabled(): Boolean

    /** Paired devices visible to this app (empty when permission is missing). */
    fun pairedDevices(): List<BluetoothDevice>

    /** Resolves a previously saved MAC address to a device, or null. */
    fun getRemoteDevice(address: String): BluetoothDevice?

    /** Human-readable device name, or null when unavailable/permission missing. */
    fun displayName(device: BluetoothDevice): String?
}
