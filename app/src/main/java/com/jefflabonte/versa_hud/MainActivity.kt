package com.jefflabonte.versa_hud

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jefflabonte.versa_hud.ui.BluetoothScreen
import com.jefflabonte.versa_hud.ui.InfoScreen
import com.jefflabonte.versa_hud.ui.OfflineScreen
import com.jefflabonte.versa_hud.ui.SettingsScreen
import com.jefflabonte.versa_hud.ui.DashboardScreen
import com.jefflabonte.versa_hud.ui.theme.VersahudTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay

internal const val DASHBOARD_NAV_AUTO_HIDE_DELAY_MS = 3000L

/**
 * The main activity for VersaHUD.
 *
 * Handles Compose UI initialization, edge-to-edge display, and the
 * keep-screen-on flag required during HUD operation.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            VersahudTheme {
                VersahudApp()
            }
        }
    }
}

private fun requiredPermissions(): Array<String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }
}

private fun Context.hasRequiredPermissions(): Boolean {
    return requiredPermissions().all {
        checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
    }
}

/**
 * Root composable. Owns the permission launcher (Activity-level API) while all
 * permission/connection state lives in the ViewModel (UDF).
 */
@Composable
fun VersahudApp(
    viewModel: VersahudViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val adaptiveInfo = currentWindowAdaptiveInfo()
    var permanentlyDenied by remember { mutableStateOf(false) }
    var permissionRequestAttempted by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result.values.all { it }
        viewModel.onPermissionsResult(granted)
        permanentlyDenied = if (granted) {
            false
        } else {
            permissionRequestAttempted && activity?.let { currentActivity ->
                requiredPermissions().any { permission ->
                    result[permission] == false &&
                        !ActivityCompat.shouldShowRequestPermissionRationale(currentActivity, permission)
                }
            } == true
        }
    }

    LaunchedEffect(Unit) {
        val granted = context.hasRequiredPermissions()
        viewModel.onPermissionsResult(granted)
        if (granted) {
            permanentlyDenied = false
        } else {
            permissionRequestAttempted = true
            permissionLauncher.launch(requiredPermissions())
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = context.hasRequiredPermissions()
                viewModel.onPermissionsResult(granted)
                if (granted) {
                    permanentlyDenied = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.currentDestination, uiState.showNav) {
        if (uiState.currentDestination == AppDestinations.DASHBOARD && uiState.showNav) {
            // Auto-hide the nav suite while driving to minimize distraction.
            delay(DASHBOARD_NAV_AUTO_HIDE_DELAY_MS)
            viewModel.hideNav()
        }
    }

    val navSuiteType = if (uiState.showNav) {
        NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(adaptiveInfo)
    } else {
        NavigationSuiteType.None
    }

    // Keep every destination, transient prompt, and startup overlay inside the
    // same safe area while allowing each screen to retain its own spacing.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
    ) {
        NavigationSuiteScaffold(
            layoutType = navSuiteType,
            navigationSuiteItems = {
                item(
                    selected = uiState.currentDestination == AppDestinations.DASHBOARD,
                    onClick = { viewModel.setDestination(AppDestinations.DASHBOARD) },
                    icon = {
                        Icon(
                            Icons.Default.Dashboard,
                            contentDescription = stringResource(R.string.nav_dashboard)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_dashboard)) }
                )
                item(
                    selected = uiState.currentDestination == AppDestinations.CONNECT,
                    onClick = { viewModel.setDestination(AppDestinations.CONNECT) },
                    icon = {
                        Icon(
                            Icons.Default.Bluetooth,
                            contentDescription = stringResource(R.string.nav_bluetooth)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_bluetooth)) }
                )
                item(
                    selected = uiState.currentDestination == AppDestinations.SUMMARY,
                    onClick = { viewModel.setDestination(AppDestinations.SUMMARY) },
                    icon = {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = stringResource(R.string.nav_info)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_info)) }
                )
                item(
                    selected = uiState.currentDestination == AppDestinations.SETTINGS,
                    onClick = { viewModel.setDestination(AppDestinations.SETTINGS) },
                    icon = {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = stringResource(R.string.nav_settings)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_settings)) }
                )
            }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                when {
                // Keep recovery context visible until reconnect succeeds or the user chooses a device.
                uiState.isReconnectRecoveryVisible -> OfflineScreen(
                    deviceName = uiState.connectedDeviceName,
                    isReconnecting = uiState.connectionStatus == ConnectionStatus.OFFLINE,
                    onRetry = { viewModel.retryConnection() },
                    onChooseDevice = {
                        viewModel.cancelReconnect()
                        viewModel.setDestination(AppDestinations.CONNECT)
                    }
                )
                else -> when (uiState.currentDestination) {
                    AppDestinations.DASHBOARD -> DashboardScreen(
                        context = DashboardContext(
                            speed = uiState.currentSpeed,
                            lastUpdateMillis = uiState.lastUpdateMillis,
                            obdProtocolLatencyMs = uiState.obdProtocolLatencyMs,
                            connectionStatus = uiState.connectionStatus,
                            connectedDeviceName = uiState.connectedDeviceName,
                            tripData = uiState.tripData
                        ),
                        onToggleNav = { viewModel.toggleNav() },
                        onRecover = { viewModel.setDestination(AppDestinations.CONNECT) }
                    )
                    AppDestinations.CONNECT -> {
                        if (uiState.permissionsGranted) {
                            BluetoothScreen(
                                pairedDevices = uiState.pairedDevices,
                                onDeviceSelected = { viewModel.connectToDeviceUi(it) },
                                onCancel = { viewModel.cancelReconnect() },
                                onRetry = { viewModel.retryConnection() },
                                onRefreshDevices = { viewModel.refreshPairedDevices() },
                                onOpenBluetoothSettings = {
                                    val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                                    if (intent.resolveActivity(context.packageManager) != null) {
                                        context.startActivity(intent)
                                    }
                                },
                                connectionFailure = uiState.connectionFailure,
                                status = uiState.atzInfo,
                                isConnecting = uiState.isConnecting,
                                isBluetoothEnabled = uiState.bluetoothEnabled,
                                pairedDevicesLoadStatus = uiState.pairedDevicesLoadStatus
                            )
                        } else {
                            PermissionPrompt(
                                permanentlyDenied = permanentlyDenied,
                                onGrant = {
                                    permissionRequestAttempted = true
                                    permissionLauncher.launch(requiredPermissions())
                                },
                                onOpenSettings = {
                                    context.startActivity(
                                        Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                    )
                                }
                            )
                        }
                    }
                    AppDestinations.SUMMARY -> InfoScreen(
                        tripData = uiState.tripData,
                        atzInfo = uiState.atzInfo
                    )
                    AppDestinations.SETTINGS -> {
                        val savedTripsState by viewModel.savedTripsState.collectAsStateWithLifecycle()
                        SettingsScreen(
                            savedTrips = savedTripsState.items,
                            onDeleteTrip = { viewModel.deleteTrip(it) },
                            fuelTankCapacityLiters = uiState.fuelTankCapacityLiters,
                            onFuelTankCapacityChanged = viewModel::setFuelTankCapacityLiters,
                            savedTripsLoadStatus = savedTripsState.status,
                            onRetrySavedTrips = viewModel::refreshSavedTrips,
                            onReturnToMonitoring = {
                                viewModel.setDestination(AppDestinations.DASHBOARD)
                            }
                        )
                    }
                }
            }
            }
        }
        if (!uiState.isStartupReady) {
            StartupSplash()
        }
    }
}

@Composable
internal fun StartupSplash() {
    val loadingDescription = stringResource(R.string.startup_loading)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .semantics {
                contentDescription = loadingDescription
                liveRegion = LiveRegionMode.Polite
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.startup_credit),
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.titleMedium
        )
    }
}

@Composable
private fun PermissionPrompt(
    permanentlyDenied: Boolean,
    onGrant: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(R.string.permission_required), color = colors.onBackground)
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(
                if (permanentlyDenied) {
                    R.string.permission_permanently_denied
                } else {
                    R.string.permission_bluetooth_rationale
                }
            ),
            color = colors.onBackground
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = if (permanentlyDenied) onOpenSettings else onGrant) {
            Text(
                stringResource(
                    if (permanentlyDenied) {
                        R.string.open_app_settings
                    } else {
                        R.string.grant_permissions
                    }
                )
            )
        }
    }
}
