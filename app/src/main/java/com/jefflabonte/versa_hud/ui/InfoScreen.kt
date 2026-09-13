package com.jefflabonte.versa_hud.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.jefflabonte.versa_hud.InfoFormatter
import com.jefflabonte.versa_hud.ObdParser
import com.jefflabonte.versa_hud.domain.model.TripData
import java.util.Locale

@Composable
fun InfoScreen(
    tripData: TripData,
    atzInfo: String
) {
    val tripDistance = String.format(Locale.US, "%.2f km", tripData.distanceKm)

    // Using existing formatters for now, will refactor them later
    val avgSpeed = InfoFormatter.formatAvgSpeed(tripData)
    val drivingTime = InfoFormatter.formatDrivingTime(tripData)
    val fuelConsumed = ObdParser.formatFuelConsumed(tripData.fuelConsumedLiters)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(32.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        InfoItem(label = "Trip Distance", value = tripDistance)
        Spacer(modifier = Modifier.height(16.dp))
        InfoItem(label = "Average Speed", value = avgSpeed)
        Spacer(modifier = Modifier.height(16.dp))
        InfoItem(label = "Driving Time", value = drivingTime)
        Spacer(modifier = Modifier.height(16.dp))
        InfoItem(label = "Fuel Consumed", value = fuelConsumed)

        Spacer(modifier = Modifier.height(24.dp))

        InfoItem(label = "Fuel Level", value = tripData.fuelLevelCurrent?.let { String.format(Locale.US, "%.1f %%", it) } ?: "--")
        Spacer(modifier = Modifier.height(16.dp))
        InfoItem(label = "Coolant Temperature", value = tripData.coolantTempCurrent ?: "--")
        Spacer(modifier = Modifier.height(8.dp))
        InfoItem(label = "Coolant Temp Start", value = tripData.coolantTempStartC ?: "--")

        Spacer(modifier = Modifier.height(24.dp))

        InfoItem(label = "ATZ Status", value = atzInfo)
    }
}
