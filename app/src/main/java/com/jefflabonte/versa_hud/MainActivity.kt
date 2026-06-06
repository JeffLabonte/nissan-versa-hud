package com.jefflabonte.versa_hud

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import java.util.Locale

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // Keep screen on
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

    setContent {
      MaterialTheme {
        VersahudApp()
      }
    }
  }
}

// AppDestinations enum
enum class AppDestinations {
  DASHBOARD, CONNECT, SUMMARY
}

@Composable
fun VersahudApp(viewModel: VersahudViewModel = viewModel(factory = VersahudViewModel.Factory)) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val adaptiveInfo = currentWindowAdaptiveInfo()

  // Auto-hide logic: if showNav is false, hide the navigation suite
  val navSuiteType = if (uiState.showNav) {
    NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(adaptiveInfo)
  } else {
    NavigationSuiteType.None
  }

  val context = LocalContext.current
  val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
  val bluetoothAdapter = bluetoothManager.adapter

  val permissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions()
  ) { _ -> }

  LaunchedEffect(Unit) {
    val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    } else {
      arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }
    permissionLauncher.launch(permissions)
  }

  // Auto-hide navigation after 3 seconds on the Dashboard
  LaunchedEffect(uiState.currentDestination, uiState.showNav) {
    if (uiState.currentDestination == AppDestinations.DASHBOARD && uiState.showNav) {
      delay(3000)
      viewModel.hideNav()
    }
  }

  NavigationSuiteScaffold(
    layoutType = navSuiteType,
    navigationSuiteItems = {
      item(
        selected = uiState.currentDestination == AppDestinations.DASHBOARD,
        onClick = { viewModel.setDestination(AppDestinations.DASHBOARD) },
        icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
        label = { Text("Dashboard") }
      )
      item(
        selected = uiState.currentDestination == AppDestinations.CONNECT,
        onClick = { viewModel.setDestination(AppDestinations.CONNECT) },
        icon = { Icon(Icons.Default.Bluetooth, contentDescription = "Bluetooth") },
        label = { Text("Bluetooth") }
      )
      item(
        selected = uiState.currentDestination == AppDestinations.SUMMARY,
        onClick = { viewModel.setDestination(AppDestinations.SUMMARY) },
        icon = { Icon(Icons.Default.Info, contentDescription = "Info") },
        label = { Text("Info") }
      )
    }
  ) {
    when (uiState.currentDestination) {
      AppDestinations.DASHBOARD -> DashboardScreen(
        speed = uiState.currentSpeed,
        lastUpdateMillis = uiState.lastUpdateMillis,
        isConnected = uiState.isConnected,
        connectedDeviceName = uiState.connectedDeviceName,
        onToggleNav = { viewModel.toggleNav() }
      )
      AppDestinations.CONNECT -> {
        @SuppressLint("MissingPermission")
        val pairedDevices = bluetoothAdapter?.bondedDevices?.toList() ?: emptyList()
        BluetoothScreen(
          pairedDevices = pairedDevices,
          onDeviceSelected = { viewModel.connectToDevice(it) }
        )
      }
      AppDestinations.SUMMARY -> InfoScreen(
        tripDistance = String.format(Locale.US, "%.1f km", uiState.tripData.distanceKm),
        avgSpeed = "--",
        drivingTime = "--"
      )
    }
  }
}

@Composable
fun BluetoothScreen(pairedDevices: List<BluetoothDevice>, onDeviceSelected: (BluetoothDevice) -> Unit) {
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black)
      .padding(16.dp)
  ) {
    item {
      @SuppressLint("MissingPermission")
      Text(
        text = "Select OBD-II Device",
        style = MaterialTheme.typography.headlineMedium.copy(color = Color.White),
        modifier = Modifier.padding(bottom = 16.dp)
      )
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
      HorizontalDivider(color = Color.DarkGray)
    }
  }
}

@Composable
fun InfoScreen(tripDistance: String, avgSpeed: String, drivingTime: String) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black)
      .padding(32.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    InfoItem(label = "Trip Distance", value = tripDistance)
    Spacer(modifier = Modifier.height(24.dp))
    InfoItem(label = "Average Speed", value = avgSpeed)
    Spacer(modifier = Modifier.height(24.dp))
    InfoItem(label = "Driving Time", value = drivingTime)
    Spacer(modifier = Modifier.height(24.dp))
  }
}

@Composable
fun InfoItem(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge.copy(color = Color.LightGray)
    )
    Text(
      text = value,
      style = MaterialTheme.typography.headlineSmall.copy(color = Color.White)
    )
  }
}

@Composable
fun DashboardScreen(
  speed: Int?,
  lastUpdateMillis: Long,
  isConnected: Boolean,
  connectedDeviceName: String?,
  onToggleNav: () -> Unit
) {
  val latencyMs = System.currentTimeMillis() - lastUpdateMillis
  val isStale = latencyMs > 2000
  val latencyDisplay = if (latencyMs < 1000) {
    "${latencyMs}ms"
  } else {
    String.format(Locale.US, "%.1fs", latencyMs / 1000.0)
  }

  val speedText = if (isStale) "--" else speed?.toString() ?: "--"

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black)
      .clickable { onToggleNav() },
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.graphicsLayer(rotationZ = 90f)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Center: Latency above Speed (fuel removed for Versa)
        Column(
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = latencyDisplay,
            style = MaterialTheme.typography.displaySmall.copy(
              color = if (isStale) Color(0xFFFF5555) else Color(0xFF00FF00),
              fontSize = 24.sp,
              fontWeight = FontWeight.Bold
            )
          )
          Text(
            text = if (isStale) "STALE" else (connectedDeviceName ?: "OK"),
            style = MaterialTheme.typography.labelSmall.copy(
              color = if (isStale) Color(0xFFFF5555) else Color.Gray,
              fontSize = 12.sp
            )
          )
          Spacer(modifier = Modifier.height(15.dp))
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 12.dp)
          ) {
            Text(
              text = speedText,
              style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 120.sp,
                color = Color.White
              ),
              maxLines = 1
            )
            Text(
              text = "KM/H",
              style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 32.sp,
                color = Color.White
              ),
              modifier = Modifier.padding(top = 4.dp),
              maxLines = 1
            )
          }
        }
      }
    }
  }
}
