package com.jefflabonte.versa_hud.domain.model

sealed class TripState {
    object Idle : TripState()
    data class InProgress(val startTime: Long) : TripState()
    data class Completed(val durationMs: Long, val summary: String) : TripState()

    companion object {
        fun initial(): TripState = Idle
    }
}
