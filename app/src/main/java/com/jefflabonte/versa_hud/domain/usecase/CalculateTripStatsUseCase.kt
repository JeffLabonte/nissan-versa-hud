package com.jefflabonte.versa_hud.domain.usecase

import com.jefflabonte.versa_hud.domain.model.ObdMetrics
import com.jefflabonte.versa_hud.domain.model.TripData
import javax.inject.Inject

class CalculateTripStatsUseCase @Inject constructor() {

    companion object {
        const val MAX_ACCUMULATION_GAP_MS = 15000L
    }

    fun calculateNextTripState(
        metrics: ObdMetrics,
        currentState: TripData,
        lastUpdateMillis: Long,
        now: Long,
        isCarOn: Boolean
    ): TripData {
        val carNowOn = (metrics.rpm ?: 0) > 400
        val wasRunning = isCarOn

        val fuelRateLph = metrics.fuelRate ?: 0.0
        val currentCoolantStr = metrics.coolantTemperature?.let { "$it °C" } ?: "--"

        return when {
            carNowOn && !wasRunning -> {
                TripData(
                    isInitialized = true,
                    fuelLevelStart = metrics.fuelLevel,
                    startTimeMillis = now,
                    lastKnownTimestamp = now,
                    coolantTempStartC = currentCoolantStr,
                    coolantTempCurrent = currentCoolantStr
                )
            }
            !carNowOn && wasRunning -> {
                currentState.copy(
                    fuelLevelCurrent = metrics.fuelLevel,
                    endTimeMillis = now,
                    coolantTempCurrent = currentCoolantStr
                )
            }
            carNowOn && wasRunning -> {
                val timeSinceLastUpdate = now - lastUpdateMillis
                val dtHours = timeSinceLastUpdate / 3600000.0
                if (timeSinceLastUpdate <= MAX_ACCUMULATION_GAP_MS && dtHours > 0.0) {
                    val distance = (metrics.speed ?: 0) * dtHours
                    val fuel = fuelRateLph * dtHours
                    currentState.copy(
                        distanceKm = currentState.distanceKm + distance,
                        fuelConsumedLiters = currentState.fuelConsumedLiters + fuel,
                        lastKnownTimestamp = now,
                        coolantTempCurrent = currentCoolantStr
                    )
                } else {
                    currentState.copy(
                        lastKnownTimestamp = now,
                        coolantTempCurrent = currentCoolantStr
                    )
                }
            }
            else -> {
                if (currentState.isInitialized) {
                    currentState.copy(coolantTempCurrent = currentCoolantStr)
                } else {
                    currentState
                }
            }
        }
    }
}
