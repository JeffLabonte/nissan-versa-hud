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
import androidx.compose.runtime.rememberCoroutineScope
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
import com.jefflabonte.versa_hud.ui.BluetoothScreen
import com.jefflabonte.versa_hud.ui.InfoScreen
import com.jefflabonte.versa_hud.ui.SettingsScreen
import kotlinx.coroutines.delay
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            MaterialTheme {
                VersahudApp()
            }
        }
    }
}

@Composable
fun VersahudApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    val bluetoothAdapter = bluetoothManager.adapter

    val obdManager = remember { ObdManager() }
    val settingsRepository = remember { DataStoreSettingsRepository(context) }
    val tripRepository = remember { FileTripRepository(context) }

    val viewModel: VersahudViewModel = viewModel(
        factory = VersahudViewModel.Factory(
            obdManager = obdManager,
            settingsRepository = settingsRepository,
            tripRepository = tripRepository
        )
    )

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
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result -> permissionsGranted = result.values.all { it } }

    LaunchedEffect(Unit) {
        if (!permissionsGranted) {
            val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT) else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
            permissionLauncher.launch(perms)
        }
    }

    LaunchedEffect(uiState.currentDestination, uiState.showNav) {
        if (uiState.currentDestination == AppDestinations.DASHBOARD && uiState.showNav) {
            delay(3000)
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
            item(selected = uiState.currentDestination == AppDestinations.DASHBOARD, onClick = { viewModel.setDestination(AppDestinations.DASHBOARD) }, icon = { Icon(Icons.Default.Dashboard, "Dashboard") }, label = { Text("Dashboard") })
            item(selected = uiState.currentDestination == AppDestinations.CONNECT, onClick = { viewModel.setDestination(AppDestinations.CONNECT) }, icon = { Icon(Icons.Default.Bluetooth, "Bluetooth") }, label = { Text("Bluetooth") })
            item(selected = uiState.currentDestination == AppDestinations.SUMMARY, onClick = { viewModel.setDestination(AppDestinations.SUMMARY) }, icon = { Icon(Icons.Default.Info, "Info") }, label = { Text("Info") })
            item(selected = uiState.currentDestination == AppDestinations.SETTINGS, onClick = { viewModel.setDestination(AppDestinations.SETTINGS) }, icon = { Icon(Icons.Default.Settings, "Settings") }, label = { Text("Settings") })
        }
    ) {
        when (uiState.currentDestination) {
            AppDestinations.DASHBOARD -> {
                val dashboardContext = DashboardContext(
                    speed = uiState.currentSpeed,
                    lastUpdateMillis = uiState.lastUpdateMillis,
                    isConnected = uiState.isConnected,
                    connectedDeviceName = uiState.connectedDeviceName
                )
                DashboardScreen(context = dashboardContext, onToggleNav = { viewModel.toggleNav() })
            }
            AppDestinations.CONNECT -> {
                if (permissionsGranted) {
                    @SuppressLint("MissingPermission")
                    val devices = bluetoothAdapter?.bondedDevices?.toList() ?: emptyList()
                    BluetoothScreen(
                        pairedDevices = devices,
                        onDeviceSelected = { viewModel.connectToDevice(it) },
                        onCancel = { viewModel.cancelReconnect() },
                        status = uiState.atzInfo,
                        isConnecting = uiState.isConnecting
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().background(Color.Black),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Bluetooth permissions required", color = Color.White)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Tap to Grant",
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable {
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
            AppDestinations.SUMMARY -> InfoScreen(uiState = uiState)
            AppDestinations.SETTINGS -> SettingsScreen()
        }
    }
}

@Composable
fun DashboardScreen(context: DashboardContext, onToggleNav: () -> Unit) {
    val latencyMs = System.currentTimeMillis() - context.lastUpdateMillis
    val isStale = latencyMs > 2000
    val latencyDisplay = if (latencyMs < 1000) "$latencyMs ms" else String.format(Locale.US, "%.1fs", latencyMs / 1000.0)
    val speedText = if (isStale) "--" else context.speed?.toString() ?: "--"
    Box(modifier = Modifier.fillMaxSize().background(Color.Black).clickable { onToggleNav() }, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.graphicsLayer(rotationZ = 90f)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(latencyDisplay, style = MaterialTheme.typography.displaySmall.copy(color = if (isStale) Color(0xFFFF5555) else Color.Green), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(if (isStale) "STALE" else context.connectedDeviceName ?: "OK", style = MaterialTheme.typography.labelSmall.copy(color = if (isStale) Color(0xFFFF5555) else Color.Gray), fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(15.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 12.dp)) {
                        Text(speedText, style = MaterialTheme.typography.displayLarge.copy(fontSize = 120.sp, color = Color.White), maxLines = 1)
                        Text("KM/H", style = MaterialTheme.typography.headlineMedium.copy(fontSize = 32.sp, color = Color.White), modifier = Modifier.padding(top = 4.dp), maxLines = 1)
                    }
                }
            }
        }
    }
}
