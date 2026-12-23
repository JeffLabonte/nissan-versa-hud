package com.jefflabonte.versa_hud.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.jefflabonte.versa_hud.domain.model.TripData
import com.jefflabonte.versa_hud.CollectionLoadStatus
import com.jefflabonte.versa_hud.ui.theme.HudMuted
import androidx.compose.foundation.shape.RoundedCornerShape
import java.text.DateFormat
import java.util.Date
import java.text.NumberFormat
import java.util.Locale

/**
 * Lists persisted trip summaries with per-trip delete.
 * Stateless: all state arrives via parameters (UDF).
 */
@Composable
fun SettingsScreen(
    savedTrips: List<TripData>,
    onDeleteTrip: (TripData) -> Unit,
    fuelTankCapacityLiters: Double? = null,
    onFuelTankCapacityChanged: (Double?) -> Unit = {},
    savedTripsLoadStatus: CollectionLoadStatus = CollectionLoadStatus.LOADED,
    onRetrySavedTrips: () -> Unit = {},
    onReturnToMonitoring: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    var capacityText by remember {
        mutableStateOf(fuelTankCapacityLiters?.toString().orEmpty())
    }
    var committedCapacityText by remember {
        mutableStateOf(fuelTankCapacityLiters?.toString().orEmpty())
    }
    var isEditing by remember { mutableStateOf(false) }
    var capacityFeedback by remember { mutableStateOf<String?>(null) }
    var tripPendingDeletion by remember { mutableStateOf<TripData?>(null) }
    var deletionFeedback by remember { mutableStateOf<String?>(null) }
    val invalidCapacityMessage = stringResource(
        com.jefflabonte.versa_hud.R.string.fuel_tank_capacity_invalid
    )
    val failedCapacityMessage = stringResource(
        com.jefflabonte.versa_hud.R.string.fuel_tank_capacity_save_failed
    )
    val savedCapacityMessage = stringResource(
        com.jefflabonte.versa_hud.R.string.fuel_tank_capacity_saved
    )
    val removedCapacityMessage = stringResource(
        com.jefflabonte.versa_hud.R.string.fuel_tank_capacity_removed
    )
    val tripDeletedMessage = stringResource(
        com.jefflabonte.versa_hud.R.string.trip_deleted
    )
    val loadingTripsMessage = stringResource(
        com.jefflabonte.versa_hud.R.string.saved_trips_loading
    )

    LaunchedEffect(fuelTankCapacityLiters) {
        if (!isEditing) {
            val value = fuelTankCapacityLiters?.toString().orEmpty()
            capacityText = value
            committedCapacityText = value
        }
    }

    fun commitCapacity() {
        if (capacityText == committedCapacityText) return

        val capacity = capacityText.toDoubleOrNull()
        if (capacityText.isNotBlank() &&
            (capacity == null || !capacity.isFinite() || capacity <= 0.0)
        ) {
            capacityFeedback = failedCapacityMessage
            return
        }

        onFuelTankCapacityChanged(capacity?.takeIf { it > 0.0 })
        committedCapacityText = capacityText
        capacityFeedback = if (capacityText.isBlank()) removedCapacityMessage else savedCapacityMessage
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Text(
            text = stringResource(com.jefflabonte.versa_hud.R.string.saved_trips),
            style = MaterialTheme.typography.headlineMedium.copy(color = colors.onBackground),
            modifier = Modifier.padding(vertical = 16.dp)
        )

        Text(
            text = stringResource(com.jefflabonte.versa_hud.R.string.fuel_tank_capacity),
            style = MaterialTheme.typography.titleMedium.copy(color = colors.onBackground)
        )
        OutlinedTextField(
            value = capacityText,
            onValueChange = { value ->
                capacityText = value
                capacityFeedback = null
            },
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focusState ->
                    if (focusState.isFocused) {
                        isEditing = true
                    } else if (isEditing) {
                        commitCapacity()
                        isEditing = false
                    }
                },
            singleLine = true,
            isError = capacityText.isNotBlank() &&
                (capacityText.toDoubleOrNull()?.let { it <= 0.0 || !it.isFinite() } != false),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    commitCapacity()
                    isEditing = false
                    focusManager.clearFocus()
                }
            ),
            label = {
                Text(stringResource(com.jefflabonte.versa_hud.R.string.fuel_tank_capacity_label))
            },
            supportingText = {
                Text(
                    stringResource(
                        if (capacityText.isNotBlank() &&
                            (capacityText.toDoubleOrNull()?.let {
                                it <= 0.0 || !it.isFinite()
                            } != false)
                        ) {
                            com.jefflabonte.versa_hud.R.string.fuel_tank_capacity_invalid
                        } else {
                            com.jefflabonte.versa_hud.R.string.fuel_tank_capacity_help
                        }
                    )
                )
            }
        )
        capacityFeedback?.let { feedback ->
            Text(
                text = feedback,
                modifier = Modifier.semantics {
                    liveRegion = LiveRegionMode.Polite
                },
                color = if (capacityText.isNotBlank() &&
                    (capacityText.toDoubleOrNull()?.let { it <= 0.0 || !it.isFinite() } != false)
                ) {
                    colors.error
                } else {
                    colors.primary
                }
            )
        }
        Spacer(Modifier.height(16.dp))

        if (savedTripsLoadStatus == CollectionLoadStatus.LOADING) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        modifier = Modifier.semantics {
                            liveRegion = LiveRegionMode.Polite
                            contentDescription = loadingTripsMessage
                        }
                    )
                    Text(
                        stringResource(com.jefflabonte.versa_hud.R.string.saved_trips_loading),
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
        } else if (savedTripsLoadStatus == CollectionLoadStatus.ERROR) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(com.jefflabonte.versa_hud.R.string.saved_trips_load_failed),
                        color = colors.error,
                        modifier = Modifier.semantics {
                            liveRegion = LiveRegionMode.Polite
                        }
                    )
                    Button(
                        onClick = onRetrySavedTrips,
                        modifier = Modifier.padding(top = 12.dp)
                    ) {
                        Text(stringResource(com.jefflabonte.versa_hud.R.string.bluetooth_retry))
                    }
                }
            }
        } else if (savedTrips.isEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Text(
                        stringResource(com.jefflabonte.versa_hud.R.string.saved_trips_empty),
                        color = HudMuted
                    )
                    Text(
                        text = stringResource(
                            com.jefflabonte.versa_hud.R.string.saved_trips_empty_guidance
                        ),
                        modifier = Modifier.padding(top = 8.dp),
                        color = colors.onBackground
                    )
                    Button(
                        onClick = onReturnToMonitoring,
                        modifier = Modifier.padding(top = 16.dp)
                    ) {
                        Text(
                            stringResource(
                                com.jefflabonte.versa_hud.R.string.saved_trips_return_to_monitoring
                            )
                        )
                    }
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(savedTrips, key = { it.id }) { trip ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        TripItem(trip = trip, onDelete = { tripPendingDeletion = trip })
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
        deletionFeedback?.let { feedback ->
            Text(
                text = feedback,
                modifier = Modifier.semantics {
                    liveRegion = LiveRegionMode.Polite
                },
                color = colors.primary
            )
        }
    }

    tripPendingDeletion?.let { trip ->
        AlertDialog(
            onDismissRequest = { tripPendingDeletion = null },
            title = {
                Text(stringResource(com.jefflabonte.versa_hud.R.string.trip_delete_title))
            },
            text = {
                Text(stringResource(com.jefflabonte.versa_hud.R.string.trip_delete_message))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTrip(trip)
                        tripPendingDeletion = null
                        deletionFeedback = tripDeletedMessage
                    }
                ) {
                    Text(stringResource(com.jefflabonte.versa_hud.R.string.trip_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { tripPendingDeletion = null }) {
                    Text(stringResource(com.jefflabonte.versa_hud.R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun TripItem(trip: TripData, onDelete: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val locale = LocalConfiguration.current.locales[0]

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = formatDate(
                    trip.lastKnownTimestamp,
                    stringResource(com.jefflabonte.versa_hud.R.string.trip_unknown_date)
                ),
                style = MaterialTheme.typography.titleMedium.copy(
                    color = colors.onBackground,
                    fontWeight = FontWeight.Bold
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = 2,
                modifier = Modifier.fillMaxWidth()
            ) {
                TripStat(
                    label = stringResource(com.jefflabonte.versa_hud.R.string.trip_distance),
                    modifier = Modifier.weight(1f),
                    value = stringResource(
                        com.jefflabonte.versa_hud.R.string.trip_distance_value,
                        NumberFormat.getNumberInstance(locale).apply {
                            minimumFractionDigits = 2
                            maximumFractionDigits = 2
                        }.format(trip.distanceKm)
                    )
                )
                TripStat(
                    label = stringResource(com.jefflabonte.versa_hud.R.string.trip_fuel),
                    modifier = Modifier.weight(1f),
                    value = stringResource(
                        com.jefflabonte.versa_hud.R.string.trip_fuel_value,
                        NumberFormat.getNumberInstance(locale).apply {
                            minimumFractionDigits = 2
                            maximumFractionDigits = 2
                        }.format(trip.fuelConsumedLiters)
                    )
                )
                TripStat(
                    label = stringResource(com.jefflabonte.versa_hud.R.string.trip_coolant),
                    modifier = Modifier.weight(1f),
                    value = trip.coolantTempCurrent ?: "--"
                )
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
                contentDescription = stringResource(com.jefflabonte.versa_hud.R.string.trip_delete),
                tint = HudMuted
            )
        }
    }
}

private fun formatDate(timestamp: Long?, unknownDate: String): String {
    return timestamp?.let {
        DateFormat.getDateTimeInstance(
            DateFormat.MEDIUM,
            DateFormat.SHORT,
            Locale.getDefault()
        ).format(Date(it))
    } ?: unknownDate
}

@Composable
private fun TripStat(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.semantics(mergeDescendants = true) {}) {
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
