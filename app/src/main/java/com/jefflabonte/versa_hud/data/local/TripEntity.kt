package com.jefflabonte.versa_hud.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.jefflabonte.versa_hud.domain.model.TripData

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val distanceKm: Double,
    val fuelConsumedLiters: Double,
    val coolantTempStartC: String?,
    val coolantTempCurrent: String?,
    val fuelLevelStart: Float?,
    val fuelLevelCurrent: Float?,
    val startTimeMillis: Long?,
    val endTimeMillis: Long?,
    val lastKnownTimestamp: Long?
)

fun TripEntity.toDomain(): TripData = TripData(
    id = id,
    isInitialized = true,
    distanceKm = distanceKm,
    fuelConsumedLiters = fuelConsumedLiters,
    coolantTempStartC = coolantTempStartC,
    coolantTempCurrent = coolantTempCurrent,
    fuelLevelStart = fuelLevelStart,
    fuelLevelCurrent = fuelLevelCurrent,
    startTimeMillis = startTimeMillis,
    endTimeMillis = endTimeMillis,
    lastKnownTimestamp = lastKnownTimestamp
)

fun TripData.toEntity(): TripEntity = TripEntity(
    id = id,
    distanceKm = distanceKm,
    fuelConsumedLiters = fuelConsumedLiters,
    coolantTempStartC = coolantTempStartC,
    coolantTempCurrent = coolantTempCurrent,
    fuelLevelStart = fuelLevelStart,
    fuelLevelCurrent = fuelLevelCurrent,
    startTimeMillis = startTimeMillis,
    endTimeMillis = endTimeMillis,
    lastKnownTimestamp = lastKnownTimestamp
)
