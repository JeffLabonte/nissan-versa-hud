package com.jefflabonte.versa_hud.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TelemetryReadingTest {
    @Test
    fun `can create reading with all fields`() {
        val reading = TelemetryReading(
            timestampMs = 123456L,
            speed = 50f,
            coolantTempCelsius = 90f,
            fuelLevelLiters = 10f
        )
        assertEquals(123456L, reading.timestampMs)
        assertEquals(50f, reading.speed)
        assertEquals(90f, reading.coolantTempCelsius)
        assertEquals(10f, reading.fuelLevelLiters)
    }
}
