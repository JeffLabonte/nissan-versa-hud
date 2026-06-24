package com.jefflabonte.versa_hud.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity representing a single recorded telemetry reading in history.
 * This models the time-series dataset required for summary calculations.
 */
@Entity(tableName = "telemetry_history")
data class DataHistoryEntity(
    // Using a composite key or auto-increment primary key might be better, 
    // but for simplicity and chronological recording, we use a unique ID and rely on timestamps for sorting.
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    
    /** Timestamp when the reading was recorded (in milliseconds). */
    val timestampMs: Long,

    /** Average speed at this point in time (e.g., km/h or m/s depending on unit conversion). */
    val averageSpeed: Float,

    /** Engine RPM value. */
    val rpm: Int,

    /** Coolant temperature reading. */
    val coolantTemperature: Float,

    /** Fuel level percentage (optional). */
    val fuelLevelPct: Float? = null
)