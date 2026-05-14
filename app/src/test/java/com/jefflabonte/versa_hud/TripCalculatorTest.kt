package com.jefflabonte.versa_hud

import org.junit.Assert.*
import org.junit.Test

class TripCalculatorTest {
  @Test
  fun parseFuelRate_validNumber_returnsDouble() {
    val result = parseFuelRateToLph("12.3 L/h")
    assertEquals(12.3, result, 0.0001)
  }

  @Test
  fun parseFuelRate_invalid_returnsZero() {
    val result = parseFuelRateToLph("abc")
    assertEquals(0.0, result, 0.0001)
  }

  @Test
  fun calculateNextTripData_accumulatesDistanceAndFuel() {
    val prev = TripData(distanceKm = 10.0, fuelConsumedLiters = 1.0)
    val next = calculateNextTripData(prev, speedKmh = 60, fuelRateLph = 6.0, dtHours = 0.5)
    assertEquals(10.0 + 60 * 0.5, next.distanceKm, 0.0001)
    assertEquals(1.0 + 6.0 * 0.5, next.fuelConsumedLiters, 0.0001)
  }

  @Test
  fun startTrip_initializesTripData() {
    val t = startTrip(50.0f)
    assertEquals(0.0, t.distanceKm, 0.0001)
    assertEquals(0.0, t.fuelConsumedLiters, 0.0001)
    assertEquals(50.0f, t.fuelLevelStart)
  }

  @Test
  fun endTrip_setsFuelLevelCurrent() {
    val prev = TripData(distanceKm = 5.0, fuelConsumedLiters = 0.5)
    val ended = endTrip(prev, 42.0f)
    assertEquals(42.0f, ended.fuelLevelCurrent)
  }

  @Test
  fun isStale_detectsThreshold() {
    val now = System.currentTimeMillis()
    assertTrue(isStale(now - 5000, now, 2000))
    assertFalse(isStale(now - 1000, now, 2000))
  }
}
