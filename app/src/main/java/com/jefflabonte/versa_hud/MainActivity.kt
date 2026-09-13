package com.jefflabonte.versa_hud

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jefflabonte.versa_hud.ui.BluetoothScreen
import com.jefflabonte.versa_hud.ui.InfoScreen
import com.jefflabonte.versa_hud.ui.SettingsScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * The main activity for VersaHUD.
 *
 * This activity handles the initialization of the Compose UI, enables edge-to-edge display,
 * and manages system-level flags such as keeping the screen on during HUD operation.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    companion object {
        private const val TAG = "MainActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "onCreate: Activity starting")
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            MaterialTheme {
                VersahudApp()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Log.d(TAG, "onStart")
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "onResume")
    }

    override fun onPause() {
        super.onPause()
        Log.d(TAG, "onPause")
    }

    override fun onStop() {
        super.onStop()
        Log.d(TAG, "onStop")
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "onDestroy")
    }
}

/**
 * Root Composable for the VersaHUD application.
 *
 * Manages the top-level application state, including:
 * - Bluetooth and Location permissions.
 * - Navigation between main app destinations (Dashboard, Bluetooth, Info, Settings).
 * - Global side effects like automatic navigation bar hiding and trip saving on disconnect.
 */
@Composable
fun VersahudApp(
    viewModel: VersahudViewModel = hiltViewModel()
) {
    val tag = "VersahudApp"
    val context = LocalContext.current
    val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    val bluetoothAdapter = bluetoothManager.adapter

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val adaptiveInfo = currentWindowAdaptiveInfo()

    var permissionsGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED &&
                context.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
            } else {
                context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    Log.v(tag, "Recomposing VersahudApp - Destination: ${uiState.currentDestination}, Permissions: $permissionsGranted")

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        permissionsGranted = result.values.all { it }
        Log.d(tag, "Permissions result: $result, overallGranted: $permissionsGranted")
    }

    LaunchedEffect(Unit) {
        Log.d(tag, "LaunchedEffect(Unit): Initial permission check")
        if (!permissionsGranted) {
            val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
            } else {
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
            }
            Log.d(tag, "Requesting permissions: ${perms.joinToString()}")
            permissionLauncher.launch(perms)
        }
    }

    LaunchedEffect(uiState.connectionStatus) {
        if (uiState.currentDestination == AppDestinations.DASHBOARD && uiState.connectionStatus == ConnectionStatus.DISCONNECTED) {
            // Trip ended due to disconnection or explicit save trigger - Save the summary data!
            Log.d(tag, "Connection status changed to DISCONNECTED. Attempting to save trip summary.")
            viewModel.saveTripSummary()
        }
    }

    LaunchedEffect(uiState.currentDestination, uiState.showNav) {
        if (uiState.currentDestination == AppDestinations.DASHBOARD && uiState.showNav) {
            Log.d(tag, "Dashboard active & nav shown - scheduling auto-hide in 3s")
            delay(3000)
            Log.d(tag, "Hiding nav bar automatically")
            viewModel.hideNav()
        }
    }

    val navSuiteType = if (uiState.showNav) {
        NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(adaptiveInfo)
    } else {
        NavigationSuiteType.None
    }

    NavigationSuiteScaffold(
        layoutType = navSuiteType,
        navigationSuiteItems = {
            item(selected = uiState.currentDestination == AppDestinations.DASHBOARD, onClick = {
                Log.d(tag, "Nav click: DASHBOARD")
                viewModel.setDestination(AppDestinations.DASHBOARD)
            }, icon = { Icon(Icons.Default.Dashboard, "Dashboard") }, label = { Text("Dashboard") })
            item(selected = uiState.currentDestination == AppDestinations.CONNECT, onClick = {
                Log.d(tag, "Nav click: CONNECT")
                viewModel.setDestination(AppDestinations.CONNECT)
            }, icon = { Icon(Icons.Default.Bluetooth, "Bluetooth") }, label = { Text("Bluetooth") })
            item(selected = uiState.currentDestination == AppDestinations.SUMMARY, onClick = {
                Log.d(tag, "Nav click: SUMMARY")
                viewModel.setDestination(AppDestinations.SUMMARY)
            }, icon = { Icon(Icons.Default.Info, "Info") }, label = { Text("Info") })
            item(selected = uiState.currentDestination == AppDestinations.SETTINGS, onClick = {
                Log.d(tag, "Nav click: SETTINGS")
                viewModel.setDestination(AppDestinations.SETTINGS)
            }, icon = { Icon(Icons.Default.Settings, "Settings") }, label = { Text("Settings") })
        }
    ) {
        Log.v(tag, "Rendering main content for destination: ${uiState.currentDestination}")
        when (uiState.currentDestination) {
            AppDestinations.DASHBOARD -> {
                val dashboardContext = DashboardContext(
                    speed = uiState.currentSpeed,
                    lastUpdateMillis = uiState.lastUpdateMillis,
                    obdProtocolLatencyMs = uiState.obdProtocolLatencyMs,
                    connectionStatus = uiState.connectionStatus,
                    connectedDeviceName = uiState.connectedDeviceName
                )
                DashboardScreen(context = dashboardContext, onToggleNav = {
                    Log.d(tag, "Dashboard clicked - toggling nav")
                    viewModel.toggleNav()
                })
            }
            AppDestinations.CONNECT -> {
                if (permissionsGranted) {
                    @SuppressLint("MissingPermission")
                    val devices = bluetoothAdapter?.bondedDevices?.toList() ?: emptyList()
                    BluetoothScreen(
                        pairedDevices = devices,
                        onDeviceSelected = {
                            Log.d(tag, "Device selected: ${it.name}")
                            viewModel.connectToDevice(it)
                        },
                        onCancel = {
                            Log.d(tag, "Connection attempt canceled")
                            viewModel.cancelReconnect()
                        },
                        status = uiState.atzInfo,
                        isConnecting = uiState.isConnecting
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Bluetooth permissions required", color = Color.White)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Tap to Grant",
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable {
                                Log.d(tag, "Manual permission grant click")
                                permissionLauncher.launch(
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                                        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
                                    else
                                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
                                )
                            }
                        )
                    }
                }
            }
            AppDestinations.SUMMARY -> InfoScreen(
                tripData = uiState.tripData,
                atzInfo = uiState.atzInfo
            )
            AppDestinations.SETTINGS -> {
                val savedTrips by viewModel.savedTrips.collectAsStateWithLifecycle()
                SettingsScreen(
                    savedTrips = savedTrips,
                    onRefresh = { /* Hilt ViewModel refresh is automatic if we observe the Flow */ }
                )
            }
        }
    }
}

/**
 * Screen displaying the Head-Up Display (HUD).
 *
 * @param context Current data context for the dashboard.
 * @param onToggleNav Callback to show or hide the navigation menu.
 */
@Composable
fun DashboardScreen(context: DashboardContext, onToggleNav: () -> Unit) {
    val tag = "DashboardScreen"
    val latencyMs = System.currentTimeMillis() - context.lastUpdateMillis

    // The app considers itself live if it's receiving fresh data.
    val isLive = context.connectionStatus == ConnectionStatus.CONNECTED

    Log.v(tag, "Recomposing Dashboard: Speed=${context.speed}, Status=${context.connectionStatus}")

    val latencyDisplay = if (latencyMs < 1000) "$latencyMs ms" else String.format(Locale.US, "%.1fs", latencyMs / 1000.0)
    val speedText = if (!isLive) "--" else context.speed?.toString() ?: "--"

    val statusText = when (context.connectionStatus) {
        ConnectionStatus.DISCONNECTED -> "DISCONNECTED"
        ConnectionStatus.CONNECTING -> "CONNECTING"
        ConnectionStatus.STALE -> "STALE"
        ConnectionStatus.CONNECTED -> context.connectedDeviceName ?: "CONNECTED"
    }

    val statusColor = when (context.connectionStatus) {
        ConnectionStatus.DISCONNECTED -> Color.Red
        ConnectionStatus.CONNECTING -> Color.Yellow
        ConnectionStatus.STALE -> Color.Gray
        ConnectionStatus.CONNECTED -> Color.Green
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { onToggleNav() },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = speedText,
                fontSize = 120.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "km/h",
                fontSize = 24.sp,
                color = Color.Gray
            )
        }

        // Connection status at bottom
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
            if (isLive) {
                Text(
                    text = "Latency: $latencyDisplay",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
        }
    }
}
