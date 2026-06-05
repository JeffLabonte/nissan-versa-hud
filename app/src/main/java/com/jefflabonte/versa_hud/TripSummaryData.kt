package com.jefflabonte.versa_hud

/**
 * Data class holding all calculated metrics after a completed trip, 
 * used for display on the summary screen.
 */
data class TripSummaryData(
    val totalDistanceKm: Float, // Total distance in Kilometers
    val averageSpeed: String,   // Formatted string (e.g., "65 km/h")
    val tripDuration: String,   // Formatted time (e.g., "02:30:15")
    val fuelUsedLiters: Float,  // Estimated fuel consumption in Liters
    val minCoolantTemp: String, // Min temperature (°C)
    val maxCoolantTemp: String, // Max temperature (°C)
    val averageCoolantTemp: String // Average temperature (°C)
)