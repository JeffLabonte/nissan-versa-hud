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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Info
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

  var permissionsGranted by remember {
    mutableStateOf(
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
      } else {
        context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
      }
    )
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions()
  ) { result ->
    permissionsGranted = result.values.all { it }
  }

  LaunchedEffect(Unit) {
    if (!permissionsGranted) {
      val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
      } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
      }
      permissionLauncher.launch(permissions)
    }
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
        if (permissionsGranted) {
          @SuppressLint("MissingPermission")
          val pairedDevices = bluetoothAdapter?.bondedDevices?.toList() ?: emptyList()
          BluetoothScreen(
            pairedDevices = pairedDevices,
            onDeviceSelected = { viewModel.connectToDevice(it) }
          )
        } else {
          Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("Bluetooth permissions required", color = Color.White)
              Spacer(Modifier.height(8.dp))
              Text(
                "Tap to Grant",
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable {
                  val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
                  } else {
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
                  }
                  permissionLauncher.launch(permissions)
                }
              )
            }
          }
        }
      }
      AppDestinations.SUMMARY -> InfoScreen(uiState = uiState)
    }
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
