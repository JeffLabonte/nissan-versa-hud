package com.jefflabonte.versa_hud.domain.util

import com.jefflabonte.versa_hud.domain.model.TripData
import java.util.Locale

object TripFormatter {
    fun formatAvgSpeed(trip: TripData): String {
        val start = trip.startTimeMillis
        val end = trip.endTimeMillis ?: trip.lastKnownTimestamp

        return if (trip.distanceKm > 0 && start != null && end != null) {
            val durationHours = (end - start).toDouble() / (1000.0 * 60.0 * 60.0)
            if (durationHours > 0) {
                val avg = trip.distanceKm / durationHours
                String.format(Locale.US, "%.1f km/h", avg)
            } else {
                "0.0 km/h"
            }
        } else {
            "0.0 km/h"
        }
    }

    fun formatDrivingTime(trip: TripData): String {
        val start = trip.startTimeMillis ?: return "00:00:00"
        val end = trip.endTimeMillis ?: trip.lastKnownTimestamp ?: System.currentTimeMillis()

        val durationMs = end - start
        val seconds = (durationMs / 1000) % 60
        val minutes = (durationMs / (1000 * 60)) % 60
        val hours = durationMs / (1000 * 60 * 60)

        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun formatFuelConsumed(liters: Double): String = String.format(Locale.US, "%.3f L", liters)
}
