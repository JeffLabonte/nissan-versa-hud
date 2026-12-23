package com.jefflabonte.versa_hud

import android.bluetooth.BluetoothDevice
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jefflabonte.versa_hud.domain.model.ObdMetrics
import com.jefflabonte.versa_hud.domain.model.TripData
import com.jefflabonte.versa_hud.domain.model.TripTransition
import com.jefflabonte.versa_hud.domain.repository.TripRepository
import com.jefflabonte.versa_hud.domain.repository.SettingsRepository
import com.jefflabonte.versa_hud.domain.system.BluetoothDeviceSource
import com.jefflabonte.versa_hud.domain.system.TimeProvider
import com.jefflabonte.versa_hud.domain.usecase.CalculateTripStatsUseCase
import com.jefflabonte.versa_hud.domain.usecase.GetObdMetricsUseCase
import com.jefflabonte.versa_hud.domain.usecase.ManageConnectionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.jefflabonte.versa_hud.di.IoDispatcher
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeoutException
import javax.inject.Inject

data class CollectionUiState<T>(
    val status: CollectionLoadStatus,
    val items: List<T> = emptyList()
)

@HiltViewModel
class VersahudViewModel @Inject constructor(
    private val getObdMetricsUseCase: GetObdMetricsUseCase,
    private val manageConnectionUseCase: ManageConnectionUseCase,
    private val settingsRepository: SettingsRepository,
    private val calculateTripStatsUseCase: CalculateTripStatsUseCase,
    private val tripRepository: TripRepository,
    private val bluetoothDeviceSource: BluetoothDeviceSource,
    private val timeProvider: TimeProvider,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val TAG = "VersahudViewModel"

    companion object {
        /**
         * Data is stale when no OBD response has arrived for this long.
         * Must exceed the polling interval (2s) plus expected command round-trip time.
         */
        const val STALE_TIMEOUT_MS = 5000L
        const val RECONNECT_DELAY_MS = 3000L
    }

    private val _uiState = MutableStateFlow(VersahudUiState())
    val uiState: StateFlow<VersahudUiState> = _uiState.asStateFlow()

    private val savedTripsRefresh = MutableStateFlow(0)
    val savedTripsState: StateFlow<CollectionUiState<TripData>> = savedTripsRefresh
        .flatMapLatest {
            tripRepository.getAllTrips()
                .map { trips ->
                    CollectionUiState(
                        status = CollectionLoadStatus.LOADED,
                        items = trips
                    )
                }
                .onStart {
                    emit(CollectionUiState(status = CollectionLoadStatus.LOADING))
                }
                .catch {
                    emit(CollectionUiState(status = CollectionLoadStatus.ERROR))
                }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            CollectionUiState(status = CollectionLoadStatus.LOADING)
        )

    /** Compatibility projection for callers that only need the loaded trip list. */
    val savedTrips: StateFlow<List<TripData>> = savedTripsState
        .map { it.items }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var connectionJob: Job? = null
    private var reconnectJob: Job? = null
    private var connectionAttempt = 0L
    private val connectionMutex = Mutex()
    private val tripSaveMutex = Mutex()

    /** True once the current trip has been persisted; prevents duplicate rows. */
    private var tripSaved = false
    private var lastConnectionDevice: BluetoothDevice? = null
    private var lastConnectionTarget: DeviceUi? = null
    private var recoveryOverlayRequested = false

    init {
        Log.d(TAG, "ViewModel initialized")
        startSettingsFlow()
        startCoreLogicFlow()
    }

    private fun startSettingsFlow() {
        settingsRepository.fuelTankCapacityLiters
            .onEach { capacity ->
                _uiState.update { it.copy(fuelTankCapacityLiters = capacity) }
            }
            .launchIn(viewModelScope)
    }

    fun setFuelTankCapacityLiters(capacityLiters: Double?) {
        viewModelScope.launch(ioDispatcher) {
            settingsRepository.saveFuelTankCapacityLiters(
                capacityLiters?.takeIf { it.isFinite() && it > 0.0 }
            )
        }
    }

    private fun startCoreLogicFlow() {
        Log.d(TAG, "Starting core logic flow")
        getObdMetricsUseCase().onEach { metrics ->
            val now = timeProvider.nowMillis()
            if (metrics != null) {
                calculateState(metrics, now)
            } else {
                if (!manageConnectionUseCase.isConnected()) {
                    handleLinkLoss(now)
                } else {
                    _uiState.update { state ->
                        state.copy(
                            connectionStatus = when {
                                state.connectionStatus == ConnectionStatus.CONNECTING -> ConnectionStatus.CONNECTING
                                (now - state.lastUpdateMillis) > STALE_TIMEOUT_MS -> ConnectionStatus.STALE
                                else -> state.connectionStatus
                            }
                        )
                    }
                }
            }
        }.launchIn(viewModelScope)
    }

    // region Permissions

    /**
     * Called from the Activity after a (re)check or grant of runtime permissions.
     * Refreshes the paired-device list and attempts to restore the last connection.
     */
    fun onPermissionsResult(granted: Boolean) {
        _uiState.update {
            it.copy(
                permissionsChecked = true,
                startupInitializationComplete = if (granted) {
                    it.startupInitializationComplete
                } else {
                    true
                },
                permissionsGranted = granted
            )
        }
        if (!granted) return

        refreshPairedDevices()

        // Startup auto-reconnect (SPEC 4): restore the last used OBD adapter.
        if (_uiState.value.connectionStatus == ConnectionStatus.DISCONNECTED &&
            reconnectJob?.isActive != true
        ) {
            connectionJob = viewModelScope.launch {
                manageConnectionUseCase.getSavedDevice()?.let { connectToDevice(it) }
            }
        }
    }

    fun refreshPairedDevices() {
        if (!_uiState.value.permissionsGranted) return
        _uiState.update {
            it.copy(
                pairedDevicesLoadStatus = CollectionLoadStatus.LOADING,
                pairedDevicesLoadError = false
            )
        }
        viewModelScope.launch(ioDispatcher) {
            runCatching {
                val bluetoothEnabled = bluetoothDeviceSource.isEnabled()
                val devices = if (bluetoothEnabled) {
                    bluetoothDeviceSource.pairedDevices()
                        .map { DeviceUi(address = it.address, name = bluetoothDeviceSource.displayName(it)) }
                } else {
                    emptyList()
                }
                bluetoothEnabled to devices
            }.onSuccess { (bluetoothEnabled, devices) ->
                _uiState.update {
                    it.copy(
                        bluetoothEnabled = bluetoothEnabled,
                        pairedDevices = devices,
                        pairedDevicesLoadStatus = CollectionLoadStatus.LOADED,
                        pairedDevicesLoadError = false,
                        startupInitializationComplete = true,
                        connectionFailure = null
                    )
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        pairedDevices = emptyList(),
                        pairedDevicesLoadStatus = CollectionLoadStatus.ERROR,
                        pairedDevicesLoadError = true,
                        startupInitializationComplete = true
                    )
                }
            }
        }
    }

    fun refreshSavedTrips() {
        savedTripsRefresh.update { it + 1 }
    }

    // endregion

    // region Connection

    fun connectToDevice(device: BluetoothDevice) {
        Log.i(TAG, "Connecting to device")
        lastConnectionDevice = device
        lastConnectionTarget = DeviceUi(
            address = device.address,
            name = bluetoothDeviceSource.displayName(device)
        )
        val previousConnectionJob = connectionJob
        previousConnectionJob?.cancel()
        reconnectJob?.cancel()
        reconnectJob = null
        val attempt = ++connectionAttempt
        connectionJob = viewModelScope.launch {
            previousConnectionJob?.join()
            _uiState.update {
                it.copy(
                    connectionStatus = ConnectionStatus.CONNECTING,
                    connectionFailure = null
                )
            }
            establishConnection(device, attempt)
        }
    }

    /** Bridge for UI selections: resolves the framework device from a [DeviceUi]. */
    fun connectToDeviceUi(device: DeviceUi) {
        lastConnectionTarget = device
        val real = bluetoothDeviceSource.getRemoteDevice(device.address)
        if (real == null) {
            connectionAttempt++
            connectionJob?.cancel()
            connectionJob = null
            reconnectJob?.cancel()
            reconnectJob = null
            lastConnectionDevice = null
            _uiState.update {
                it.copy(
                    connectionStatus = ConnectionStatus.DISCONNECTED,
                    atzInfo = "Not Connected",
                    connectionFailure = ConnectionFailure.PAIRING
                )
            }
            return
        }
        connectToDevice(real)
    }

    private fun classifyConnectionFailure(error: Throwable?): ConnectionFailure = when {
        error is SocketTimeoutException || error is TimeoutException ||
            error?.message?.contains("timeout", ignoreCase = true) == true ->
            ConnectionFailure.TIMEOUT
        error is SecurityException || error?.message?.contains("permission", ignoreCase = true) == true ->
            ConnectionFailure.PAIRING
        error is IOException -> ConnectionFailure.ADAPTER
        else -> ConnectionFailure.UNKNOWN
    }

    private suspend fun establishConnection(device: BluetoothDevice, attempt: Long) {
        if (attempt != connectionAttempt) return
        _uiState.update {
            it.copy(
                connectionStatus = ConnectionStatus.CONNECTING,
                atzInfo = "Connecting to ${bluetoothDeviceSource.displayName(device) ?: device.address}...",
                lastUpdateMillis = timeProvider.nowMillis()
            )
        }

        val result = connectionMutex.withLock {
            manageConnectionUseCase.connect(device)
        }
        if (attempt != connectionAttempt) return
        if (result.isSuccess) {
            Log.i(TAG, "Connection successful")
            recoveryOverlayRequested = false
            getObdMetricsUseCase.startMonitoring()

            _uiState.update {
                it.copy(
                    connectionStatus = ConnectionStatus.CONNECTED,
                    connectionFailure = null,
                    currentDestination = AppDestinations.DASHBOARD,
                    atzInfo = manageConnectionUseCase.getAtzInfo(),
                    connectedDeviceName = bluetoothDeviceSource.displayName(device) ?: device.address,
                    lastUpdateMillis = timeProvider.nowMillis()
                )
            }
        } else {
            Log.e(TAG, "Connection failed")
            _uiState.update { it.copy(
                connectionStatus = if (recoveryOverlayRequested) {
                    ConnectionStatus.RECONNECT_STOPPED
                } else {
                    ConnectionStatus.DISCONNECTED
                },
                atzInfo = "Not Connected",
                connectionFailure = classifyConnectionFailure(result.exceptionOrNull()),
                connectedDeviceName = if (recoveryOverlayRequested) it.connectedDeviceName else null
            ) }
        }
    }

    fun retryConnection() {
        lastConnectionDevice?.let {
            connectToDevice(it)
            return
        }
        lastConnectionTarget?.let {
            connectToDeviceUi(it)
            return
        }
        _uiState.update {
            it.copy(connectionFailure = ConnectionFailure.UNKNOWN)
        }
    }

    /** User-initiated stop of any connect/reconnect attempt. */
    fun cancelReconnect() {
        recoveryOverlayRequested = false
        connectionAttempt++
        connectionJob?.cancel()
        connectionJob = null
        reconnectJob?.cancel()
        reconnectJob = null
        // Canceling mid-trip finalizes the partial trip so totals are not lost.
        handleLinkLoss(timeProvider.nowMillis(), startReconnect = false)
        viewModelScope.launch {
            manageConnectionUseCase.close()
        }
        _uiState.update { it.copy(connectionStatus = ConnectionStatus.DISCONNECTED, atzInfo = "Not Connected") }
    }

    /**
     * Persistent auto-reconnect loop entered on unexpected mid-trip link loss.
     * Tries the saved device every [RECONNECT_DELAY_MS] until success or cancel.
     */
    private fun startReconnectLoop() {
        if (reconnectJob?.isActive == true) return
        recoveryOverlayRequested = true
        reconnectJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    connectionStatus = ConnectionStatus.OFFLINE,
                    atzInfo = "Reconnecting..."
                )
            }
            while (isActive) {
                val device = runCatching {
                    manageConnectionUseCase.getSavedDevice()
                }.getOrNull() ?: break
                lastConnectionDevice = device
                lastConnectionTarget = DeviceUi(
                    address = device.address,
                    name = bluetoothDeviceSource.displayName(device)
                )
                Log.d(TAG, "Auto-reconnect attempt")
                val result = connectionMutex.withLock {
                    manageConnectionUseCase.connect(device)
                }
                if (result.isSuccess) {
                    getObdMetricsUseCase.startMonitoring()
                    _uiState.update {
                        it.copy(
                            connectionStatus = ConnectionStatus.CONNECTED,
                            currentDestination = AppDestinations.DASHBOARD,
                            atzInfo = manageConnectionUseCase.getAtzInfo(),
                            connectedDeviceName = bluetoothDeviceSource.displayName(device) ?: device.address,
                            lastUpdateMillis = timeProvider.nowMillis()
                        )
                    }
                    recoveryOverlayRequested = false
                    return@launch
                }
                delay(RECONNECT_DELAY_MS)
            }
            _uiState.update {
                it.copy(
                    connectionStatus = ConnectionStatus.RECONNECT_STOPPED,
                    atzInfo = "Reconnect stopped"
                )
            }
        }
    }

    /**
     * Policy for when the physical link is down. An active (unfinalized) trip
     * transitions to OFFLINE with auto-reconnect; otherwise plain DISCONNECTED.
     */
    private fun handleLinkLoss(now: Long, startReconnect: Boolean = true) {
        while (true) {
            val current = _uiState.value
            val tripActive = current.tripData.isInitialized && current.tripData.endTimeMillis == null
            val next = if (tripActive) {
                current.copy(
                    connectionStatus = ConnectionStatus.OFFLINE,
                    isCarOn = false,
                    tripData = current.tripData.copy(endTimeMillis = now)
                )
            } else {
                current.copy(connectionStatus = ConnectionStatus.DISCONNECTED)
            }
            if (_uiState.compareAndSet(current, next)) {
                if (tripActive) {
                    saveTripSummary(next.tripData)
                    if (startReconnect) startReconnectLoop()
                }
                return
            }
        }
    }

    // endregion

    // region Navigation

    fun setDestination(destination: AppDestinations) {
        if (destination == AppDestinations.CONNECT) {
            recoveryOverlayRequested = false
        }
        _uiState.update { it.copy(currentDestination = destination, showNav = true) }
    }

    fun hideNav() {
        _uiState.update { it.copy(showNav = false) }
    }

    fun toggleNav() {
        _uiState.update { it.copy(showNav = !it.showNav) }
    }

    // endregion

    // region Trip persistence

    /**
     * Persists the current trip once. Guarded so that:
     * - never-initialized or zero-distance trips are never written (no garbage rows),
     * - the same trip cannot be saved twice (END transition + disconnect fallback).
     */
    fun saveTripSummary(trip: TripData? = null) {
        viewModelScope.launch {
            tripSaveMutex.withLock {
                val tripToSave = trip ?: _uiState.value.tripData
                if (!tripToSave.isInitialized || tripSaved) return@withLock
                if (tripToSave.distanceKm <= 0.0 && tripToSave.fuelConsumedLiters <= 0.0) return@withLock

                tripRepository.insertTrip(tripToSave)
                tripSaved = true
                Log.i(TAG, "Trip summary saved")
            }
        }
    }

    fun deleteTrip(trip: TripData) {
        viewModelScope.launch {
            tripRepository.deleteTrip(trip)
        }
    }

    // endregion

    /**
     * Finalizes the active trip (sets endTime, marks the engine "off" so the next
     * engine-on event starts a fresh trip) and persists the partial totals.
     */
    private fun calculateState(metrics: ObdMetrics, now: Long) {
        val currentState = _uiState.value
        val result = calculateTripStatsUseCase.calculateNextTripState(
            metrics = metrics,
            currentState = currentState.tripData,
            lastUpdateMillis = currentState.lastUpdateMillis,
            now = now,
            isCarOn = currentState.isCarOn,
            fuelTankCapacityLiters = currentState.fuelTankCapacityLiters
        )

        when (result.transition) {
            TripTransition.STARTED -> {
                tripSaved = false
                Log.i(TAG, "Trip started")
            }
            TripTransition.ENDED -> {
                Log.i(TAG, "Trip ended")
                saveTripSummary(result.tripData)
            }
            null -> Unit
        }

        // Data is arriving this instant: freshness is guaranteed by the fact of
        // the emission, so STALE is only derived from a link up + empty payloads.
        val hasData = metrics.speed != null || metrics.rpm != null
        val physicallyConnected = manageConnectionUseCase.isConnected()
        if (!physicallyConnected) {
            handleLinkLoss(now)
            return
        }
        val status = when {
            hasData -> ConnectionStatus.CONNECTED
            else -> ConnectionStatus.STALE
        }

        _uiState.update {
            it.copy(
                connectionStatus = status,
                isCarOn = (metrics.rpm ?: 0) > CalculateTripStatsUseCase.ENGINE_ON_RPM_THRESHOLD,
                currentSpeed = metrics.speed,
                tripData = result.tripData,
                currentDestination = when (result.transition) {
                    TripTransition.STARTED -> AppDestinations.DASHBOARD
                    TripTransition.ENDED -> AppDestinations.SUMMARY
                    null -> it.currentDestination
                },
                showNav = if (result.transition == TripTransition.ENDED) true else it.showNav,
                lastUpdateMillis = now,
                obdProtocolLatencyMs = metrics.communicationDelayMs
            )
        }
    }
}
