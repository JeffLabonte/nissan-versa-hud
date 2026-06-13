package com.jefflabonte.versa_hud.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TripStateTest {
    @Test
    fun initial_state_is_Idle() {
        assertEquals(TripState.initial(), TripState.Idle)
    }
}
