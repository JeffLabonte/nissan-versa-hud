package com.jefflabonte.versa_hud.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.jefflabonte.versa_hud.ConnectionStatus
import com.jefflabonte.versa_hud.DashboardContext
import com.jefflabonte.versa_hud.domain.model.TripData
import com.jefflabonte.versa_hud.ui.theme.ConnectionGray
import com.jefflabonte.versa_hud.ui.theme.ConnectionGreen
import com.jefflabonte.versa_hud.ui.theme.ConnectionRed
import com.jefflabonte.versa_hud.ui.theme.ConnectionYellow
import com.jefflabonte.versa_hud.ui.theme.HudAccent
import com.jefflabonte.versa_hud.ui.theme.HudMuted
import com.jefflabonte.versa_hud.ui.theme.hudMetric
import com.jefflabonte.versa_hud.ui.theme.hudSpeed
import com.jefflabonte.versa_hud.ui.theme.hudSpeedUnit
import com.jefflabonte.versa_hud.ui.theme.hudStatus
import com.jefflabonte.versa_hud.ui.theme.hudStaleMessage
import com.jefflabonte.versa_hud.ui.theme.hudTripSummary
import kotlinx.coroutines.delay
import java.util.Locale

private const val TRIP_TIME_TICK_MS = 1000L

/**
 * Stateful wrapper that keeps trip elapsed time live while the dashboard is
 * visible, then delegates to the stateless [DashboardContent].
 */
@Composable
fun DashboardScreen(
    context: DashboardContext,
    onToggleNav: () -> Unit,
    onRecover: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var tripTimeNowMillis by remember { mutableLongStateOf(context.lastUpdateMillis) }

    val isLive = context.connectionStatus == ConnectionStatus.CONNECTED
    LaunchedEffect(context.tripData.startTimeMillis, context.connectionStatus) {
        while (isLive) {
            tripTimeNowMillis = System.currentTimeMillis()
            delay(TRIP_TIME_TICK_MS)
        }
    }
    val tripTimeEndMillis = if (isLive) {
        tripTimeNowMillis
    } else {
        context.tripData.endTimeMillis ?: context.lastUpdateMillis
    }
    val tripElapsedMillis = elapsedTripMillis(context.tripData, tripTimeEndMillis)
    val averageSpeed = if (tripElapsedMillis > 0L) {
        context.tripData.distanceKm / (tripElapsedMillis / 3_600_000.0)
    } else {
        0.0
    }
    val latencyDisplay = context.obdProtocolLatencyMs?.let { latencyMillis ->
        if (latencyMillis < 1000) "$latencyMillis ms"
        else String.format(Locale.US, "%.1fs", latencyMillis / 1000.0)
    } ?: "--"
    val speedText = if (!isLive) "--" else context.speed?.toString() ?: "--"
    val statusText = when (context.connectionStatus) {
        ConnectionStatus.DISCONNECTED -> stringResource(com.jefflabonte.versa_hud.R.string.connection_disconnected)
        ConnectionStatus.CONNECTING -> stringResource(com.jefflabonte.versa_hud.R.string.connection_connecting)
        ConnectionStatus.STALE -> stringResource(com.jefflabonte.versa_hud.R.string.connection_stale)
        ConnectionStatus.OFFLINE -> stringResource(
            com.jefflabonte.versa_hud.R.string.connection_offline_reconnecting
        )
        ConnectionStatus.RECONNECT_STOPPED -> stringResource(
            com.jefflabonte.versa_hud.R.string.connection_reconnect_stopped
        )
        ConnectionStatus.CONNECTED -> context.connectedDeviceName
            ?: stringResource(com.jefflabonte.versa_hud.R.string.connection_connected)
    }
    val statusColor = when (context.connectionStatus) {
        ConnectionStatus.DISCONNECTED -> ConnectionRed
        ConnectionStatus.CONNECTING, ConnectionStatus.OFFLINE,
        ConnectionStatus.RECONNECT_STOPPED -> ConnectionYellow
        ConnectionStatus.STALE -> ConnectionGray
        ConnectionStatus.CONNECTED -> ConnectionGreen
    }

    DashboardContent(
        speedText = speedText,
        latencyDescription = stringResource(
            com.jefflabonte.versa_hud.R.string.dashboard_latency_description,
            latencyDisplay
        ),
        showLatencyIcon = isLive,
        connectionDescription = stringResource(
            com.jefflabonte.versa_hud.R.string.dashboard_connection_description,
            statusText
        ),
        statusText = statusText,
        tripMetrics = TripMetrics(
            distanceKm = context.tripData.distanceKm,
            elapsedMillis = tripElapsedMillis,
            averageSpeedKmh = averageSpeed,
            fuelConsumedLiters = context.tripData.fuelConsumedLiters,
            fuelLevelPercent = context.tripData.fuelLevelCurrent
        ),
        statusColor = statusColor,
        onToggleNav = onToggleNav,
        onRecover = onRecover,
        staleAgeSeconds = ((System.currentTimeMillis() - context.lastUpdateMillis)
            .coerceAtLeast(0L) / 1000L),
        modifier = modifier
    )
}

/**
 * Stateless HUD dashboard. Navigation is toggled by a dedicated control so
 * metric content remains independently accessible.
 */
@Composable
private fun DashboardContent(
    speedText: String,
    latencyDescription: String,
    showLatencyIcon: Boolean,
    connectionDescription: String,
    statusText: String,
    tripMetrics: TripMetrics,
    statusColor: Color,
    onToggleNav: () -> Unit,
    onRecover: () -> Unit,
    staleAgeSeconds: Long,
    modifier: Modifier
) {
    val colors = MaterialTheme.colorScheme
    val navigationDescription = stringResource(
        com.jefflabonte.versa_hud.R.string.dashboard_toggle_navigation
    )
    val speedDescription = stringResource(
        com.jefflabonte.versa_hud.R.string.dashboard_current_speed,
        speedText
    )
    val staleMessage = stringResource(
        com.jefflabonte.versa_hud.R.string.dashboard_stale_message,
        staleAgeSeconds
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .then(modifier),
        contentAlignment = Alignment.Center
    ) {
        val density = LocalDensity.current
        val speedFontSize = adaptiveSpeedFontSize(maxWidth, maxHeight, density.fontScale)

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onToggleNav,
                modifier = Modifier.semantics {
                    contentDescription = navigationDescription
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = null,
                    tint = colors.onBackground
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Bluetooth,
                    contentDescription = connectionDescription,
                    tint = statusColor,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = statusText,
                    color = colors.onBackground,
                    style = MaterialTheme.typography.hudStatus,
                    maxLines = 1
                )
            }
            if (showLatencyIcon) {
                Icon(
                    imageVector = Icons.Default.Speed,
                    contentDescription = latencyDescription,
                    tint = ConnectionGray,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (statusColor == ConnectionGray) {
                Text(
                    text = staleMessage,
                    color = colors.onBackground,
                    style = MaterialTheme.typography.hudStaleMessage,
                    modifier = Modifier.semantics {
                        contentDescription = staleMessage
                    }
                )
                Button(onClick = onRecover) {
                    Text(stringResource(com.jefflabonte.versa_hud.R.string.dashboard_reconnect))
                }
            } else {
                Text(
                    text = speedText,
                    style = MaterialTheme.typography.hudSpeed.copy(fontSize = speedFontSize),
                    color = colors.onBackground,
                    modifier = Modifier.semantics {
                        contentDescription = speedDescription
                    }
                )
            }
            Text(
                text = stringResource(com.jefflabonte.versa_hud.R.string.dashboard_speed_unit),
                style = MaterialTheme.typography.hudSpeedUnit,
                color = HudAccent,
            )
            TripMetricsContent(tripMetrics)
        }
    }
}

private data class TripMetrics(
    val distanceKm: Double,
    val elapsedMillis: Long,
    val averageSpeedKmh: Double,
    val fuelConsumedLiters: Double,
    val fuelLevelPercent: Float?
)

@Composable
private fun TripMetricsContent(metrics: TripMetrics) {
    val format = Locale.US
    val colors = MaterialTheme.colorScheme
    val fuelLevel = metrics.fuelLevelPercent?.let { String.format(format, "%.0f", it) } ?: "--"
    Surface(
        modifier = Modifier
            .padding(top = 20.dp)
            .fillMaxWidth(0.9f),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(com.jefflabonte.versa_hud.R.string.dashboard_trip_summary),
                style = MaterialTheme.typography.hudTripSummary,
                color = HudMuted
            )
            Text(
                stringResource(
                    com.jefflabonte.versa_hud.R.string.dashboard_fuel_level,
                    fuelLevel
                ),
                color = colors.onSurface,
                style = MaterialTheme.typography.hudMetric,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                stringResource(
                    com.jefflabonte.versa_hud.R.string.dashboard_distance,
                    String.format(format, "%.2f", metrics.distanceKm)
                ),
                color = colors.onSurface,
                style = MaterialTheme.typography.hudMetric,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                stringResource(
                    com.jefflabonte.versa_hud.R.string.dashboard_elapsed_time,
                    formatElapsedTime(metrics.elapsedMillis)
                ),
                color = colors.onSurface,
                style = MaterialTheme.typography.hudMetric,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                stringResource(
                    com.jefflabonte.versa_hud.R.string.dashboard_average_speed,
                    String.format(format, "%.1f", metrics.averageSpeedKmh)
                ),
                color = colors.onSurface,
                style = MaterialTheme.typography.hudMetric,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                stringResource(
                    com.jefflabonte.versa_hud.R.string.dashboard_fuel_consumed,
                    String.format(format, "%.2f", metrics.fuelConsumedLiters)
                ),
                color = colors.onSurface,
                style = MaterialTheme.typography.hudMetric,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

    }
}

internal fun adaptiveSpeedFontSize(
    maxWidth: Dp,
    maxHeight: Dp,
    fontScale: Float
): TextUnit {
    return (
        minOf(maxWidth.value * 0.28f, maxHeight.value * 0.22f) /
            fontScale
        ).coerceIn(48f, 116f).sp
}

private fun elapsedTripMillis(tripData: TripData, endMillis: Long): Long {
    val startMillis = tripData.startTimeMillis ?: return 0L
    return (endMillis - startMillis).coerceAtLeast(0L)
}

private fun formatElapsedTime(elapsedMillis: Long): String {
    val totalSeconds = elapsedMillis / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}
