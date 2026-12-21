package com.jefflabonte.versa_hud.domain.repository

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val lastDeviceAddress: Flow<String?>
    val fuelTankCapacityLiters: Flow<Double?>
    suspend fun saveLastDeviceAddress(address: String)
    suspend fun saveFuelTankCapacityLiters(capacityLiters: Double?)
}
