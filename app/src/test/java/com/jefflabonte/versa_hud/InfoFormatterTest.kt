package com.jefflabonte.versa_hud

import org.junit.Assert.assertEquals
import org.junit.Test
import com.jefflabonte.versa_hud.AppDestinations
import com.jefflabonte.versa_hud.VersahudUiState
import com.jefflabonte.versa_hud.TripData
import com.jefflabonte.versa_hud.InfoFormatter

class InfoFormatterTest {
    @Test
    fun testFormatAvgSpeedWithData() {
        val state = VersahudUiState(
            currentDestination = AppDestinations.CONNECT,
            isConnected = true,
            isCarOn = true,
            tripData = TripData(distanceKm = 100.0, lastKnownTimestamp = System.currentTimeMillis() - 3600000),
            showNav = true,
            currentSpeed = 60,
            fuelRate = "10%",
            atzInfo = "OK",
            coolantTemp = "90°C"
        )
        val avg = InfoFormatter.formatAvgSpeed(state)
        // Expect approx 100 km over 1 hour => 100.00 km/h
        assertEquals("100.00 km/h", avg)
    }

    @Test
    fun testFormatDrivingTime() {
        val state = VersahudUiState(
            currentDestination = AppDestinations.CONNECT,
            isConnected = true,
            isCarOn = true,
            tripData = TripData(distanceKm = 50.0, lastKnownTimestamp = System.currentTimeMillis() - (2 * 60 * 60 * 1000)),
            showNav = true,
            currentSpeed = null,
            fuelRate = "10%",
            atzInfo = "OK",
            coolantTemp = "90°C"
        )
        val time = InfoFormatter.formatDrivingTime(state)
        // Expect 02:00:00
        assertEquals("02:00:00", time)
    }
}
