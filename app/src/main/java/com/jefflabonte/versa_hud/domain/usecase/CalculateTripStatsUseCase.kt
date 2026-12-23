package com.jefflabonte.versa_hud.domain.usecase

import com.jefflabonte.versa_hud.domain.model.ObdMetrics
import com.jefflabonte.versa_hud.domain.model.TripData
import com.jefflabonte.versa_hud.domain.model.TripStateResult
import com.jefflabonte.versa_hud.domain.model.TripTransition
import javax.inject.Inject

/**
 * Pure state machine that folds one OBD metrics cycle into the active [TripData].
 *
 * Guardrails (see ARCHITECTURE_README.md):
 * - Accumulation is skipped when the update gap exceeds [MAX_ACCUMULATION_GAP_MS]
 *   to prevent overestimating distance/fuel after long pauses or signal loss.
 */
class CalculateTripStatsUseCase @Inject constructor() {

    companion object {
        const val MAX_ACCUMULATION_GAP_MS = 15000L

        /** RPM above this value is treated as "engine running". */
        const val ENGINE_ON_RPM_THRESHOLD = 400
    }

    fun calculateNextTripState(
        metrics: ObdMetrics,
        currentState: TripData,
        lastUpdateMillis: Long,
        now: Long,
        isCarOn: Boolean,
        fuelTankCapacityLiters: Double? = null
    ): TripStateResult {
        val carNowOn = (metrics.rpm ?: 0) > ENGINE_ON_RPM_THRESHOLD
        val wasRunning = isCarOn

        val fuelRateLph = metrics.fuelRate ?: 0.0
        val currentCoolantStr = metrics.coolantTemperature?.let { "$it °C" } ?: "--"

        val (nextTripData, transition) = when {
            carNowOn && !wasRunning -> {
                TripData(
                    isInitialized = true,
                    fuelLevelStart = metrics.fuelLevel,
                    fuelLevelCurrent = metrics.fuelLevel,
                    startTimeMillis = now,
                    lastKnownTimestamp = now,
                    coolantTempStartC = currentCoolantStr,
                    coolantTempCurrent = currentCoolantStr
                ) to TripTransition.STARTED
            }
            !carNowOn && wasRunning -> {
                currentState.copy(
                    fuelLevelCurrent = metrics.fuelLevel,
                    endTimeMillis = now,
                    coolantTempCurrent = currentCoolantStr
                ) to TripTransition.ENDED
            }
            carNowOn && wasRunning -> {
                val timeSinceLastUpdate = now - lastUpdateMillis
                val dtHours = timeSinceLastUpdate / 3600000.0
                if (timeSinceLastUpdate <= MAX_ACCUMULATION_GAP_MS && dtHours > 0.0) {
                    val distance = (metrics.speed ?: 0) * dtHours
                    val fuel = if (fuelRateLph.isFinite() && fuelRateLph > 0.0) {
                        fuelRateLph * dtHours
                    } else {
                        val startLevel = currentState.fuelLevelStart
                        val currentLevel = metrics.fuelLevel
                        val fallbackConsumed = if (
                            fuelTankCapacityLiters != null &&
                            fuelTankCapacityLiters.isFinite() &&
                            fuelTankCapacityLiters > 0.0 &&
                            startLevel != null &&
                            currentLevel != null &&
                            startLevel in 0f..100f &&
                            currentLevel in 0f..100f &&
                            startLevel > currentLevel
                        ) {
                            (startLevel - currentLevel) / 100.0 * fuelTankCapacityLiters
                        } else {
                            0.0
                        }

                        // Fuel level is a trip-wide fallback. Do not add it repeatedly
                        // or transient gauge changes will inflate the total.
                        val previousFallback = if (
                            fuelTankCapacityLiters != null &&
                            fuelTankCapacityLiters.isFinite() &&
                            fuelTankCapacityLiters > 0.0 &&
                            currentState.fuelLevelStart != null &&
                            currentState.fuelLevelCurrent != null &&
                            currentState.fuelLevelStart in 0f..100f &&
                            currentState.fuelLevelCurrent in 0f..100f &&
                            currentState.fuelLevelStart > currentState.fuelLevelCurrent
                        ) {
                            (currentState.fuelLevelStart - currentState.fuelLevelCurrent) /
                                100.0 * fuelTankCapacityLiters
                        } else {
                            0.0
                        }
                        val fallbackTotal = if (
                            kotlin.math.abs(
                                currentState.fuelConsumedLiters - previousFallback
                            ) < 0.000001
                        ) {
                            fallbackConsumed
                        } else {
                            maxOf(currentState.fuelConsumedLiters, fallbackConsumed)
                        }
                        fallbackTotal - currentState.fuelConsumedLiters
                    }
                    currentState.copy(
                        distanceKm = currentState.distanceKm + distance,
                        fuelConsumedLiters = currentState.fuelConsumedLiters + fuel,
                        fuelLevelCurrent = metrics.fuelLevel ?: currentState.fuelLevelCurrent,
                        lastKnownTimestamp = now,
                        coolantTempCurrent = currentCoolantStr
                    ) to null
                } else {
                    currentState.copy(
                        fuelLevelCurrent = metrics.fuelLevel ?: currentState.fuelLevelCurrent,
                        lastKnownTimestamp = now,
                        coolantTempCurrent = currentCoolantStr
                    ) to null
                }
            }
            else -> {
                if (currentState.isInitialized) {
                    currentState.copy(coolantTempCurrent = currentCoolantStr) to null
                } else {
                    currentState to null
                }
            }
        }

        return TripStateResult(tripData = nextTripData, transition = transition)
    }
}
