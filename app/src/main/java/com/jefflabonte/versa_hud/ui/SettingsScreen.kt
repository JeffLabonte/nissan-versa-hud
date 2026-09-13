package com.jefflabonte.versa_hud.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jefflabonte.versa_hud.domain.model.TripData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    savedTrips: List<TripData>,
    onRefresh: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Text(
            text = "Saved Trips",
            style = MaterialTheme.typography.headlineMedium.copy(color = Color.White),
            modifier = Modifier.padding(top = 16.dp, bottom = 16.dp)
        )

        if (savedTrips.isEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text("No saved trips found", color = Color.LightGray)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f)
            ) {
                items(savedTrips) { trip ->
                    TripItem(trip)
                    HorizontalDivider(color = Color.DarkGray, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        Button(
            onClick = onRefresh,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.DarkGray,
                contentColor = Color.White
            )
        ) {
            Text("Refresh List")
        }
    }
}

@Composable
fun TripItem(trip: TripData) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        val date = trip.lastKnownTimestamp?.let {
            SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date(it))
        } ?: "Unknown Date"

        Text(
            text = date,
            style = MaterialTheme.typography.titleMedium.copy(
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            TripStat(label = "Distance", value = String.format(Locale.US, "%.2f km", trip.distanceKm))
            TripStat(label = "Fuel", value = String.format(Locale.US, "%.2f L", trip.fuelConsumedLiters))
            TripStat(label = "Coolant", value = trip.coolantTempCurrent ?: "--")
        }
    }
}

@Composable
fun TripStat(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = Color.LightGray)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(color = Color.White)
        )
    }
}
