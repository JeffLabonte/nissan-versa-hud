package com.jefflabonte.versa_hud

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

interface TripRepository {
    suspend fun saveTrip(tripData: TripData)
}

class FileTripRepository(private val context: Context) : TripRepository {
    override suspend fun saveTrip(tripData: TripData) {
        if (!tripData.isInitialized) return

        withContext(Dispatchers.IO) {
            try {
                val file = File(context.filesDir, "trip_history.csv")
                val isNewFile = !file.exists()

                val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                val timestamp = dateFormat.format(Date())

                val header = "Timestamp,Distance(km),FuelConsumed(L),FuelLevelStart(%),FuelLevelEnd(%),CoolantStart(C),CoolantEnd(C)\n"
                val line = String.format(
                    Locale.US,
                    "%s,%.2f,%.2f,%s,%s,%s,%s\n",
                    timestamp,
                    tripData.distanceKm,
                    tripData.fuelConsumedLiters,
                    tripData.fuelLevelStart?.toString() ?: "--",
                    tripData.fuelLevelCurrent?.toString() ?: "--",
                    tripData.coolantTempStartC ?: "--",
                    tripData.coolantTempCurrent ?: "--"
                )

                file.apply {
                    if (isNewFile) writeText(header)
                    appendText(line)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
