package com.jefflabonte.versa_hud.util

/**
 * Utility object for converting raw sensor values into standardized units.
 */
object UnitConversionUtility {

    /**
     * Converts raw speed value (assumed to be in m/s) to Kilometers per Hour (KM/H).
     * Formula: Speed (m/s) * 3.6 = Speed (km/h)
     * @param rawSpeed The raw speed measurement in meters per second (m/s).
     * @return The speed converted to KM/H, rounded to two decimal places.
     */
    fun convertSpeedToKmh(rawSpeed: Double): Double {
        // Conversion factor: 1 m/s = 3.6 km/h
        return String.format("%.2f", rawSpeed * 3.6).toDouble()
    }

    /**
     * Converts raw latency value (assumed to be in milliseconds, but perhaps needs scaling or clamping)
     * For this exercise, we assume the raw value is already a representation of time that should be treated as milliseconds.
     * If the raw value was different (e.g., microseconds), conversion would happen here.
     * We'll implement a placeholder for potential future complex conversions, but return the raw value cast to Double 
     * and ensure it's non-negative, fulfilling the millisecond requirement directly.
     * @param rawLatency The raw latency measurement.
     * @return The latency in milliseconds (ms), ensuring non-negativity.
     */
    fun convertLatencyToMs(rawLatency: Long): Double {
        // Assuming 'rawLatency' is already conceptually close to ms, we just ensure it's positive and cast correctly.
        // If the raw unit were microseconds, conversion would be rawLatency / 1000.0
        return Math.max(0.0, rawLatency.toDouble())
    }
}