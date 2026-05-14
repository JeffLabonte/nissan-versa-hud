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

open class SettingsRepository(private val context: Context) {
    private val LAST_DEVICE_ADDRESS = stringPreferencesKey("last_device_address")

    open val lastDeviceAddress: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[LAST_DEVICE_ADDRESS]
        }

    open suspend fun saveLastDeviceAddress(address: String) {
        context.dataStore.edit { preferences ->
            preferences[LAST_DEVICE_ADDRESS] = address
        }
    }
}
