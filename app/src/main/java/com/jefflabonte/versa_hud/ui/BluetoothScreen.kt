package com.jefflabonte.versa_hud

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
    onCancel: () -> Unit
) {
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black)
      .padding(16.dp)
  ) {
    item {
        @SuppressLint("MissingPermission")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Select OBD-II Device",
                style = MaterialTheme.typography.headlineMedium.copy(color = Color.White)
            )
            Button(onClick = { onCancel() }) {
                Text("Cancel")
            }
        }
    }
    items(pairedDevices) { device ->
      @SuppressLint("MissingPermission")
      val deviceName = device.name ?: "Unknown Device"
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clickable { onDeviceSelected(device) }
          .padding(vertical = 12.dp)
      ) {
        Text(
          text = deviceName,
          style = MaterialTheme.typography.bodyLarge.copy(color = Color.White)
        )
        Text(
          text = device.address,
          style = MaterialTheme.typography.bodySmall.copy(color = Color.LightGray)
        )
      }
      Divider(modifier = Modifier.fillMaxWidth(), color = Color.DarkGray)
    }
  }
}