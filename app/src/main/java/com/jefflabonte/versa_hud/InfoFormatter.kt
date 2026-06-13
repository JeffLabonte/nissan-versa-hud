package com.jefflabonte.versa_hud

import java.util.Locale

object InfoFormatter {
    fun formatAvgSpeed(state: VersahudUiState): String {
        return if (state.tripData.distanceKm > 0 && state.tripData.lastKnownTimestamp != null) {
            val durationHours = (System.currentTimeMillis() - state.tripData.lastKnownTimestamp!!) / (1000 * 60 * 60)
            if (durationHours > 0) String.format(Locale.US, "%.2f km/h", state.tripData.distanceKm / durationHours)
            else state.currentSpeed?.toString() ?: "--"
        } else {
            state.currentSpeed?.toString() ?: "--"
        }
    }

    fun formatDrivingTime(state: VersahudUiState): String {
        return if (state.tripData.lastKnownTimestamp != null) {
            val durationMs = System.currentTimeMillis() - state.tripData.lastKnownTimestamp!!
            val seconds = (durationMs / 1000) % 60
            val minutes = (durationMs / (1000 * 60)) % 60
            val hours = durationMs / (1000 * 60 * 60)
            String.format("%02d:%02d:%02d", hours, minutes, seconds)
        } else "--"
    }
}
