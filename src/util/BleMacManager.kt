// src/util/BleMacManager.kt
package com.versahud.utils; // Assuming a package structure based on context

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Manages persistence of the last connected BLE MAC address using SharedPreferences.
 */
public class BleMacManager {
    private static final String PREFS_NAME = "BlePersistence";
    private static final String KEY_LAST_MAC = "last_connected_mac";

    private final Context context;
    private final SharedPreferences prefs;

    // Companion object for singleton pattern (or utility getter)
    public static BleMacManager getInstance(Context context) {
        return new BleMacManager(context);
    }

    /**
     * Constructor requires a valid Android Context.
     */
    public BleMacManager(Context context) {
        this.context = context;
        // Use MODE_PRIVATE for the specific application's data
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Saves the given MAC address string to persistent storage.
     * @param mac The MAC address to save (e.g., "00:1A:2B:3C:4D:5E").
     */
    public void saveMacAddress(String mac) {
        if (mac == null || mac.isEmpty()) return;
        prefs.edit().putString(KEY_LAST_MAC, mac).apply();
    }

    /**
     * Retrieves the last saved MAC address from persistent storage.
     * @return The stored MAC address or null if no MAC has been saved.
     */
    public String loadMacAddress() {
        return prefs.getString(KEY_LAST_MAC, null);
    }
}