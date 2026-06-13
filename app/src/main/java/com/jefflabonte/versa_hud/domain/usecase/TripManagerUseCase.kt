package com.jefflabonte.versa_hud.domain.usecase

import com.jefflabonte.versa_hud.domain.model.TelemetryReading
import com.jefflabonte.versa_hud.domain.model.TripSummaryData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlin.system.measureTimeMillis

/**
 * Real implementation of TripManagerUseCase.
 */
class TripManagerUseCase(private val telemetryFlow: Flow<TelemetryReading>) {
    private var startTimeMs: Long = 0L
    private val speeds: MutableList<Float> = mutableListOf()

    /**
     * Call to start a new trip. Resets internal state.
     */
    fun startTrip() {
        startTimeMs = System.currentTimeMillis()
        speeds.clear()
    }

    /**
     * Consume the telemetry flow and record speed samples.
     * This is expected to be called once per trip.
     */
    suspend fun observeTelemetryUpdates() {
        telemetryFlow.collect { reading ->
            speeds.add(reading.speed)
        }
    }

    /**
     * Stop the current trip and produce a summary of duration and average speed.
     */
    fun stopTrip(): TripSummaryData {
        val duration = System.currentTimeMillis() - startTimeMs
        val avgSpeed = if (speeds.isEmpty()) 0f else speeds.average().toFloat()
        return TripSummaryData(duration, avgSpeed)
    }
}
