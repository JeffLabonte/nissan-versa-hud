package com.jefflabonte.versa_hud.data.system

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.jefflabonte.versa_hud.domain.system.BluetoothDeviceSource
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Production implementation backed by the system [BluetoothManager].
 * Centralizes all runtime permission checks and suppresses the associated
 * lint warnings in one place.
 */
@Singleton
class AndroidBluetoothDeviceSource @Inject constructor(
    @ApplicationContext private val context: Context
) : BluetoothDeviceSource {

    private val adapter: BluetoothAdapter?
        get() = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private fun hasConnectPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    override fun isEnabled(): Boolean {
        if (!hasConnectPermission()) return false
        return adapter?.isEnabled == true
    }

    @SuppressLint("MissingPermission")
    override fun pairedDevices(): List<BluetoothDevice> {
        if (!hasConnectPermission()) return emptyList()
        return adapter?.bondedDevices?.toList() ?: emptyList()
    }

    override fun getRemoteDevice(address: String): BluetoothDevice? {
        if (!hasConnectPermission()) return null
        return try {
            adapter?.getRemoteDevice(address)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    override fun displayName(device: BluetoothDevice): String? {
        if (!hasConnectPermission()) return null
        return try {
            device.name
        } catch (_: SecurityException) {
            null
        }
    }
}
