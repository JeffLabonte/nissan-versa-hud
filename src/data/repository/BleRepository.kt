package com.versahud.data.repository;

import android.content.Context;
// Assuming BleMacManager is available from src/util
import com.versahud.utils.BleMacManager; 

/**
 * Repository handling the core BLE connection logic and state management,
 * including persistence of the last connected device MAC.
 */
public class BleRepository {
    private final Context context;
    private final BleMacManager macManager;
    
    // Internal state tracking for demonstration/testing purposes
    private String lastConnectedMac = null; 

    /**
     * Initializes the repository, requiring an Android Context to access preferences.
     */
    public BleRepository(Context context) {
        this.context = context;
        // Initialize MAC manager with the application context
        this.macManager = BleMacManager.getInstance(context);
    }

    /**
     * Attempts to set the last connected MAC address and persists it.
     * @param mac The new MAC address.
     */
    public void setLastConnectedMac(String mac) {
        if (mac == null || mac.isEmpty()) return;
        // 1. Update local state
        this.lastConnectedMac = mac;
        // 2. Persist using BleMacManager
        macManager.saveMacAddress(mac);
    }

    /**
     * Loads the last known MAC address from persistence upon initialization.
     * @return The stored MAC address or null if none is found.
     */
    public String getLastConnectedMac() {
        String persistentMac = macManager.loadMacAddress();
        // If a persistent value exists, we use it (and optionally update local state)
        this.lastConnectedMac = persistentMac;
        return this.lastConnectedMac != null ? this.lastConnectedMac : persistentMac;
    }

    /**
     * Placeholder for the actual BLE connection stream logic (e.g., Flow<BlePacket>).
     */
    public void connectAndStreamData() {
        // TODO: Implement real Bluetooth scanning and data streaming here.
        System.out.println("BLE Repository: Initiating connection sequence...");
    }
}