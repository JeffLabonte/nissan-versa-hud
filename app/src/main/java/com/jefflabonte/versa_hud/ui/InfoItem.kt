package com.jefflabonte.versa_hud
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Reusable composable item displaying a label and its corresponding value in a clean, dark-themed manner.
 */
@Composable
fun InfoItem(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge.copy(color = Color.LightGray)
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.headlineSmall.copy(color = Color.White)
    )
  }
}