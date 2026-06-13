package com.jefflabonte.versa_hud

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class InfoFormatterRegressionTest {
    @Test
    fun testAvgSpeedNoDistance() {
        val state = VersahudUiState(
            currentDestination = AppDestinations.CONNECT,
            isConnected = true,
            isCarOn = true,
            tripData = TripData(distanceKm = 0.0, lastKnownTimestamp = System.currentTimeMillis()),
            showNav = true,
            currentSpeed = 80,
            fuelRate = "10%",
            atzInfo = "OK",
            coolantTemp = "90°C"
        )
        val result = InfoFormatter.formatAvgSpeed(state)
        assertEquals("80", result)
    }

    @Test
    fun testAvgSpeedNullTimestamp() {
        val state = VersahudUiState(
            currentDestination = AppDestinations.CONNECT,
            isConnected = true,
            isCarOn = true,
            tripData = TripData(distanceKm = 50.0, lastKnownTimestamp = null),
            showNav = true,
            currentSpeed = 90,
            fuelRate = "10%",
            atzInfo = "OK",
            coolantTemp = "90°C"
        )
        val result = InfoFormatter.formatAvgSpeed(state)
        assertEquals("90", result)
    }

    @Test
    fun testAvgSpeedZeroDuration() {
        // timestamp equals current time => durationHours 0
        val now = System.currentTimeMillis()
        val state = VersahudUiState(
            currentDestination = AppDestinations.CONNECT,
            isConnected = true,
            isCarOn = true,
            tripData = TripData(distanceKm = 120.0, lastKnownTimestamp = now),
            showNav = true,
            currentSpeed = 70,
            fuelRate = "10%",
            atzInfo = "OK",
            coolantTemp = "90°C"
        )
        val result = InfoFormatter.formatAvgSpeed(state)
        assertEquals("70", result)
    }

    @Test
    fun testDrivingTimeNoTimestamp() {
        val state = VersahudUiState(
            currentDestination = AppDestinations.CONNECT,
            isConnected = true,
            isCarOn = true,
            tripData = TripData(distanceKm = 30.0, lastKnownTimestamp = null),
            showNav = true,
            currentSpeed = null,
            fuelRate = "10%",
            atzInfo = "OK",
            coolantTemp = "90°C"
        )
        val result = InfoFormatter.formatDrivingTime(state)
        assertEquals("--", result)
    }

    @Test
    fun testDrivingTimeZeroDuration() {
        val now = System.currentTimeMillis()
        val state = VersahudUiState(
            currentDestination = AppDestinations.CONNECT,
            isConnected = true,
            isCarOn = true,
            tripData = TripData(distanceKm = 10.0, lastKnownTimestamp = now),
            showNav = true,
            currentSpeed = null,
            fuelRate = "10%",
            atzInfo = "OK",
            coolantTemp = "90°C"
        )
        val result = InfoFormatter.formatDrivingTime(state)
        assertEquals("00:00:00", result)
    }

    @Test
    fun testDrivingTimeLargeDuration() {
        // 3 hours, 15 minutes, 30 seconds ago
        val past = System.currentTimeMillis() - ((3 * 60 + 15) * 60_000L) - 30_000L
        val state = VersahudUiState(
            currentDestination = AppDestinations.CONNECT,
            isConnected = true,
            isCarOn = true,
            tripData = TripData(distanceKm = 200.0, lastKnownTimestamp = past),
            showNav = true,
            currentSpeed = null,
            fuelRate = "10%",
            atzInfo = "OK",
            coolantTemp = "90°C"
        )
        val result = InfoFormatter.formatDrivingTime(state)
        assertEquals("03:15:30", result)
    }

    @Test
    fun testAvgSpeedNegativeDuration() {
        // timestamp in the future; expect function to handle gracefully (no exception)
        val future = System.currentTimeMillis() + 3600_000L
        val state = VersahudUiState(
            currentDestination = AppDestinations.CONNECT,
            isConnected = true,
            isCarOn = true,
            tripData = TripData(distanceKm = 100.0, lastKnownTimestamp = future),
            showNav = true,
            currentSpeed = 60,
            fuelRate = "10%",
            atzInfo = "OK",
            coolantTemp = "90°C"
        )
        val result = InfoFormatter.formatAvgSpeed(state)
        // Should return the speed string, as durationHours will be negative and branch falls back to currentSpeed
        assertEquals("60", result)
    }
}
