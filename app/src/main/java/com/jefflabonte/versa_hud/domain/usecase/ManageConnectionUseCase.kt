package com.jefflabonte.versa_hud.domain.usecase

import android.bluetooth.BluetoothDevice
import com.jefflabonte.versa_hud.domain.repository.ObdRepository
import com.jefflabonte.versa_hud.domain.repository.SettingsRepository
import com.jefflabonte.versa_hud.domain.system.BluetoothDeviceSource
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class ManageConnectionUseCase @Inject constructor(
    private val obdRepository: ObdRepository,
    private val settingsRepository: SettingsRepository,
    private val bluetoothDeviceSource: BluetoothDeviceSource
) {
    suspend fun connect(device: BluetoothDevice): Result<String> {
        val result = obdRepository.connect(device)
        if (result.isSuccess) {
            settingsRepository.saveLastDeviceAddress(device.address)
        }
        return result
    }

    /** Resolves the last successfully connected device, or null when none saved. */
    suspend fun getSavedDevice(): BluetoothDevice? {
        val address = settingsRepository.lastDeviceAddress.first() ?: return null
        return bluetoothDeviceSource.getRemoteDevice(address)
    }

    fun isConnected(): Boolean = obdRepository.isConnected()

    fun getAtzInfo(): String = obdRepository.getAtzInfo()

    suspend fun close() {
        obdRepository.close()
    }
}
