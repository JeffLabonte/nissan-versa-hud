package com.jefflabonte.versa_hud.domain.usecase

import com.jefflabonte.versa_hud.data.TelemetryReading
import com.jefflabonte.versa_hud.model.*
import java.time.Duration
import kotlin.math.abs

/**
 * Concrete implementation of the TripStateUseCase. Contains all the core business logic 
 * previously trapped in the ViewModel's lifecycle loop. Operates purely on data contracts.
 */
class TripStateUseCasedImpl : TripStateUseCase {

    /**
     * Processes the raw telemetry reading to update the trip state and calculate distance delta.
     * @return Pair of (updated TripData, distance_delta_in_km).
     */
    override fun calculateNextTripState(reading: TelemetryReading, currentState: TripData): Pair<TripData, Double> {
        val now = System.currentTimeMillis()

        // 1. Handle Startup/Initial State Transition (The "When Car Turns On" logic)
        if (!currentState.isInitialized && reading.rpm > 400) {
            return Pair(
                currentState.copy(
                    lastKnownTimestamp = now,
                    coolantTempStartC = "${reading.coolantTemperature}C",
                    distanceKm = 0.0,
                    fuelLevelStartPercent = reading.fuelLevel // Capture initial fuel level if available
                ), 
                0.0
            )
        }

        // Check if the car is running (The "Running" logic)
        if (reading.rpm > 400) {
            val lastKnownTimestamp = currentState.lastKnownTimestamp
            if (lastKnownTimestamp == null) return Pair(currentState, 0.0) // No prior state data

            // Calculate time elapsed in hours (Delta T / seconds-in-hour)
            val elapsedTimeSeconds = (now - lastKnownTimestamp).toDouble() / 1000.0
            if (elapsedTimeSeconds < 1.0) return Pair(currentState, 0.0) // Wait for at least 1 second

            // Distance calculation: Assuming speed is in Km/h from the raw data source unit.
            val distanceDeltaKm = reading.speed * elapsedTimeSeconds / 3600.0 // km = (km/hr * sec) / 3600

            return Pair(
                currentState.copy(
                    lastKnownTimestamp = now,
                    coolantTempCurrent = "${reading.coolantTemperature}C",
                    distanceKm = currentState.tripData.distanceKm + distanceDeltaKm, // Accumulate total trip distance
                    // NOTE: More complex fuel consumption logic (e.g., L/100km) would live here.
                ),
                distanceDeltaKm
            )
        } 
        
        // Check if the car was running and now stopped (The "Stopping" logic)
        if (currentState.isInitialized && reading.rpm <= 400 && currentState.tripData.distanceKm > 0) {
             // The full summary calculation is deferred to finalizeTrip() for cleaner separation, 
             // but we ensure the state is ready for finalization here.
        }

        return Pair(currentState, 0.0)
    }

    /**
     * Finalizes the trip by calculating metrics that depend on accumulated data (e.g., Total Fuel Used).
     */
    override fun finalizeTrip(endTripData: TripData): TripSummaryData {
        // Example of complex calculation using final state data:
        val totalRunTimeHours = Duration.between(
            java.time.Instant.ofEpochMilli(endTripData.lastKnownTimestamp ?: 0), 
            java.time.Instant.now()
        ).toHours().toDouble()

        // Dummy calculation for demonstration (replace with actual logic)
        val totalFuelUsed = endTripData.fuelLevelStartPercent * 0.5 // Mocking fuel consumption based on starting level

        return TripSummaryData(
            totalDistanceKm = endTripData.distanceKm,
            totalTimeHours = if (totalRunTimeHours > 0) "%.2f hrs".format(totalRunTimeHours) else "N/A",
            averageSpeedKmh = if (endTripData.distanceKm > 0 && totalRunTimeHours > 0) "%.1f".format(endTripData.distanceKm / (totalRunTimeHours * 1.5)) else "N/A", // Crude avg speed calc
            fuelConsumedLiters = if (totalFuelUsed > 0) "%.2f Liters".format(totalFuelUsed) else "N/A"
        )
    }
}