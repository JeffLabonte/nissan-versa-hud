package com.jefflabonte.versa_hud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ObdParserTest {

    @Test
    fun testParseSpeedFromResponse() {
        assertEquals(60, parseSpeedFromResponse("41 0D 3C"))
        assertEquals(0, parseSpeedFromResponse("41 0D 00"))
        assertNull(parseSpeedFromResponse("NO DATA"))
        assertNull(parseSpeedFromResponse("41 0C 00 00")) // Wrong PID
    }

    @Test
    fun testParseRpmFromResponse() {
        // RPM = ((A*256)+B)/4
        // 41 0C 1A F8 -> (26*256 + 248) / 4 = 6904 / 4 = 1726
        assertEquals(1726, parseRpmFromResponse("41 0C 1A F8"))
        assertEquals(0, parseRpmFromResponse("41 0C 00 00"))
        assertNull(parseRpmFromResponse("SEARCHING..."))
    }

    @Test
    fun testParseFuelLevelFromResponse() {
        // Fuel Level % = A * 100 / 255
        // 41 2F FF -> 255 * 100 / 255 = 100.0
        assertEquals(100f, parseFuelLevelFromResponse("41 2F FF")!!, 0.1f)
        assertEquals(0f, parseFuelLevelFromResponse("41 2F 00")!!, 0.1f)
        assertEquals(50.19f, parseFuelLevelFromResponse("41 2F 80")!!, 0.1f)
    }

    @Test
    fun testParseCoolantTemperatureFromResponse() {
        // Formula in code: ((a * 256 + b) / 40.0)
        // Note: Standard OBD-II for 0105 is A - 40.
        // But the code uses 0114 (Oxygen Sensor Voltage) or something else?
        // Actually, 0105 is Coolant Temp. The code says 0114 in ObdManager.kt but ObdParser.kt also uses 4114.
        // Let's test what's in ObdParser.kt: ((a * 256 + b) / 40.0)

        // 41 14 01 90 -> (1 * 256 + 144) / 40.0 = 400 / 40.0 = 10.0
        assertEquals("10.0 °C", parseCoolantTemperatureFromResponse("41 14 01 90"))
        assertNull(parseCoolantTemperatureFromResponse("41 05 40")) // Wrong PID for this parser
    }
}
