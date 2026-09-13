package com.jefflabonte.versa_hud.domain.usecase

import com.jefflabonte.versa_hud.domain.model.ObdMetrics
import com.jefflabonte.versa_hud.domain.model.TripData
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CalculateTripStatsUseCaseTest {

    private val useCase = CalculateTripStatsUseCase()

    @Test
    fun `start trip when engine starts`() {
        val metrics = ObdMetrics(rpm = 1000, speed = 0, fuelLevel = 50f)
        val currentState = TripData()
        val now = 1000L

        val nextState = useCase.calculateNextTripState(
            metrics = metrics,
            currentState = currentState,
            lastUpdateMillis = 0,
            now = now,
            isCarOn = false
        )

        assertTrue(nextState.isInitialized)
        assertEquals(now, nextState.startTimeMillis)
        assertEquals(50f, nextState.fuelLevelStart)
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

        val nextState = useCase.calculateNextTripState(
            metrics = metrics,
            currentState = initialTrip,
            lastUpdateMillis = lastUpdate,
            now = now,
            isCarOn = true
        )

        // 1 second at 3600 km/h is 1 km.
        // dtHours = 1000 / 3600000 = 1/3600
        // distance = 3600 * (1/3600) = 1.0 km
        assertEquals(11.0, nextState.distanceKm, 0.001)
    }
}
