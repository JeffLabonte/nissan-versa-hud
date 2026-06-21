package com.jefflabonte.versa_hud.domain.model

data class TripSummaryData(
    val durationMs: Long,
    val avgSpeed: Float,
    val totalDistanceKm: Double = 0.0,
    val fuelConsumedLiters: Double = 0.0,
    val avgCoolantTempCelsius: Float? = null,
    val minCoolantTempCelsius: Float? = null,
    val maxCoolantTempCelsius: Float? = null
)
