package com.jefflabonte.versa_hud.ui

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jefflabonte.versa_hud.VersahudUiState

/**
 * Displayed when the connection to the OBD-II adapter is lost.
 */
@Composable
fun OfflineScreen(uiState: VersahudUiState, onCancel: () -> Unit) {
    val TAG = "OfflineScreen"
    Log.v(TAG, "Recomposing OfflineScreen: device=${uiState.connectedDeviceName}")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "CONNECTION LOST",
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = Color.Red,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Attempting to reconnect...",
                style = MaterialTheme.typography.bodyLarge.copy(color = Color.White)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = {
                Log.d(TAG, "Cancel button clicked")
                onCancel()
            }) {
                Text("Cancel")
            }
            Spacer(modifier = Modifier.height(32.dp))

            // Show some context if we have it
            uiState.connectedDeviceName?.let {
                Text(
                    text = "Device: $it",
                    style = MaterialTheme.typography.bodyMedium.copy(color = Color.Gray)
                )
            }
        }
    }
}
