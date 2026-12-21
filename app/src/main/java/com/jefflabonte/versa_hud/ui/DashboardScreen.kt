package com.jefflabonte.versa_hud.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jefflabonte.versa_hud.ConnectionStatus
import com.jefflabonte.versa_hud.DashboardContext
import com.jefflabonte.versa_hud.ui.theme.ConnectionGray
import com.jefflabonte.versa_hud.ui.theme.ConnectionGreen
import com.jefflabonte.versa_hud.ui.theme.ConnectionRed
import com.jefflabonte.versa_hud.ui.theme.ConnectionYellow
import kotlinx.coroutines.delay
import java.util.Locale

private const val LATENCY_TICK_MS = 1000L

/**
 * Stateful wrapper that keeps the latency readout live by ticking once per
 * second while the dashboard is visible, then delegates to the stateless
 * [DashboardContent].
 */
@Composable
fun DashboardScreen(context: DashboardContext, onToggleNav: () -> Unit) {
    var latencyMillis by remember { mutableLongStateOf(0L) }

    LaunchedEffect(context.lastUpdateMillis) {
        while (true) {
            latencyMillis = System.currentTimeMillis() - context.lastUpdateMillis
            delay(LATENCY_TICK_MS)
        }
    }

    val isLive = context.connectionStatus == ConnectionStatus.CONNECTED
    val latencyDisplay = if (latencyMillis < 1000) "$latencyMillis ms"
    else String.format(Locale.US, "%.1fs", latencyMillis / 1000.0)
    val speedText = if (!isLive) "--" else context.speed?.toString() ?: "--"
    val statusText = when (context.connectionStatus) {
        ConnectionStatus.DISCONNECTED -> stringResource(com.jefflabonte.versa_hud.R.string.connection_disconnected)
        ConnectionStatus.CONNECTING -> stringResource(com.jefflabonte.versa_hud.R.string.connection_connecting)
        ConnectionStatus.STALE -> stringResource(com.jefflabonte.versa_hud.R.string.connection_stale)
        ConnectionStatus.OFFLINE -> stringResource(
            com.jefflabonte.versa_hud.R.string.connection_offline_reconnecting
        )
        ConnectionStatus.CONNECTED -> context.connectedDeviceName
            ?: stringResource(com.jefflabonte.versa_hud.R.string.connection_connected)
    }
    val statusColor = when (context.connectionStatus) {
        ConnectionStatus.DISCONNECTED -> ConnectionRed
        ConnectionStatus.CONNECTING, ConnectionStatus.OFFLINE -> ConnectionYellow
        ConnectionStatus.STALE -> ConnectionGray
        ConnectionStatus.CONNECTED -> ConnectionGreen
    }

    DashboardContent(
        speedText = speedText,
        latencyText = if (isLive) {
            stringResource(com.jefflabonte.versa_hud.R.string.dashboard_latency, latencyDisplay)
        } else {
            null
        },
        statusText = statusText,
        statusColor = statusColor,
        onToggleNav = onToggleNav
    )
}

/**
 * Stateless HUD dashboard. The full-screen tap area toggles the navigation
 * suite (48dp+ touch target: the whole screen).
 */
@Composable
private fun DashboardContent(
    speedText: String,
    latencyText: String?,
    statusText: String,
    statusColor: Color,
    onToggleNav: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val navigationDescription = stringResource(
        com.jefflabonte.versa_hud.R.string.dashboard_toggle_navigation
    )
    val speedDescription = stringResource(
        com.jefflabonte.versa_hud.R.string.dashboard_current_speed,
        speedText
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggleNav
            )
            .semantics {
                contentDescription = navigationDescription
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = speedText,
                fontSize = 120.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onBackground,
                modifier = Modifier.semantics {
                    contentDescription = speedDescription
                }
            )
            Text(
                text = stringResource(com.jefflabonte.versa_hud.R.string.dashboard_speed_unit),
                fontSize = 24.sp,
                color = ConnectionGray
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = statusText,
                color = statusColor,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            if (latencyText != null) {
                Text(
                    text = latencyText,
                    color = ConnectionGray,
                    fontSize = 14.sp
                )
            }
        }
    }
}
