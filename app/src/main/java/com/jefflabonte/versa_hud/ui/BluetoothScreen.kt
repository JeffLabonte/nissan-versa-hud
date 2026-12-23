package com.jefflabonte.versa_hud.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.jefflabonte.versa_hud.DeviceUi
import com.jefflabonte.versa_hud.ConnectionFailure
import com.jefflabonte.versa_hud.CollectionLoadStatus
import com.jefflabonte.versa_hud.ui.theme.ConnectionGray
import com.jefflabonte.versa_hud.ui.theme.HudMuted
import androidx.compose.foundation.shape.RoundedCornerShape

/**
 * Displays the list of paired OBD-II adapters for selection.
 * Stateless: all state arrives via parameters (UDF).
 */
@Composable
fun BluetoothScreen(
    pairedDevices: List<DeviceUi>,
    onDeviceSelected: (DeviceUi) -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit = {},
    onRefreshDevices: () -> Unit = {},
    onOpenBluetoothSettings: () -> Unit = {},
    connectionFailure: ConnectionFailure? = null,
    status: String = "",
    isConnecting: Boolean = false,
    isBluetoothEnabled: Boolean = true,
    pairedDevicesLoadStatus: CollectionLoadStatus = CollectionLoadStatus.LOADED
) {
    val colors = MaterialTheme.colorScheme
    val connectionProgressDescription = stringResource(
        com.jefflabonte.versa_hud.R.string.bluetooth_connection_in_progress
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.padding(vertical = 20.dp)) {
            Text(
                text = stringResource(com.jefflabonte.versa_hud.R.string.bluetooth_select_device),
                style = MaterialTheme.typography.headlineMedium.copy(color = colors.onBackground)
            )
        }

        if (!isBluetoothEnabled) {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                Text(
                    text = stringResource(com.jefflabonte.versa_hud.R.string.bluetooth_disabled),
                    color = colors.onBackground
                )
                Text(
                    text = stringResource(
                        com.jefflabonte.versa_hud.R.string.bluetooth_enable_pairing_guidance
                    ),
                    color = colors.onBackground,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Button(
                    onClick = onOpenBluetoothSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(com.jefflabonte.versa_hud.R.string.bluetooth_open_settings))
                }
            }
        } else if (pairedDevicesLoadStatus == CollectionLoadStatus.LOADING) {
            LoadingMessage(
                message = stringResource(com.jefflabonte.versa_hud.R.string.bluetooth_loading_devices)
            )
        } else if (pairedDevicesLoadStatus == CollectionLoadStatus.ERROR) {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                Text(
                    text = stringResource(com.jefflabonte.versa_hud.R.string.bluetooth_load_failed),
                    color = colors.error,
                    modifier = Modifier.semantics {
                        liveRegion = LiveRegionMode.Polite
                    }
                )
                Button(
                    onClick = onRefreshDevices,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(com.jefflabonte.versa_hud.R.string.bluetooth_retry))
                }
            }
        } else if (pairedDevices.isEmpty()) {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                Text(
                    text = stringResource(com.jefflabonte.versa_hud.R.string.bluetooth_no_paired_devices),
                    color = colors.onBackground
                )
                Text(
                    text = stringResource(
                        com.jefflabonte.versa_hud.R.string.bluetooth_pairing_guidance
                    ),
                    color = colors.onBackground,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Button(
                    onClick = onOpenBluetoothSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(com.jefflabonte.versa_hud.R.string.bluetooth_open_settings))
                }

            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(pairedDevices, key = { it.address }) { device ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        DeviceRow(
                            device = device,
                            enabled = !isConnecting,
                            onClick = { onDeviceSelected(device) }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }

        Button(
            onClick = onRefreshDevices,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text(stringResource(com.jefflabonte.versa_hud.R.string.bluetooth_refresh_devices))
        }

        if (isConnecting || connectionFailure != null ||
            (status.isNotEmpty() && status != "Not Connected")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (status.isNotEmpty() && status != "Not Connected") {
                    Text(
                        text = status,
                        style = MaterialTheme.typography.bodyMedium.copy(color = HudMuted),
                        modifier = Modifier
                            .padding(bottom = 8.dp)
                            .semantics {
                                liveRegion = LiveRegionMode.Polite
                            }
                    )
                }
                connectionFailure?.let { failure ->
                    Text(
                        text = stringResource(
                            when (failure) {
                                ConnectionFailure.PAIRING ->
                                    com.jefflabonte.versa_hud.R.string.bluetooth_failure_pairing
                                ConnectionFailure.TIMEOUT ->
                                    com.jefflabonte.versa_hud.R.string.bluetooth_failure_timeout
                                ConnectionFailure.ADAPTER ->
                                    com.jefflabonte.versa_hud.R.string.bluetooth_failure_adapter
                                ConnectionFailure.UNKNOWN ->
                                    com.jefflabonte.versa_hud.R.string.bluetooth_failure_unknown
                            }
                        ),
                        style = MaterialTheme.typography.bodyMedium.copy(color = colors.error),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Button(
                        onClick = onRetry,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(com.jefflabonte.versa_hud.R.string.bluetooth_retry))
                    }
                }
                if (isConnecting) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(bottom = 8.dp)
                            .semantics {
                                contentDescription = connectionProgressDescription
                            }
                    )
                    Button(
                        onClick = onCancel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text(stringResource(com.jefflabonte.versa_hud.R.string.bluetooth_stop_connection))
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingMessage(message: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.semantics {
                contentDescription = message
            }
        )
        Text(message)
    }
}

@Composable
private fun DeviceRow(
    device: DeviceUi,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val connectDescription = stringResource(
        com.jefflabonte.versa_hud.R.string.bluetooth_connect_to_device,
        device.displayName,
        device.address
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp)
            .semantics {
                contentDescription = connectDescription
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Bluetooth,
            contentDescription = null,
            tint = if (enabled) colors.onBackground else ConnectionGray
        )
        Column {
            Text(
                text = device.displayName,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = if (enabled) colors.onBackground else ConnectionGray
                )
            )
            Text(
                text = device.address,
                style = MaterialTheme.typography.bodySmall.copy(color = HudMuted)
            )
        }
    }
}
