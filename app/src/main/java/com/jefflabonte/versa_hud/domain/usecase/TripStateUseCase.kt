package com.jefflabonte.versa_hud.domain.usecase

import com.jefflabonte.versa_hud.model.TelemetryReading
import com.jefflabonte.versa_hud.TripData
import com.jefflabonte.versa_hud.TripSummaryData
import java.time.Duration

/**
 * Interface defining the core business logic for trip state transitions and metric calculations.
 */
interface TripStateUseCase {
    fun calculateNextTripState(reading: TelemetryReading, currentState: TripData): Pair<TripData, Double>
    fun finalizeTrip(endTripData: TripData): TripSummaryData
}

/**
 * Concrete implementation of the TripStateUseCase.
 */
class TripStateUseCaseImpl : TripStateUseCase {

    override fun calculateNextTripState(reading: TelemetryReading, currentState: TripData): Pair<TripData, Double> {
        val now = System.currentTimeMillis()

        // 1. Handle Startup/Initial State Transition
        if (!currentState.isInitialized && (reading.rpm ?: 0) > 400) {
            return Pair(
                currentState.copy(
                    isInitialized = true,
                    lastKnownTimestamp = now,
                    coolantTempStartC = "${reading.coolantTemperature}C",
                    distanceKm = 0.0,
                    fuelLevelStart = reading.fuelLevel
                ),
                0.0
            )
        }

        // Check if the car is running
        if ((reading.rpm ?: 0) > 400) {
            val lastKnownTimestamp = currentState.lastKnownTimestamp
            if (lastKnownTimestamp == null) return Pair(currentState, 0.0)

            val elapsedTimeSeconds = (now - lastKnownTimestamp).toDouble() / 1000.0
            if (elapsedTimeSeconds < 1.0) return Pair(currentState, 0.0)

            // Distance calculation: speed is in Km/h
            val speed = reading.speedKmh?.toDouble() ?: 0.0
            val distanceDeltaKm = speed * elapsedTimeSeconds / 3600.0

            return Pair(
                currentState.copy(
                    lastKnownTimestamp = now,
                    coolantTempCurrent = "${reading.coolantTemperature}C",
                    distanceKm = currentState.distanceKm + distanceDeltaKm
                ),
                distanceDeltaKm
            )
        }

        return Pair(currentState, 0.0)
    }

    override fun finalizeTrip(endTripData: TripData): TripSummaryData {
        val totalRunTimeHours = if (endTripData.lastKnownTimestamp != null) {
            (System.currentTimeMillis() - endTripData.lastKnownTimestamp).toDouble() / 3600000.0
        } else 0.0

        // Mocking fuel consumption based on starting level
        val totalFuelUsed = (endTripData.fuelLevelStart ?: 0f) * 0.5f

        return TripSummaryData(
            totalDistanceKm = endTripData.distanceKm.toFloat(),
            averageSpeed = "%.1f km/h".format(if (totalRunTimeHours > 0) endTripData.distanceKm / totalRunTimeHours else 0.0),
            tripDuration = "%.2f hrs".format(totalRunTimeHours),
            fuelUsedLiters = totalFuelUsed,
            minCoolantTemp = endTripData.coolantTempStartC ?: "N/A",
            maxCoolantTemp = endTripData.coolantTempCurrent ?: "N/A",
            averageCoolantTemp = "N/A"
        )
    }
}
