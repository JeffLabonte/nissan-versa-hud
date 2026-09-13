package com.jefflabonte.versa_hud.domain.usecase

import android.bluetooth.BluetoothDevice
import com.jefflabonte.versa_hud.domain.repository.ObdRepository
import com.jefflabonte.versa_hud.domain.repository.SettingsRepository
import javax.inject.Inject

class ManageConnectionUseCase @Inject constructor(
    private val obdRepository: ObdRepository,
    private val settingsRepository: SettingsRepository
) {
    suspend fun connect(device: BluetoothDevice): Result<String> {
        val result = obdRepository.connect(device)
        if (result.isSuccess) {
            settingsRepository.saveLastDeviceAddress(device.address)
        }
        return result
    }

    fun isConnected(): Boolean = obdRepository.isConnected()

    fun getAtzInfo(): String = obdRepository.getAtzInfo()

    fun close() {
        obdRepository.close()
    }
}
