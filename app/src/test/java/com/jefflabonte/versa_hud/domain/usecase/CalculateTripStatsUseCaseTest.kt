package com.jefflabonte.versa_hud.domain.usecase

import com.jefflabonte.versa_hud.domain.model.ObdMetrics
import com.jefflabonte.versa_hud.domain.model.TripData
import com.jefflabonte.versa_hud.domain.model.TripTransition
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CalculateTripStatsUseCaseTest {

    private val useCase = CalculateTripStatsUseCase()

    @Test
    fun `start trip when engine starts`() {
        val metrics = ObdMetrics(rpm = 1000, speed = 0, fuelLevel = 50f)
        val currentState = TripData()
        val now = 1000L

        val result = useCase.calculateNextTripState(
            metrics = metrics,
            currentState = currentState,
            lastUpdateMillis = 0,
            now = now,
            isCarOn = false
        )

        assertEquals(TripTransition.STARTED, result.transition)
        assertTrue(result.tripData.isInitialized)
        assertEquals(now, result.tripData.startTimeMillis)
        assertEquals(50f, result.tripData.fuelLevelStart)
        assertEquals(50f, result.tripData.fuelLevelCurrent)
    }

    @Test
    fun `end trip when engine stops`() {
        val initialTrip = TripData(
            isInitialized = true,
            distanceKm = 12.0,
            startTimeMillis = 1000L,
            lastKnownTimestamp = 2000L
        )

        val result = useCase.calculateNextTripState(
            metrics = ObdMetrics(rpm = 0, speed = 0),
            currentState = initialTrip,
            lastUpdateMillis = 2000L,
            now = 3000L,
            isCarOn = true
        )

        assertEquals(TripTransition.ENDED, result.transition)
        assertEquals(3000L, result.tripData.endTimeMillis)
        assertEquals(12.0, result.tripData.distanceKm, 0.001)
    }

    @Test
    fun `accumulate distance when engine is running`() {
        val startTime = 1000L
        val lastUpdate = 2000L
        val now = 3000L // 1 second gap

        val initialTrip = TripData(
            isInitialized = true,
            distanceKm = 10.0,
            startTimeMillis = startTime,
            lastKnownTimestamp = lastUpdate
        )

        val metrics = ObdMetrics(rpm = 2000, speed = 3600) // 3600 km/h = 1 km/s

        val result = useCase.calculateNextTripState(
            metrics = metrics,
            currentState = initialTrip,
            lastUpdateMillis = lastUpdate,
            now = now,
            isCarOn = true
        )

        // 1 second at 3600 km/h is 1 km.
        // dtHours = 1000 / 3600000 = 1/3600
        // distance = 3600 * (1/3600) = 1.0 km
        assertNull(result.transition)
        assertEquals(11.0, result.tripData.distanceKm, 0.001)
    }

    @Test
    fun `skip accumulation when gap exceeds max gap`() {
        val initialTrip = TripData(
            isInitialized = true,
            distanceKm = 10.0,
            startTimeMillis = 1000L,
            lastKnownTimestamp = 2000L
        )

        val metrics = ObdMetrics(rpm = 2000, speed = 3600)

        val result = useCase.calculateNextTripState(
            metrics = metrics,
            currentState = initialTrip,
            lastUpdateMillis = 2000L,
            now = 2000L + CalculateTripStatsUseCase.MAX_ACCUMULATION_GAP_MS + 1L,
            isCarOn = true
        )

        assertNull(result.transition)
        // Totals preserved, no overestimation after the long gap.
        assertEquals(10.0, result.tripData.distanceKm, 0.001)
    }

    @Test
    fun `accumulate fuel using fuel rate`() {
        val initialTrip = TripData(
            isInitialized = true,
            fuelConsumedLiters = 1.0,
            startTimeMillis = 1000L,
            lastKnownTimestamp = 2000L
        )

        // 3600 L/h = 1 L/s
        val result = useCase.calculateNextTripState(
            metrics = ObdMetrics(rpm = 2000, speed = 0, fuelRate = 3600.0),
            currentState = initialTrip,
            lastUpdateMillis = 2000L,
            now = 3000L,
            isCarOn = true
        )

        assertNull(result.transition)
        assertEquals(2.0, result.tripData.fuelConsumedLiters, 0.001)
    }

    @Test
    fun `falls back to positive fuel level decrease with configured capacity`() {
        val initialTrip = TripData(
            isInitialized = true,
            fuelLevelStart = 80f,
            fuelLevelCurrent = 80f,
            startTimeMillis = 1000L,
            lastKnownTimestamp = 2000L
        )

        val result = useCase.calculateNextTripState(
            metrics = ObdMetrics(rpm = 2000, fuelLevel = 78f),
            currentState = initialTrip,
            lastUpdateMillis = 2000L,
            now = 3000L,
            isCarOn = true,
            fuelTankCapacityLiters = 50.0
        )

        assertEquals(1.0, result.tripData.fuelConsumedLiters, 0.001)
    }

    @Test
    fun `fuel level fallback ignores increases and unchanged levels`() {
        val initialTrip = TripData(
            isInitialized = true,
            fuelLevelStart = 80f,
            fuelLevelCurrent = 80f,
            startTimeMillis = 1000L
        )

        val unchanged = useCase.calculateNextTripState(
            metrics = ObdMetrics(rpm = 2000, fuelLevel = 80f),
            currentState = initialTrip,
            lastUpdateMillis = 2000L,
            now = 3000L,
            isCarOn = true,
            fuelTankCapacityLiters = 50.0
        )
        val increased = useCase.calculateNextTripState(
            metrics = ObdMetrics(rpm = 2000, fuelLevel = 81f),
            currentState = initialTrip,
            lastUpdateMillis = 2000L,
            now = 3000L,
            isCarOn = true,
            fuelTankCapacityLiters = 50.0
        )

        assertEquals(0.0, unchanged.tripData.fuelConsumedLiters, 0.001)
        assertEquals(0.0, increased.tripData.fuelConsumedLiters, 0.001)
    }

    @Test
    fun `clock rollback does not subtract distance or fuel`() {
        val initialTrip = TripData(
            isInitialized = true,
            startTimeMillis = 10_000L,
            lastKnownTimestamp = 10_000L,
            fuelConsumedLiters = 1.0
        )

        val result = useCase.calculateNextTripState(
            metrics = ObdMetrics(rpm = 2000, speed = 80, fuelRate = 10.0),
            currentState = initialTrip,
            lastUpdateMillis = 10_000L,
            now = 9_000L,
            isCarOn = true
        )

        assertEquals(0.0, result.tripData.distanceKm, 0.001)
        assertEquals(1.0, result.tripData.fuelConsumedLiters, 0.001)
    }

    @Test
    fun `fuel level fallback uses net trip decrease instead of summing transient decreases`() {
        val initialTrip = TripData(
            isInitialized = true,
            fuelLevelStart = 80f,
            fuelLevelCurrent = 80f,
            startTimeMillis = 1000L,
            lastKnownTimestamp = 2000L
        )

        val first = useCase.calculateNextTripState(
            metrics = ObdMetrics(rpm = 2000, fuelLevel = 78f),
            currentState = initialTrip,
            lastUpdateMillis = 2000L,
            now = 3000L,
            isCarOn = true,
            fuelTankCapacityLiters = 50.0
        ).tripData

        val result = useCase.calculateNextTripState(
            metrics = ObdMetrics(rpm = 2000, fuelLevel = 79f),
            currentState = first,
            lastUpdateMillis = 3000L,
            now = 4000L,
            isCarOn = true,
            fuelTankCapacityLiters = 50.0
        )

        assertEquals(0.5, result.tripData.fuelConsumedLiters, 0.001)
    }

    @Test
    fun `updates current fuel level while engine is running`() {
        val initialTrip = TripData(
            isInitialized = true,
            fuelLevelStart = 80f,
            fuelLevelCurrent = 80f,
            startTimeMillis = 1000L,
            lastKnownTimestamp = 2000L
        )

        val result = useCase.calculateNextTripState(
            metrics = ObdMetrics(rpm = 2000, speed = 10, fuelLevel = 72f),
            currentState = initialTrip,
            lastUpdateMillis = 2000L,
            now = 3000L,
            isCarOn = true
        )

        assertEquals(72f, result.tripData.fuelLevelCurrent)
    }

    @Test
    fun `idle engine with uninitialized trip keeps state untouched`() {
        val result = useCase.calculateNextTripState(
            metrics = ObdMetrics(rpm = 0, speed = 0),
            currentState = TripData(),
            lastUpdateMillis = 0,
            now = 1000L,
            isCarOn = false
        )

        assertNull(result.transition)
        assertFalse(result.tripData.isInitialized)
    }

    @Test
    fun `idle engine with initialized trip keeps accumulated totals`() {
        val initialTrip = TripData(
            isInitialized = true,
            distanceKm = 5.0,
            startTimeMillis = 1000L
        )

        val result = useCase.calculateNextTripState(
            metrics = ObdMetrics(rpm = 100, speed = 0),
            currentState = initialTrip,
            lastUpdateMillis = 2000L,
            now = 3000L,
            isCarOn = false
        )

        assertNull(result.transition)
        assertEquals(5.0, result.tripData.distanceKm, 0.001)
        assertTrue(result.tripData.isInitialized)
    }
}
