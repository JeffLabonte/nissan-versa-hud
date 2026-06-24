package com.jefflabonte.versa_hud.domain.model

import org.junit.Assert.*
import org.junit.Test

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
        assertEquals(12.5, summary.totalDistanceKm, 0.0001)
        assertEquals(2.3, summary.fuelConsumedLiters, 0.0001)
        assertEquals(95f, summary.avgCoolantTempCelsius, 0.01f)
        assertEquals(90f, summary.minCoolantTempCelsius, 0.01f)
        assertEquals(100f, summary.maxCoolantTempCelsius, 0.01f)
    }
}
