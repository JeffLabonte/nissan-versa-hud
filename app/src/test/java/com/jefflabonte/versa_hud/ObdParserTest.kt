package com.jefflabonte.versa_hud

import org.junit.Assert.*
import org.junit.Test

class ObdParserTest {
  @Test
  fun parseSpeed_valid() {
    val resp = "41 0D 1E >"
    val v = parseSpeedFromResponse(resp)
    assertEquals(0x1E, v)
  }

  @Test
  fun parseSpeed_invalid() {
    val v = parseSpeedFromResponse("NOPE")
    assertNull(v)
  }

  @Test
  fun parseRpm_valid() {
    // Example: 41 0C 1A F8 -> a=0x1A b=0xF8 => (0x1A*256 + 0xF8)/4
    val resp = "41 0C 1A F8 >"
    val v = parseRpmFromResponse(resp)
    assertEquals((0x1A * 256 + 0xF8) / 4, v)
  }

  @Test
  fun parseFuelLevel_valid() {
    val resp = "41 2F 80 >"
    val v = parseFuelLevelFromResponse(resp)
    assertEquals(0x80 * 100f / 255f, v!!, 0.001f)
  }

  @Test
  fun parseFuelRate_supported() {
    // Suppose A=0x00 B=0xC8 => rate = 200 /20 = 10.0
    val resp = "41 5E 00 C8 >"
    val s = parseFuelRateFromResponse(resp)
    assertEquals("10.0 L/h", s)
  }

  @Test
  fun parseFuelRate_unsupported() {
    val s = parseFuelRateFromResponse("NOPE")
    assertEquals("Not Supported", s)
  }
}
