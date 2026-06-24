package com.jefflabonte.versa_hud

import org.junit.Assert.assertEquals
import org.junit.Test
import com.jefflabonte.versa_hud.AppDestinations
import com.jefflabonte.versa_hud.VersahudUiState
import com.jefflabonte.versa_hud.TripData
import com.jefflabonte.versa_hud.InfoFormatter

class InfoFormatterTest {
    @Test
    @Test
    fun testFormatAvgSpeedWithValidData() {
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
    fun testFormatAvgSpeedZeroDistance() {
        val state = VersahudUiState(
            currentDestination = AppDestinations.CONNECT,
            isConnected = true,
            isCarOn = true,
            tripData = TripData(distanceKm = 0.0, lastKnownTimestamp = System.currentTimeMillis() - 3600000), // Zero distance
            showNav = true,
            currentSpeed = null,
            fuelRate = "10%",
            atzInfo = "OK",
            coolantTemp = "90°C"
        )
        val avg = InfoFormatter.formatAvgSpeed(state)
        // Expect 0.00 km/h if distance is zero
        assertEquals("0.00 km/h", avg)
    }

    @Test
    fun testFormatAvgSpeedNoData() {
        val state = VersahudUiState(
            currentDestination = AppDestinations.CONNECT,
            isConnected = true,
            isCarOn = false, // Car is off or no data available
            tripData = TripData(distanceKm = 0.0, lastKnownTimestamp = System.currentTimeMillis()),
            showNav = false,
            currentSpeed = null,
            fuelRate = "10%",
            atzInfo = "OK",
            coolantTemp = "90°C"
        )
        val avg = InfoFormatter.formatAvgSpeed(state)
        // Expect default/empty format if no reliable data exists
        assertEquals("N/A km/h", avg)
    }
    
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
