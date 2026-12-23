package com.jefflabonte.versa_hud.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.jefflabonte.versa_hud.R
import com.jefflabonte.versa_hud.domain.model.TripData
import com.jefflabonte.versa_hud.domain.util.TripFormatter
import java.text.NumberFormat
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
    val locale = LocalConfiguration.current.locales[0]
    val tripDistance = stringResource(
        R.string.info_distance_value,
        localizedNumber(tripData.distanceKm, 2, locale)
    )

    val avgSpeed = TripFormatter.formatAvgSpeed(tripData)
    val drivingTime = TripFormatter.formatDrivingTime(tripData)
    val fuelConsumed = TripFormatter.formatFuelConsumed(tripData.fuelConsumedLiters)
    val placeholder = stringResource(R.string.info_placeholder)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(32.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                InfoStatsRow(
                    { modifier -> InfoItem(stringResource(R.string.info_trip_distance), tripDistance, modifier) },
                    { modifier -> InfoItem(stringResource(R.string.info_average_speed), avgSpeed, modifier) },
                    { modifier -> InfoItem(stringResource(R.string.info_driving_time), drivingTime, modifier) },
                    { modifier -> InfoItem(stringResource(R.string.info_fuel_consumed), fuelConsumed, modifier) }
                )
                InfoStatsRow(
                    { modifier ->
                        InfoItem(
                            stringResource(R.string.info_fuel_level),
                            tripData.fuelLevelCurrent?.let {
                                stringResource(
                                    R.string.info_fuel_level_value,
                                    localizedNumber(it.toDouble(), 1, locale)
                                )
                            } ?: placeholder,
                            modifier
                        )
                    },
                    { modifier ->
                        InfoItem(
                            stringResource(R.string.info_coolant_temperature),
                            tripData.coolantTempCurrent ?: placeholder,
                            modifier
                        )
                    },
                    { modifier ->
                        InfoItem(
                            stringResource(R.string.info_coolant_temperature_start),
                            tripData.coolantTempStartC ?: placeholder,
                            modifier
                        )
                    },
                    { modifier -> InfoItem(stringResource(R.string.info_atz_status), atzInfo, modifier) }
                )
            }
        }
    }
}

@Composable
private fun InfoStatsRow(vararg items: @Composable (Modifier) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        maxItemsInEachRow = 2
    ) {
        items.forEach { item ->
            item(Modifier.weight(1f))
        }
    }
}

private fun localizedNumber(
    value: Number,
    maximumFractionDigits: Int,
    locale: Locale
): String =
    NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = maximumFractionDigits
        this.maximumFractionDigits = maximumFractionDigits
    }.format(value)
