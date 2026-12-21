package com.jefflabonte.versa_hud.data.local

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ObdParserTest {

    @Test
    fun `parse speed from response`() {
        assertEquals(60, ObdParser.parseSpeedValue("41 0D 3C"))
        assertEquals(0, ObdParser.parseSpeedValue("41 0D 00"))
        assertEquals(255, ObdParser.parseSpeedValue("41 0D FF"))
    }

    @Test
    fun `parse speed returns null for no data or wrong pid`() {
        assertNull(ObdParser.parseSpeedValue("NO DATA"))
        assertNull(ObdParser.parseSpeedValue("41 0C 1A F8"))
        assertNull(ObdParser.parseSpeedValue(""))
    }

    @Test
    fun `parse rpm from response`() {
        // RPM = ((A*256)+B)/4
        assertEquals(1726, ObdParser.parseRpmValue("41 0C 1A F8"))
        assertEquals(0, ObdParser.parseRpmValue("41 0C 00 00"))
    }

    @Test
    fun `parse rpm returns null for garbage`() {
        assertNull(ObdParser.parseRpmValue("SEARCHING..."))
        assertNull(ObdParser.parseRpmValue("STOPPED"))
    }

    @Test
    fun `parse fuel level from response`() {
        // Fuel % = A * 100 / 255
        assertEquals(100f, ObdParser.parseFuelLevelValue("41 2F FF")!!, 0.1f)
        assertEquals(0f, ObdParser.parseFuelLevelValue("41 2F 00")!!, 0.1f)
        assertEquals(50.19f, ObdParser.parseFuelLevelValue("41 2F 80")!!, 0.1f)
    }

    @Test
    fun `parse coolant temperature from response`() {
        // Temp = A - 40
        assertEquals(90, ObdParser.parseCoolantTemperatureValue("41 05 82"))
        assertEquals(-40, ObdParser.parseCoolantTemperatureValue("41 05 00"))
        assertEquals(120, ObdParser.parseCoolantTemperatureValue("41 05 A0"))
    }

    @Test
    fun `parse fuel rate from response`() {
        // Rate = (256*A + B) / 20
        assertEquals(12.8, ObdParser.parseFuelRateValue("41 5E 01 00")!!, 0.001)
        assertEquals(0.0, ObdParser.parseFuelRateValue("41 5E 00 00")!!, 0.001)
    }

    @Test
    fun `parsers tolerate echos and newlines`() {
        // ELM327 echo mode: command may be repeated in the response.
        assertEquals(60, ObdParser.parseSpeedValue("010D\r41 0D 3C\r>"))
    }

    @Test
    fun `parsers return null on truncated payload`() {
        assertNull(ObdParser.parseSpeedValue("41 0D"))
        assertNull(ObdParser.parseRpmValue("41 0C 1A"))
    }

    @Test
    fun `parsers return null for invalid hexadecimal payload`() {
        assertNull(ObdParser.parseSpeedValue("41 0D GG"))
        assertNull(ObdParser.parseRpmValue("41 0C 1A ZZ"))
    }

    @Test
    fun `parsers handle concatenated responses`() {
        assertEquals(60, ObdParser.parseSpeedValue("NO DATA\r41 0D 3C\r"))
        assertEquals(1726, ObdParser.parseRpmValue("41 0C 1A F8\r41 0D 3C"))
    }

    @Test
    fun `command-like text in an adapter response is treated as payload data`() {
        assertEquals(60, ObdParser.parseSpeedValue("41 0D 3C\rATZ\r010C"))
    }

    @Test
    fun `control characters and incomplete markers do not produce values`() {
        assertNull(ObdParser.parseSpeedValue("\u0000\u0001ATZ\u0002"))
        assertNull(ObdParser.parseRpmValue("41 0C 1A"))
    }
}
