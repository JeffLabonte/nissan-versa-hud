package com.jefflabonte.versa_hud.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jefflabonte.versa_hud.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

internal fun validateFuelTankCapacityLiters(capacityLiters: Double?) {
    require(
        capacityLiters == null ||
            (capacityLiters.isFinite() && capacityLiters > 0.0)
    ) {
        "Fuel tank capacity must be finite and greater than zero"
    }
}

@Singleton
class DataStoreSettingsRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) : SettingsRepository {

    private val LAST_DEVICE_ADDRESS = stringPreferencesKey("last_device_address")
    private val FUEL_TANK_CAPACITY_LITERS = doublePreferencesKey("fuel_tank_capacity_liters")

    override val lastDeviceAddress: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[LAST_DEVICE_ADDRESS]
        }

    override val fuelTankCapacityLiters: Flow<Double?> = context.dataStore.data
        .map { preferences ->
            preferences[FUEL_TANK_CAPACITY_LITERS]
        }

    override suspend fun saveLastDeviceAddress(address: String) {
        context.dataStore.edit { preferences ->
            preferences[LAST_DEVICE_ADDRESS] = address
        }
    }

    override suspend fun saveFuelTankCapacityLiters(capacityLiters: Double?) {
        validateFuelTankCapacityLiters(capacityLiters)

        context.dataStore.edit { preferences ->
            if (capacityLiters == null) {
                preferences.remove(FUEL_TANK_CAPACITY_LITERS)
            } else {
                preferences[FUEL_TANK_CAPACITY_LITERS] = capacityLiters
            }
        }
    }
}
