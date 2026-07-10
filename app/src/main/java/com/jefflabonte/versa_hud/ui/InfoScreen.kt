package com.jefflabonte.versa_hud.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.jefflabonte.versa_hud.VersahudUiState
import com.jefflabonte.versa_hud.InfoFormatter
import com.jefflabonte.versa_hud.ui.InfoItem
import java.util.Locale

/**
 * Displays the summary trip data (Distance, Average Speed, Time) using VersahudUiState.
 */
@Composable
fun InfoScreen(uiState: VersahudUiState) {
  val tripDistance = String.format(Locale.US, "%.2f km", uiState.tripData.distanceKm)
  val avgSpeed = InfoFormatter.formatAvgSpeed(uiState)
  val drivingTime = InfoFormatter.formatDrivingTime(uiState)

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
    Spacer(modifier = Modifier.height(24.dp))
    // Additional vehicle info
    InfoItem(label = "Fuel Level", value = uiState.tripData.fuelLevelCurrent?.toString() ?: "--")
    Spacer(modifier = Modifier.height(16.dp))
    InfoItem(label = "Coolant Temperature", value = uiState.tripData.coolantTempCurrent?.let { String.format(Locale.US, "%.1f°C", it) } ?: "--")
    Spacer(modifier = Modifier.height(8.dp))
    InfoItem(label = "Coolant Temp Start", value = uiState.tripData.coolantTempStartC ?: "--")
    Spacer(modifier = Modifier.height(8.dp))
    Spacer(modifier = Modifier.height(16.dp))
    InfoItem(label = "ATZ Status", value = uiState.atzInfo)
  }
}
