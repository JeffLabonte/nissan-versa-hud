package com.jefflabonte.versa_hud.data

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager

/**
 * Utility class to manage persistent storage for simple key-value pairs,
 * specifically for connection metadata like the last connected MAC address.
 */
class SharedPreferencesManager(context: Context) {

    private val prefs: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
    private val MAC_ADDRESS_KEY = "last_connected_mac"

    /**
     * Saves the given MAC address to persistent storage.
     */
    fun saveMacAddress(macAddress: String?) {
        if (macAddress == null) {
            prefs.edit().remove(MAC_ADDRESS_KEY).apply()
            return
        }
        prefs.edit().putString(MAC_ADDRESS_KEY, macAddress).apply()
    }

    /**
     * Retrieves the last saved MAC address.
     * @return The stored MAC address, or null if none is found.
     */
    fun loadMacAddress(): String? {
        return prefs.getString(MAC_ADDRESS_KEY, null)
    }
}