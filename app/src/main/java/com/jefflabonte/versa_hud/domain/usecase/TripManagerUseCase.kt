package com.jefflabonte.versa_hud.domain.usecase

import com.jefflabonte.versa_hud.data.repository.DataHistoryRepository
import com.jefflabonte.versa_hud.data.local.DataHistoryEntity
import com.jefflabonte.versa_hud.domain.model.TelemetryReading
import com.jefflabonte.versa_hud.domain.model.TripSummaryData
import com.jefflabonte.versa_hud.domain.service.WindowStateManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

sealed class TripState {
    object Idle : TripState()
    data class Started(val startTimeMs: Long = System.currentTimeMillis()) : TripState()
    data class Ended(val summary: TripSummaryData) : TripState()
}

/**
 * Recording telemetry, compute statistics and manage trip state.
 */
class TripManagerUseCase(
    private val telemetryFlow: Flow<TelemetryReading>,
    private val dataHistoryRepository: DataHistoryRepository,
    private val windowStateManager: WindowStateManager,
    private val externalScope: CoroutineScope // Replaced viewModelScope with an injected scope
) {
    // Internal state machine source of truth
    private val _state = MutableStateFlow<TripState>(TripState.Idle)
    val state: StateFlow<TripState> = _state

    init {
        // Collect telemetry flow and manage state transitions reactively
        externalScope.launch(Dispatchers.IO) {
            telemetryFlow
                .onEach { reading ->
                    if (state.value is TripState.Started) {
                        // Log or process data while running
                        println("Telemetry received: Speed=${reading.speed}")
                    }
                }
                // We need a more complex flow that handles START/STOP events explicitly,
                // but for now, we'll focus on the side effects management assuming external calls trigger state changes.
        }
    }

    /** Attempts to start the trip state machine logic and system window settings. */
    fun startTrip() {
        if (state.value is TripState.Idle) {
            _state.value = TripState.Started()
            // Side effect 1: Activate keep-on screen mode
            windowStateManager.startKeepOn()
        }
    }

    /** Stops the trip, calculates summary data from history, clears system settings, and updates state. */
    suspend fun stopTrip(): TripSummaryData {
        if (state.value !is TripState.Started) {
            throw IllegalStateException("Cannot stop trip: Must start first.")
        }

        val endTimeMs = System.currentTimeMillis()
        val startTime = (state.value as? TripState.Started)?.startTimeMs ?: throw IllegalStateException("Start time missing.")

        // 1. Retrieve all data points for the duration of the trip from the database
        val collectedHistory = dataHistoryRepository.getHistoryInTimeRange(startTime, endTimeMs).first()

        if (collectedHistory.isEmpty()) {
             throw IllegalStateException("No telemetry data recorded during this trip window.")
        }

        // 2. Calculate summary metrics using historical records
        val calculatedSummary = calculateTripSummaryFromHistory(collectedHistory, startTime, endTimeMs)

        // 3. State Transition and Side Effects (MUST happen in order)
        try {
            windowStateManager.clearKeepOn() // Side effect 2: Clear screen settings first
            _state.value = TripState.Ended(calculatedSummary) // Update state last
        } catch (e: Exception) {
            // Handle system service failure gracefully
            println("Warning: Failed to clear window manager on stop: ${e.message}")
        }

        return calculatedSummary
    }

    /**
     * Calculates derived metrics (Distance, Fuel, etc.) from a list of historical data entities.
     * @param historyList The chronologically sorted list of all recorded telemetry readings.
     * @param startTimeMs Start time for the trip.
     * @param endTimeMs End time for the trip.
     */
    suspend fun calculateTripSummaryFromHistory(historyList: List<DataHistoryEntity>, startTimeMs: Long, endTimeMs: Long): TripSummaryData {
        var totalDistanceMeters = 0f
        var lastSpeedKmh = 0f

        // Initial state for temperature tracking (assuming the first reading is representative)
        val minTemp = historyList.minOfOrNull { it.coolantTemperature } ?: 90f
        val maxTemp = historyList.maxOfOrNull { it.coolantTemperature } ?: 95f

        // Iterate through the history to calculate cumulative values like distance and average speed
        for (i in 1 until historyList.size) {
            val currentReading = historyList[i]
            val previousReading = historyList[i - 1]

            // Calculate time delta in seconds (time between readings)
            val deltaTimeMs = currentReading.timestampMs - previousReading.timestampMs
            if (deltaTimeMs <= 0) continue // Skip if timestamps are identical or out of order

            val deltaTimeSeconds = deltaTimeMs / 1000f

            // Calculate distance segment: Distance = Speed * TimeDelta
            // Assuming averageSpeed stored in km/h
            val distanceSegmentKm = currentReading.averageSpeed * deltaTimeSeconds / 3600f
            totalDistanceMeters += distanceSegmentKm // Accumulate distance
        }

        val totalDistanceKm = totalDistanceMeters.toDouble()

        // Simple estimation for fuel consumption: Assume a constant efficiency loss (e.g., 0.1 L per 10 km)
        val estimatedFuelLiters = totalDistanceKm * 0.015 // Placeholder factor

        return TripSummaryData(
            durationMs = endTimeMs - startTimeMs,
            avgSpeed = historyList.map { it.averageSpeed }.average().toFloat(), // Average of all recorded avgSpeeds
            totalDistanceKm = totalDistanceKm,
            fuelConsumedLiters = estimatedFuelLiters,
            avgCoolantTempCelsius = (minTemp + maxTemp) / 2f, // Simple average for summary
            minCoolantTempCelsius = minTemp,
            maxCoolantTempCelsius = maxTemp
        )
    }
}
