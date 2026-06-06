package com.jefflabonte.versa_hud

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

interface SettingsRepository {
    val lastDeviceAddress: Flow<String?>
    suspend fun saveLastDeviceAddress(address: String)
}

class DataStoreSettingsRepository(private val context: Context) : SettingsRepository {
    private val LAST_DEVICE_ADDRESS = stringPreferencesKey("last_device_address")

    override val lastDeviceAddress: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[LAST_DEVICE_ADDRESS]
        }

    override suspend fun saveLastDeviceAddress(address: String) {
        context.dataStore.edit { preferences ->
            preferences[LAST_DEVICE_ADDRESS] = address
        }
    }
}
