package com.jefflabonte.versa_hud

import org.junit.Assert.*
import org.junit.Test

class SimpleModelTest {
  @Test
  fun defaultUiState() {
    val s = VersahudUiState()
    assertEquals(AppDestinations.CONNECT, s.currentDestination)
    assertFalse(s.isConnected)
    assertEquals("Not Connected", s.atzInfo)
  }
}
