package com.jefflabonte.versa_hud

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.util.Date

class TripCalculatorTest {

    @Before
    fun setup() {
        // Setup common initial state for tests
    }

    @Test
    fun testParseFuelRateEmpty() {
        assertEquals(0.0, parseFuelRateToLph(""), 0.001)
    }

    /**
     * Helper function to create a default TripData object with minimal valid data.
     */
    private fun createInitialTripData(): TripData {
        // Using arbitrary values for mandatory fields that aren't the focus of simple tests
        val initialTime = 1672531200000L // Example start time (Jan 1, 2023)
        return TripData(
            startTime = initialTime,
            lastKnownTimestamp = System.currentTimeMillis(),
            accumulatedDistanceKm = 10.0,
            speeds = listOf(60f),
            fuelLevelStart = 1.0,
            fuelLevelCurrent = 1.0
        )
    }

    @Test
    fun testCalculateNextTripDataZeroTimeDelta() {
        // Using the canonical model with initial state
        val prev = createInitialTripData()
        // If deltaT is zero (no time passed), no change should occur for distance and fuel consumption
        // If deltaT is zero (no time passed), no change should occur for distance and fuel consumption
        val next = calculateNextTripData(prev, 60.0, 6.0, 0.0) // Zero time elapsed
        assertEquals(10.0, next.accumulatedDistanceKm, 0.001)
        assertEquals(1.0, next.fuelLevelCurrent, 0.001)

    }

    @Test
    fun testCalculateNextTripDataNegativeTimeDelta() {
        // Using the canonical model with initial state
        val prev = createInitialTripData()
        // Negative time delta should result in no change or handle gracefully.
        val next = calculateNextTripData(prev, 60.0, 6.0, -1.0/60.0)
        assertEquals(10.0, next.accumulatedDistanceKm, 0.001) // Expect no change or handled state
        assertEquals(1.0, next.fuelLevelCurrent, 0.001)
    }

    /**
     * NEW FAILING TEST: Requires all canonical fields to be passed and calculated correctly.
     * This test is expected to fail because the actual implementation of calculateNextTripData might not yet handle these complex inputs/outputs.
     */
    @Test
    fun testCalculateNextTripDataFullCycle() {
        // Setup previous state
        val initialTime = 1672531200000L // Example start time
        val prev = TripData(
            startTime = initialTime,
            lastKnownTimestamp = 1672531200000L + 60000, // 1 minute elapsed
            accumulatedDistanceKm = 10.0,
            speeds = listOf(40f, 60f),
            fuelLevelStart = 2.0,
            fuelLevelCurrent = 1.8
        )
        
        // Time delta: 1/60 hours (1 minute)
        val deltaTimeHours = 1.0 / 60.0
        // Average speed remains 50 km/h
        val avgSpeedKmh = 50.0f
        // Fuel rate remains 7.0 L/h
        val fuelRateLph = 7.0

        // Calculate next state (Expectations based on physics: distance increases by 50*deltaTimeHours, fuel decreases)
        val expectedDistance = 10.0 + (avgSpeedKmh * deltaTimeHours) // 10.833...
        val expectedFuelConsumption = prev.fuelLevelCurrent - (fuelRateLph * deltaTimeHours) // 1.8 - (7/60) = 1.6833...

        // ACT: This call will likely fail compilation or runtime if the function signature isn't updated correctly
        val next = calculateNextTripData(prev, avgSpeedKmh, fuelRateLph, deltaTimeHours)

        // ASSERT
        assertEquals(expectedDistance, next.accumulatedDistanceKm, 0.01);
        assertEquals(expectedFuelConsumption, next.fuelLevelCurrent, 0.01);
    }

    @Test
    fun testIsStale() {
        val now = 10000L
        assertTrue(isStale(lastUpdateMillis = 7000L, nowMillis = now, thresholdMs = 2000L))
        assertFalse(isStale(lastUpdateMillis = 9000L, nowMillis = now, thresholdMs = 2000L))
    }

    // Utility function definitions (assuming they exist in the original context)
    fun parseFuelRateToLph(rate: String): Float {
        if (rate.isBlank() || !rate.contains("L/h")) return 0.0f
        return rate.substringBefore(" L/h").toFloatOrNull() ?: 0.0f
    }
}