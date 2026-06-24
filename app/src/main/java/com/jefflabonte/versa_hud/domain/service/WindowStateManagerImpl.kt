package com.jefflabonte.versa_hud.domain.service

import kotlinx.coroutines.flow.Flow

/**
 * Interface defining interactions with Android System services related to system state,
 * such as screen visibility/power management. Decouples business logic from OS details (e.g., WindowManager).
 */
interface WindowStateManager {
    fun startKeepOn() // Activates keep-on-screen mode or similar system setting
    fun clearKeepOn() // Clears the keep-on-screen mode and restores normal behavior

    // Add other related state management methods here (e.g., checkPowerStatus())
}
