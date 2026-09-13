package com.jefflabonte.versa_hud.system

import android.util.Log

/**
 * Defines an abstraction layer for managing screen keep-on functionality,
 * decoupling business logic from Android OS details (e.g., WindowManager).
 * This interface allows the dependency to be easily mocked for testing.
 */
interface ScreenKeepOnManager {
    /**
     * Checks if the application currently needs to prevent the screen from turning off.
     */
    fun shouldKeepScreenOn(): Boolean

    /**
     * Requests that the system keeps the screen on, or releases the request if isActive is false.
     * @param isActive true to keep screen on, false otherwise.
     */
    fun requestKeepScreenOn(isActive: Boolean)
}

/**
 * Concrete implementation for Android production use.
 * NOTE: Actual Android OS calls (like WindowManager.isDisplayOn()) must be implemented here.
 */
class RealScreenKeepOnManager : ScreenKeepOnManager {
    private val TAG = "RealScreenKeepOn"

    // In a real app, this would access Context/Activity lifecycle methods.
    override fun shouldKeepScreenOn(): Boolean {
        // TODO: Implement actual check against Android system service status.
        // For now, returning true as a placeholder.
        return true
    }

    override fun requestKeepScreenOn(isActive: Boolean) {
        if (isActive) {
            // TODO: Request keep screen on via WindowManager or similar API.
            Log.d(TAG, "System Call: Keeping screen on.")
        } else {
            // TODO: Release the request to allow normal screen timeout behavior.
            Log.d(TAG, "System Call: Releasing screen keep-on request.")
        }
    }
}

/**
 * Mock implementation for testing purposes.
 * This class should be used in test modules (e.g., androidTest).
 */
class MockScreenKeepOnManager : ScreenKeepOnManager {
    private val TAG = "MockScreenKeepOn"
    var keepOnCalledWith = false
    var callsMade = 0

    override fun shouldKeepScreenOn(): Boolean {
        callsMade++
        // Mock logic: always assume we need it on for testing simplicity
        return true
    }

    override fun requestKeepScreenOn(isActive: Boolean) {
        callsMade++
        keepOnCalledWith = isActive
        Log.d(TAG, "Mock ScreenKeepOnManager called with isActive=$isActive")
    }
}
