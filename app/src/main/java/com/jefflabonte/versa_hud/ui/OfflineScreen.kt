package com.jefflabonte.versa_hud.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jefflabonte.versa_hud.ui.theme.ConnectionGray
import com.jefflabonte.versa_hud.ui.theme.ConnectionRed

/**
 * Displayed when the OBD-II link is lost mid-trip while auto-reconnect runs.
 * Stateless: all state arrives via parameters (UDF).
 */
@Composable
fun OfflineScreen(
    deviceName: String?,
    isReconnecting: Boolean = true,
    onRetry: () -> Unit,
    onChooseDevice: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(com.jefflabonte.versa_hud.R.string.offline_connection_lost),
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = ConnectionRed,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(
                    if (isReconnecting) {
                        com.jefflabonte.versa_hud.R.string.offline_attempting_reconnect
                    } else {
                        com.jefflabonte.versa_hud.R.string.offline_reconnect_stopped
                    }
                ),
                style = MaterialTheme.typography.bodyLarge.copy(color = colors.onBackground)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(com.jefflabonte.versa_hud.R.string.bluetooth_retry))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onChooseDevice,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(com.jefflabonte.versa_hud.R.string.offline_choose_device))
            }
            Spacer(modifier = Modifier.height(32.dp))

            deviceName?.let {
                Text(
                    text = stringResource(com.jefflabonte.versa_hud.R.string.offline_device, it),
                    style = MaterialTheme.typography.bodyMedium.copy(color = ConnectionGray)
                )
            }
        }
    }
}
