package com.jefflabonte.versa_hud.util

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for UnitConversionUtility, focusing on edge-case coverage.
 */
class UnitConversionUtilityTest {

    @Test
    fun testConvertSpeedToKmh_ZeroInput() {
        // Test case: zero speed (0 m/s) should result in 0.00 km/h
        val rawSpeed = 0.0
        val expectedKmh = 0.0
        val actualKmh = UnitConversionUtility.convertSpeedToKmh(rawSpeed)
        assertEquals(expectedKmh, actualKmh, 0.001)
    }

    @Test
    fun testConvertSpeedToKmh_TypicalInput() {
        // Test case: a standard speed (e.g., 10 m/s = 36 km/h)
        val rawSpeed = 10.0
        val expectedKmh = 36.0
        val actualKmh = UnitConversionUtility.convertSpeedToKmh(rawSpeed)
        assertEquals(expectedKmh, actualKmh, 0.001)
    }

    @Test
    fun testConvertSpeedToKmh_NegativeInput() {
        // Test case: negative speed (though unlikely in reality, testing function robustness)
        val rawSpeed = -5.0
        val expectedKmh = -18.0 // -5 * 3.6
        val actualKmh = UnitConversionUtility.convertSpeedToKmh(rawSpeed)
        assertEquals(expectedKmh, actualKmh, 0.001)
    }

    @Test
    fun testConvertLatencyToMs_ZeroInput() {
        // Test case: zero latency (should remain non-negative and cast correctly)
        val rawLatency = 0L
        val expectedMs = 0.0
        val actualMs = UnitConversionUtility.convertLatencyToMs(rawLatency)
        assertEquals(expectedMs, actualMs, 0.001)
    }

    @Test
    fun testConvertLatencyToMs_TypicalInput() {
        // Test case: a typical positive latency value (e.g., 500 ms)
        val rawLatency = 500L
        val expectedMs = 500.0
        val actualMs = UnitConversionUtility.convertLatencyToMs(rawLatency)
        assertEquals(expectedMs, actualMs, 0.001)
    }

    @Test
    fun testConvertLatencyToMs_NegativeInput() {
        // Test case: negative latency (should be clamped to 0.0 due to Math.max in the utility object)
        val rawLatency = -200L
        val expectedMs = 0.0
        val actualMs = UnitConversionUtility.convertLatencyToMs(rawLatency)
        assertEquals(expectedMs, actualMs, 0.001)
    }

    @Test
    fun testConvertLatencyToMs_LargeInput() {
        // Test case: a large positive latency value
        val rawLatency = 99999999L
        val expectedMs = 99999999.0
        val actualMs = UnitConversionUtility.convertLatencyToMs(rawLatency)
        assertEquals(expectedMs, actualMs, 0.001)
    }
}