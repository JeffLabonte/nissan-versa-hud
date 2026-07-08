package com.jefflabonte.versa_hud

// Pure helper functions to make trip math and parsing testable outside the ViewModel
fun parseFuelRateToLph(fuelRateStr: String): Double {
  val match = Regex("[-+]?[0-9]*\\.?[0-9]+").find(fuelRateStr)
  return match?.value?.toDoubleOrNull() ?: 0.0
}

fun calculateNextTripData(prev: TripData, speedKmh: Double?, fuelRateLph: Double, dtHours: Double): TripData {
  val spd = speedKmh ?: 0.0
  return prev.copy(
    distanceKm = prev.distanceKm + spd * dtHours,
    fuelConsumedLiters = prev.fuelConsumedLiters + fuelRateLph * dtHours
  )
}

fun startTrip(fuelLevelStart: Float?): TripData = TripData(
  distanceKm = 0.0,
  fuelConsumedLiters = 0.0,
  fuelLevelStart = fuelLevelStart
)

fun endTrip(prev: TripData, fuelLevelNow: Float?): TripData = prev.copy(fuelLevelCurrent = fuelLevelNow)

fun isStale(lastUpdateMillis: Long, nowMillis: Long = System.currentTimeMillis(), thresholdMs: Long = 2000L): Boolean = (nowMillis - lastUpdateMillis) > thresholdMs
