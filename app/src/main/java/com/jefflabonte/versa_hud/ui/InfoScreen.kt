package com.jefflabonte.versa_hud.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.jefflabonte.versa_hud.domain.model.TripData
import com.jefflabonte.versa_hud.domain.util.TripFormatter
import com.jefflabonte.versa_hud.ui.theme.HudMuted
import java.util.Locale

/**
 * Trip summary screen. Stateless: all state arrives via parameters (UDF).
 */
@Composable
fun InfoScreen(
    tripData: TripData,
    atzInfo: String
) {
    val colors = MaterialTheme.colorScheme
    val tripDistance = String.format(Locale.US, "%.2f km", tripData.distanceKm)

    val avgSpeed = TripFormatter.formatAvgSpeed(tripData)
    val drivingTime = TripFormatter.formatDrivingTime(tripData)
    val fuelConsumed = TripFormatter.formatFuelConsumed(tripData.fuelConsumedLiters)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(32.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(com.jefflabonte.versa_hud.R.string.screen_summary_subtitle),
            style = MaterialTheme.typography.bodyMedium.copy(color = HudMuted),
            modifier = Modifier.padding(bottom = 20.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                InfoItem(label = "Trip Distance", value = tripDistance)
                Spacer(modifier = Modifier.height(16.dp))
                InfoItem(label = "Average Speed", value = avgSpeed)
                Spacer(modifier = Modifier.height(16.dp))
                InfoItem(label = "Driving Time", value = drivingTime)
                Spacer(modifier = Modifier.height(16.dp))
                InfoItem(label = "Fuel Consumed", value = fuelConsumed)
                Spacer(modifier = Modifier.height(24.dp))
                InfoItem(
                    label = "Fuel Level",
                    value = tripData.fuelLevelCurrent?.let {
                        String.format(Locale.US, "%.1f %%", it)
                    } ?: "--"
                )
                Spacer(modifier = Modifier.height(16.dp))
                InfoItem(label = "Coolant Temperature", value = tripData.coolantTempCurrent ?: "--")
                Spacer(modifier = Modifier.height(8.dp))
                InfoItem(label = "Coolant Temp Start", value = tripData.coolantTempStartC ?: "--")
                Spacer(modifier = Modifier.height(24.dp))
                InfoItem(label = "ATZ Status", value = atzInfo)
            }
        }
    }
}
