package com.jefflabonte.versa_hud.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * Placeholder Composable for future settings UI implementation.
 */
@Composable
fun SettingsScreen() {
  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    Text("Settings Screen", style = MaterialTheme.typography.headlineMedium)
  }
}
