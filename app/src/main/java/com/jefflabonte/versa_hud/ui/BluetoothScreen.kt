package com.jefflabonte.versa_hud.ui

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Displays the list of paired Bluetooth devices for OBD-II selection.
 */
@Composable
fun BluetoothScreen(
    pairedDevices: List<BluetoothDevice>,
    onDeviceSelected: (BluetoothDevice) -> Unit,
    onCancel: () -> Unit,
    status: String = "",
    isConnecting: Boolean = false
) {
    val TAG = "BluetoothScreen"
    Log.v(TAG, "Recomposing BluetoothScreen: status=$status, isConnecting=$isConnecting, deviceCount=${pairedDevices.size}")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Text(
            text = "Select OBD-II Device",
            style = MaterialTheme.typography.headlineMedium.copy(color = Color.White),
            modifier = Modifier.padding(top = 16.dp, bottom = 16.dp)
        )

        LazyColumn(
            modifier = Modifier.weight(1f)
        ) {
            items(pairedDevices) { device ->
                @SuppressLint("MissingPermission")
                val deviceName = device.name ?: "Unknown Device"
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isConnecting) {
                            Log.d(TAG, "Device selected from list: $deviceName (${device.address})")
                            onDeviceSelected(device)
                        }
                        .padding(vertical = 12.dp)
                ) {
                    Text(
                        text = deviceName,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = if (isConnecting) Color.Gray else Color.White
                        )
                    )
                    Text(
                        text = device.address,
                        style = MaterialTheme.typography.bodySmall.copy(color = Color.LightGray)
                    )
                }
                HorizontalDivider(modifier = Modifier.fillMaxWidth(), color = Color.DarkGray)
            }
        }

        // Connection status and Stop button area at the bottom
        // Shown only in the context of an active or recent connection attempt
        if (isConnecting || (status.isNotEmpty() && status != "Not Connected")) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (status.isNotEmpty() && status != "Not Connected") {
                    Text(
                        text = status,
                        style = MaterialTheme.typography.bodyMedium.copy(color = Color.LightGray),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                if (isConnecting) {
                    Button(
                        onClick = {
                            Log.d(TAG, "Cancel button clicked")
                            onCancel()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Stop Connection")
                    }
                }
            }
        }
    }
}
