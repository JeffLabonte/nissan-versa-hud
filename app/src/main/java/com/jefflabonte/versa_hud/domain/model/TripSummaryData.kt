package com.jefflabonte.versa_hud.domain.model

/**
 * Data class holding all calculated metrics after a completed trip,
 * used for display on the summary screen.
 */
data class TripSummaryData(
    val totalDistanceKm: Float,
    val averageSpeed: String,
    val tripDuration: String,
    val fuelUsedLiters: Float,
    val minCoolantTemp: String,
    val maxCoolantTemp: String,
    val averageCoolantTemp: String
)
