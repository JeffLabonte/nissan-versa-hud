package com.jefflabonte.versa_hud

import android.content.Context
import android.os.PowerManager
import android.util.Log

/**
 * Service responsible for managing low-level system hardware states, like screen locking.
 * This class MUST be implemented within a proper Android Service and requires appropriate permissions (e.g., WAKE_LOCK).
 */
class TrackingService(private val context: Context) : SystemLifecycleController {

    private var screenLockActive = false
    private var wakeLock: PowerManager.WakeLock? = null

    /**
     * Attempts to keep the screen awake and prevent accidental touch input while tracking.
     */
    override fun startTrackingScreenLock() {
        if (screenLockActive) return

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        // Using SCREEN_BRIGHT_WAKE_LOCK and ACQUIRE_CAUSES_WAKEUP to keep the screen on.
        // SCREEN_BRIGHT_WAKE_LOCK is deprecated but still the standard way for Services to keep screen on.
        // For Activities, use WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON.
        wakeLock = powerManager.newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
            "versahud:TrackingService"
        ).apply {
            // Provide a timeout for safety as recommended by Lint
            acquire(10 * 60 * 1000L /* 10 minutes */)
        }
        screenLockActive = true
        Log.i("TrackingService", "Screen tracking lock ACQUIRED.")
    }

    /**
     * Releasing the system resource and allowing user interaction/sleep cycles to resume.
     */
    override fun stopTrackingScreenLock() {
        if (!screenLockActive) return

        wakeLock?.let {
            if (it.isHeld) {
                it.release()
            }
        }
        wakeLock = null
        screenLockActive = false
        Log.i("TrackingService", "Screen tracking lock RELEASED.")
    }
}
