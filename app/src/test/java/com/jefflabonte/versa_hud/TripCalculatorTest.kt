package com.jefflabonte.versa_hud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TripCalculatorTest {

    @Test
    fun testParseFuelRateToLph() {
        assertEquals(5.2, parseFuelRateToLph("5.2 L/h"), 0.001)
        assertEquals(10.0, parseFuelRateToLph("10 L/h"), 0.001)
        assertEquals(0.0, parseFuelRateToLph("Invalid"), 0.001)
    }

    @Test
    fun testCalculateNextTripData() {
        val prev = TripData(distanceKm = 10.0, fuelConsumedLiters = 1.0)
        // 60 km/h for 1 minute (1/60 hours)
        // Distance += 60 * (1/60) = 1.0 km -> 11.0 km
        // Fuel += 6.0 * (1/60) = 0.1 L -> 1.1 L
        val next = calculateNextTripData(prev, 60, 6.0, 1.0/60.0)

        assertEquals(11.0, next.distanceKm, 0.001)
        assertEquals(1.1, next.fuelConsumedLiters, 0.001)
    }

    @Test
    fun testIsStale() {
        val now = 10000L
        assertTrue(isStale(lastUpdateMillis = 7000L, nowMillis = now, thresholdMs = 2000L))
        assertFalse(isStale(lastUpdateMillis = 9000L, nowMillis = now, thresholdMs = 2000L))
    }
}
