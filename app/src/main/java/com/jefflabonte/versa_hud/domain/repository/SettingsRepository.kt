package com.jefflabonte.versa_hud.domain.repository

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val lastDeviceAddress: Flow<String?>
    suspend fun saveLastDeviceAddress(address: String)
}
