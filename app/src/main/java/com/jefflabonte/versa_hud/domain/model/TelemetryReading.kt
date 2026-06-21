package com.jefflabonte.versa_hud.domain.model

data class TelemetryReading(
    val timestampMs: Long = 0L,
    val speed: Float,
    val coolantTempCelsius: Float = 0f,
    val fuelLevelLiters: Float = 0f
)
