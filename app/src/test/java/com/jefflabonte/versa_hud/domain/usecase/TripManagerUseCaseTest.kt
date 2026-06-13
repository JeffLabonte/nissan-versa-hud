package com.jefflabonte.versa_hud.domain.usecase

import com.jefflabonte.versa_hud.domain.model.TelemetryReading
import com.jefflabonte.versa_hud.domain.usecase.TripManagerUseCase
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class TripManagerUseCaseTest {
    @Test
    fun `trip lifecycle records speeds and calculates average`() = runBlocking {
        val telemetry = flowOf(
            TelemetryReading(10f),
            TelemetryReading(20f),
            TelemetryReading(30f)
        )
        val useCase = TripManagerUseCase(telemetry)

        // Start trip
        useCase.startTrip()

        // Collect telemetry
        useCase.observeTelemetryUpdates()

        // Stop and get summary
        val summary = useCase.stopTrip()

        assertTrue(summary.durationMs >= 0)
        assertEquals(20f, summary.avgSpeed, 0.0001f)
    }
}
