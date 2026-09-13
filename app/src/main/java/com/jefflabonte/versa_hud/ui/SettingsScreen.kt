package com.jefflabonte.versa_hud.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jefflabonte.versa_hud.domain.model.TripData
import com.jefflabonte.versa_hud.ui.theme.HudDivider
import com.jefflabonte.versa_hud.ui.theme.HudMuted
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lists persisted trip summaries with per-trip delete.
 * Stateless: all state arrives via parameters (UDF).
 */
@Composable
fun SettingsScreen(
    savedTrips: List<TripData>,
    onDeleteTrip: (TripData) -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Text(
            text = "Saved Trips",
            style = MaterialTheme.typography.headlineMedium.copy(color = colors.onBackground),
            modifier = Modifier.padding(vertical = 16.dp)
        )

        if (savedTrips.isEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text("No saved trips found", color = HudMuted)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(savedTrips, key = { it.id }) { trip ->
                    TripItem(trip = trip, onDelete = { onDeleteTrip(trip) })
                    HorizontalDivider(color = HudDivider, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun TripItem(trip: TripData, onDelete: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = formatDate(trip.lastKnownTimestamp),
                style = MaterialTheme.typography.titleMedium.copy(
                    color = colors.onBackground,
                    fontWeight = FontWeight.Bold
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                TripStat(
                    label = "Distance",
                    value = String.format(Locale.US, "%.2f km", trip.distanceKm)
                )
                TripStat(
                    label = "Fuel",
                    value = String.format(Locale.US, "%.2f L", trip.fuelConsumedLiters)
                )
                TripStat(label = "Coolant", value = trip.coolantTempCurrent ?: "--")
            }
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .padding(start = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Delete trip",
                tint = HudMuted
            )
        }
    }
}

private fun formatDate(timestamp: Long?): String {
    return timestamp?.let {
        SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date(it))
    } ?: "Unknown Date"
}

@Composable
private fun TripStat(label: String, value: String) {
    val colors = MaterialTheme.colorScheme
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = HudMuted)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(color = colors.onBackground)
        )
    }
}
