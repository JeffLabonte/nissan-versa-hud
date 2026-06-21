package com.jefflabonte.versa_hud.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TripSummaryDataTest {
    @Test
    fun `can create summary with all fields`() {
        val summary = TripSummaryData(
            durationMs = 60000L,
            avgSpeed = 80f,
            totalDistanceKm = 12.5,
            fuelConsumedLiters = 2.3,
            avgCoolantTempCelsius = 95f,
            minCoolantTempCelsius = 90f,
            maxCoolantTempCelsius = 100f
        )
        assertEquals(60000L, summary.durationMs)
        assertEquals(80f, summary.avgSpeed)
        assertEquals(12.5, summary.totalDistanceKm)
        assertEquals(2.3, summary.fuelConsumedLiters)
        assertEquals(95f, summary.avgCoolantTempCelsius)
        assertEquals(90f, summary.minCoolantTempCelsius)
        assertEquals(100f, summary.maxCoolantTempCelsius)
    }
}
