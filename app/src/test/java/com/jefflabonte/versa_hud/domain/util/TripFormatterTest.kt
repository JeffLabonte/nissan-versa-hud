package com.jefflabonte.versa_hud.domain.util

import com.jefflabonte.versa_hud.domain.model.TripData
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TripFormatterTest {

    @Test
    fun `formatAvgSpeed computes speed over elapsed time`() {
        // 100 km over 1 hour.
        val trip = TripData(
            distanceKm = 100.0,
            startTimeMillis = 0L,
            lastKnownTimestamp = 3600_000L
        )
        assertEquals("100.0 km/h", TripFormatter.formatAvgSpeed(trip))
    }

    @Test
    fun `formatAvgSpeed returns zero for zero distance`() {
        val trip = TripData(distanceKm = 0.0, startTimeMillis = 0L, lastKnownTimestamp = 1000L)
        assertEquals("0.0 km/h", TripFormatter.formatAvgSpeed(trip))
    }

    @Test
    fun `formatAvgSpeed returns zero when timestamps missing`() {
        val trip = TripData(distanceKm = 50.0, startTimeMillis = null, lastKnownTimestamp = null)
        assertEquals("0.0 km/h", TripFormatter.formatAvgSpeed(trip))
    }

    @Test
    fun `formatAvgSpeed uses trip end time when available`() {
        val trip = TripData(
            distanceKm = 100.0,
            startTimeMillis = 0L,
            lastKnownTimestamp = 1_800_000L,
            endTimeMillis = 3_600_000L
        )
        assertEquals("100.0 km/h", TripFormatter.formatAvgSpeed(trip))
    }

    @Test
    fun `formatDrivingTime formats hours minutes seconds`() {
        // 1h 2m 3s = 3723000ms
        val trip = TripData(startTimeMillis = 0L, lastKnownTimestamp = 3_723_000L)
        assertEquals("01:02:03", TripFormatter.formatDrivingTime(trip))
    }

    @Test
    fun `formatDrivingTime uses trip end time when available`() {
        val trip = TripData(
            startTimeMillis = 0L,
            lastKnownTimestamp = 1_800_000L,
            endTimeMillis = 3_723_000L
        )
        assertEquals("01:02:03", TripFormatter.formatDrivingTime(trip))
    }

    @Test
    fun `formatDrivingTime returns zero time when start missing`() {
        val trip = TripData(startTimeMillis = null, lastKnownTimestamp = 1000L)
        assertEquals("00:00:00", TripFormatter.formatDrivingTime(trip))
    }

    @Test
    fun `formatDrivingTime falls back to now when end missing`() {
        val start = System.currentTimeMillis() - 65_000L
        val trip = TripData(startTimeMillis = start, lastKnownTimestamp = null)
        // Roughly one minute of driving; assert the shape and a plausible minimum.
        val result = TripFormatter.formatDrivingTime(trip)
        assertTrue(result.startsWith("00:0"), "unexpected driving time: $result")
    }

    @Test
    fun `formatFuelConsumed shows three decimals`() {
        assertEquals("1.500 L", TripFormatter.formatFuelConsumed(1.5))
        assertEquals("0.000 L", TripFormatter.formatFuelConsumed(0.0))
    }
}
