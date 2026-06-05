package com.jefflabonte.versa_hud

/**
 * Interface defining mandatory system-level interactions required during vehicle tracking.
 * This abstracts OS services like WakeLocks and is implemented by the dedicated Android Service.
 */
interface SystemLifecycleController {
    fun startTrackingScreenLock()
    fun stopTrackingScreenLock()
}