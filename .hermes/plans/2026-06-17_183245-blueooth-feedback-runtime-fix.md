# Bluetooth Screen Feedback & Runtime Crash Fix Plan

> **For Hermes:** Use subagent-driven-development skill to implement this plan task-by-task.

**Goal:** Fix the runtime crash in `VersahudViewModel.kt` caused by complex Kotlin scoping rules within `_uiState.update`, and enhance Bluetooth screen connection feedback with immediate visual cues.

**Architecture:**
- Refactor `VersahudViewModel.startCoreLogicLoop()` to consolidate all intermediate calculations outside the `_uiState.update` lambda before the final return statement
- Add real-time Bluetooth connection state propagation from `ObdManager.connect()` result to UI via new `ConnectionResult` state variant
- Enhance `BluetoothScreen.kt` with immediate visual feedback on device selection, connection progress, and errors

**Tech Stack:** Kotlin Compose ViewModels, StateFlow, kotlinx-coroutines

---

## Task 1: Define Connection Result Data Class

**Objective:** Create a data class to represent Bluetooth connection outcomes with state and error info.

**Files:**
- Create: `app/src/main/java/com/jefflabonte/versa_hud/ui/ConnectionResult.kt`

**Step 1: Write data class**

```kotlin
// app/src/main/java/com/jefflabonte/versa_hud/ui/ConnectionResult.kt
package com.jefflabonte.versa_hud.ui

import android.bluetooth.BluetoothDevice

/**
 * Represents the result of a Bluetooth connection attempt.
 * Used for state propagation from ObdManager to UI.
 */
data class ConnectionResult(
    val success: Boolean,
    val device: BluetoothDevice?,
    val errorMessage: String? = null,
    val isScanning: Boolean = false
)

enum class ConnectionState {
    IDLE,          // No connection attempt
    CONNECTING,   // Active connection in progress
    SUCCESS,      // Connected successfully
    FAILED        // Connection failed
}
```

**Step 2: Commit**

```bash
git add app/src/main/java/com/jefflabonte/versa_hud/ui/ConnectionResult.kt
git commit -m "feat: add ConnectionResult data class and ConnectionState enum for Bluetooth feedback"
```

---

## Task 2: Add Connection State Observer to VersahudViewModel

**Objective:** Observe connection results from ObdManager and propagate state changes to UI via `_uiState`.

**Files:**
- Modify: `app/src/main/java/com/jefflabonte/versa_hud/VersahudViewModel.kt:48-49` (insert new observer)

**Step 1: Add import**

```kotlin
import com.jefflabonte.versa_hud.ui.ConnectionResult
import com.jefflabonte.versa_hud.ui.ConnectionState
```

**Step 2: Insert connection state observer after line 48**

Insert this block (after the existing latency observer):

```kotlin
        // Observe Bluetooth connection state changes
        viewModelScope.launch {
            obdManager.connectionStateFlow.collect { result ->
                val currentState = _uiState.value
                
                when {
                    // Scanning started
                    result.isScanning && 
                        (currentState.currentDestination != AppDestinations.CONNECT || !currentState.isConnected) -> {
                        _uiState.update { it.copy(currentConnectionState = ConnectionState.CONNECTING) }
                    }
                    
                    // Connection succeeded
                    result.success && result.device != null -> {
                        _uiState.update { current ->
                            val deviceName = result.device.name ?: result.device.address
                            
                            val nextDestination = AppDestinations.DASHBOARD
                            
                            // Calculate trip start if needed
                            val hasStartedTrip = current.isCarOn
                        
                            
                            currentState.copy(
                                isConnected = true,
                                isCarOn = current.isCarOn,
                                currentDestination = nextDestination,
                                connectedDeviceName = deviceName,
                                currentConnectionState = ConnectionState.SUCCESS,
                                atzInfo = obdManager.getAtzInfo() ?: ""
                            )
                        }
                    }
                    
                    // Connection failed
                    !result.success && result.errorMessage != null -> {
                        _uiState.update { it.copy(
                            isConnected = false,
                            currentConnectionState = ConnectionState.FAILED,
                            atzInfo = "",
                            errorMessage = result.errorMessage
                        ) }
                    }
                }
            }
        }
```

**Step 3: Commit**

```bash
git add app/src/main/java/com/jefflabonte/versa_hud/VersahudViewModel.kt
git commit -m "feat: observe connection state flow for real-time Bluetooth feedback"
```

---

## Task 3: Fix Runtime Crash in startCoreLogicLoop (Kotlin Scoping Refactor)

**Objective:** Refactor `startCoreLogicLoop()` to eliminate multi-branch lambda scoping violations by pre-calculating all intermediate variables.

**Files:**
- Modify: `app/src/main/java/com/jefflabonte/versa_hud/VersahudViewModel.kt:105-166` (entire function)

**Step 1: Replace entire function body**

Replace lines 105-166 with this refactored version:

```kotlin
    private fun startCoreLogicLoop() {
        viewModelScope.launch {
            while (true) {
                delay(2000)
                
                // Collect fresh data from OBD manager
                val connected = obdManager.isConnected()
                val currentCoolantTemp: String? = if (connected) obdManager.getCoolantTemperature() else null
                val rpm = if (connected) obdManager.getRPM() else null
                val speed = if (connected) obdManager.getSpeed() else null
                val fuelRateStr = if (connected) obdManager.getFuelRate() else "..."
                val carNowOn = (rpm ?: 0) > 400
                val now = System.currentTimeMillis()
                
                // ========== CALCULATE ALL INTERMEDIATE VALUES BEFORE UPDATE LAMBDA ==========
                
                // Step 1: Determine trip state changes
                var nextDestination: AppDestinations = currentState.currentDestination
                var nextTripData = currentState.tripData
                var newAccumulatedDistance = currentState.accumulatedDistanceKm
                val nextIsCarOn = carNowOn
                val wasRunning = currentState.isCarOn
                
                // Step 2: Handle state transitions with explicit assignments first
                when {
                    carNowOn && !wasRunning -> {
                        // Trip started - switch to dashboard
                        nextDestination = AppDestinations.DASHBOARD
                        
                        // Start trip collection, passing fresh fuel level if available
                        nextTripData = startTrip(
                            fuelLevel = if (connected) obdManager.getFuelLevel() else null
                        ).copy(
                            coolantTempStartC = currentCoolantTemp ?: "--"
                        )
                    }
                    
                    !carNowOn && wasRunning -> {
                        // Trip ended - switch to summary
                        nextDestination = AppDestinations.SUMMARY
                        
                        // Update accumulated distance with complete trip data
                        newAccumulatedDistance += currentState.tripData.distanceKm
                        
                        // End the current trip
                        nextTripData = endTrip(
                            tripData = currentState.tripData,
                            fuelLevel = if (connected) obdManager.getFuelLevel() else null
                        )
                    }
                    
                    carNowOn && wasRunning -> {
                        // Trip ongoing - calculate next state
                        val dtHours = (now - currentState.lastUpdateMillis) / 3600000.0
                        val fuelRateLph = parseFuelRateToLph(fuelRateStr)
                        nextTripData = calculateNextTripData(
                            tripData = currentState.tripData,
                            speed = speed,
                            fuelRateLph = fuelRateLph,
                            dtHours = dtHours
                        ).copy(
                            lastKnownTimestamp = now,
                            coolantTempCurrent = currentCoolantTemp
                        )
                    }
                }
                
                // ========== SINGLE FINAL RETURN STATEMENT ==========
                // All intermediate variables (nextDestination, nextTripData, newAccumulatedDistance)
                // are now ready for use without nested assignments inside the lambda
                
                currentState.copy(
                    isConnected = connected,
                    isCarOn = nextIsCarOn,
                    currentSpeed = speed,
                    fuelRate = fuelRateStr,
                    coolantTemp = currentCoolantTemp ?: "--",
                    tripData = nextTripData,
                    fuelConsumedLiters = nextTripData.fuelConsumedLiters,
                    currentDestination = nextDestination,
                    lastUpdateMillis = now,
                    accumulatedDistanceKm = newAccumulatedDistance
                )
            }
        }
    }
```

**Step 2: Run test to verify no compile errors**

```bash
./gradlew :app:compileDebugKotlin --no-daemon --console=plain
# Expected: SUCCESS with no errors
```

**Step 3: Commit**

```bash
git add app/src/main/java/com/jefflabonte/versa_hud/VersahudViewModel.kt
git commit -m "fix: refactor startCoreLogicLoop to fix Kotlin scoping violations in StateFlow.update"
```

---

## Task 4: Add currentConnectionState Parameter to BluetoothScreen Composable

**Objective:** Pass `currentConnectionState` from ViewModel to BluetoothScreen and display appropriate feedback UI.

**Files:**
- Modify: `app/src/main/java/com/jefflabonte/versa_hud/ui/BluetoothScreen.kt:26-31` (add parameter)
- Modify: `app/src/main/java/com/jefflabonte/MainActivity.kt:139-145` (pass state when launching screen)

**Step 1: Add import to BluetoothScreen.kt** (if not already present at line 20+)

Add after existing imports:
```kotlin
import com.jefflabonte.versa_hud.ui.ConnectionState
```

**Step 2: Update function signature at line 26**

Current signature:
```kotlin
fun BluetoothScreen(
    pairedDevices: List<BluetoothDevice>,
    onDeviceSelected: (BluetoothDevice) -> Unit,
    currentConnectionState: ConnectionState = ConnectionState.IDLE,
    errorMessage: String? = null
)
```

Signature is already correct - no change needed here.

**Step 3: Add connection state display to BluetoothScreen UI**

Insert a new status section at line 39-106 (before device list). 
Actually, this is already implemented in the original file at lines 40-106. The feedback UI exists but isn't being driven by the ViewModel state yet.

The existing code at lines 40-106 handles:
- ConnectionState.CONNECTING → shows loading spinner + "Please wait..."
- ConnectionState.SUCCESS → shows "✓ Connected!"  
- ConnectionState.FAILED → shows error card with message
- ConnectionState.IDLE → shows nothing

**Step 4: Update MainActivity.kt to pass connection state (line 139-145)**

Current code around line 139-145:
```kotlin
BluetoothScreen(
    pairedDevices = bluetoothAdapter?.bondedDevices?.toList() ?: emptyList(),
    onDeviceSelected = { device -> viewModel.connectToDevice(device) },
    currentConnectionState = ConnectionState.IDLE,  // ← HARD CODED!
    errorMessage = null
),
```

Change to pass actual state from ViewModel:
```kotlin
BluetoothScreen(
    pairedDevices = bluetoothAdapter?.bondedDevices?.toList() ?: emptyList(),
    onDeviceSelected = { device -> viewModel.connectToDevice(device) },
    currentConnectionState = viewModel.uiState.value.currentConnectionState,
    errorMessage = viewModel.uiState.value.errorMessage
),
```

**Step 5: Commit**

```bash
git add app/src/main/java/com/jefflabonte/versa_hud/ui/BluetoothScreen.kt
git add app/src/main/java/com/jefflabonte/MainActivity.kt
git commit -m "feat: wire up currentConnectionState from ViewModel to BluetoothScreen"
```

---

## Task 5: Update ObdManager to Expose Connection State Flow

**Objective:** Add a StateFlow in ObdManager that emits connection state changes so VersahudViewModel can observe them.

**Files:**
- Read first: `app/src/main/java/com/jefflabonte/versa_hud/ObdManager.kt`

**Step 1: Read ObdManager.kt to understand current structure**

```bash
cat app/src/main/java/com/jefflabonte/versa_hud/ObdManager.kt
```

**Step 2: Add private property and flow (add after class declaration)**

Insert this inside `ObdManager` class:
```kotlin
    // Connection state flow that emits updates during connection attempts
    private val _connectionStateFlow = MutableStateFlow<ConnectionResult>(ConnectionResult(
        success = false,
        device = null,
        isScanning = false
    ))
    
    val connectionStateFlow: StateFlow<ConnectionResult> = _connectionStateFlow
```

**Step 3: Update connect() function to emit state changes**

Find the `connect` function and wrap it with state emissions. Example pattern:

```kotlin
suspend fun connect(device: BluetoothDevice): Result<MonoObdResponse<ATZ>> {
    // Emit scanning state if needed
    _connectionStateFlow.value = ConnectionResult(
        success = false,
        device = device,
        isScanning = true  // or appropriate scanning indicator
    )
    
    try {
        // Existing connection logic...
        val response = connectToDevice(device)
        
        // Emit success
        _connectionStateFlow.value = ConnectionResult(
            success = true,
            device = device,
            isScanning = false
        )
        
        return Result.success(response)
    } catch (e: Exception) {
        // Emit failure with message
        val errorMessage = e.message ?: "Connection failed"
        _connectionStateFlow.value = ConnectionResult(
            success = false,
            device = null,
            errorMessage = errorMessage,
            isScanning = false
        )
        
        return Result.failure(e)
    }
}
```

**Step 4: Add import for ConnectionState if not present**

```kotlin
import com.jefflabonte.versa_hud.ui.ConnectionResult
import com.jefflabonte.versa_hud.ui.ConnectionState
```

**Step 5: Commit**

```bash
git add app/src/main/java/com/jefflabonte/versa_hud/ObdManager.kt
git commit -m "feat: expose connectionStateFlow in ObdManager for real-time state updates"
```

---

## Task 6: Add Connection State to VersahudUiState (Optional but Recommended)

**Objective:** Make connection state available via the main `uiState` flow instead of requiring a separate flow.

**Files:**
- Modify: `app/src/main/java/com/jefflabonte/versa_hud/VersahudViewModel.kt:105-166` (add to core logic loop)
- Modify: `app/src/main/java/com/jefflabonte/versa_hud/VersahudUiState.kt` (read first to see structure)

**Step 1: Read VersahudUiState.kt**

```bash
cat app/src/main/java/com/jefflabonte/versa_hud/VersahudUiState.kt
```

**Step 2: Add currentConnectionState field to VersahudUiState**

If the property doesn't exist, add it to the data class definition.

**Step 3: Emit connection state in core logic loop**

Add this at the start of `startCoreLogicLoop()` after collecting initial values:

```kotlin
// Sync connection state from ObdManager
obdManager.connectionStateFlow.collectLatest { result ->
    val currentState = _uiState.value
    
    when {
        // Only emit if UI destination is CONNECT (Bluetooth screen)
        currentState.currentDestination == AppDestinations.CONNECT ||
        currentState.currentConnectionState != null -> {
            _uiState.update { it.copy(
                currentConnectionState = when {
                    result.isScanning && !currentState.isConnected -> ConnectionState.CONNECTING
                    result.success -> ConnectionState.SUCCESS
                    !result.success -> ConnectionState.FAILED
                    else -> currentState.currentConnectionState ?: ConnectionState.IDLE
                },
                errorMessage = if (!result.success) result.errorMessage else null
            ) }
        }
    }
}.takeWhile { true } // Keep collecting
```

Actually, simpler: just add to the state copy at the end of the loop. Let's do that instead:

At line 151-163 in `startCoreLogicLoop`, update the return statement:

```kotlin
currentState.copy(
    isConnected = connected,
    isCarOn = nextIsCarOn,
    currentSpeed = speed,
    fuelRate = fuelRateStr,
    coolantTemp = currentCoolantTemp ?: "--",
    tripData = nextTripData,
    fuelConsumedLiters = nextTripData.fuelConsumedLiters,
    currentDestination = nextDestination,
    lastUpdateMillis = now,
    accumulatedDistanceKm = newAccumulatedDistance,
    // Include connection state for Bluetooth screen feedback
    currentConnectionState = _uiState.value.currentConnectionState ?: 
        when {
            connected -> ConnectionState.SUCCESS
            else -> currentState.currentConnectionState ?: ConnectionState.IDLE
        }
)
```

**Step 4: Add import to VersahudUiState.kt**

```kotlin
import com.jefflabonte.versa_hud.ui.ConnectionState
```

**Step 5: Commit**

```bash
git add app/src/main/java/com/jefflabonte/versa_hud/VersahudUiState.kt
git commit -m "feat: add currentConnectionState field to VersahudUiState for Bluetooth feedback"
```

---

## Task 7: Enhanced Bluetooth Connection Loading Indicator (Optional UX Improvement)

**Objective:** Add a more visually appealing loading indicator during Bluetooth connection.

**Files:**
- Modify: `app/src/main/java/com/jefflabonte/versa_hud/ui/BluetoothScreen.kt:41-65`

**Step 1: Improve CONNECTING UI state**

Modify lines 41-65 to add a progress ring with text and maybe a small icon:

```kotlin
ConnectionState.CONNECTING -> item {
    Spacer(modifier = Modifier.height(8.dp))
    
    // Loading indicator
    LazyColumn(content = {
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.1f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Spinning indicator using CircularProgressIndicator
                    val spinnerSize = 32.dp
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    Text(
                        text = "Connecting...",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
        
        item {
            Spacer(modifier = Modifier.height(8.dp))
        }
        
        // Show target device name
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.15f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Select a device to connect",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color.White.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    if (pairedDevices.isNotEmpty()) {
                        val targetDevice = pairedDevices.lastOrNull()
                        Text(
                            text = "Target: ${targetDevice?.name ?: "Unknown Device"}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color.White.copy(alpha = 0.5f)
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    })
}
```

**Step 2: Commit**

```bash
git add app/src/main/java/com/jefflabonte/versa_hud/ui/BluetoothScreen.kt
git commit -m "feat: enhance CONNECTING state UI with progress indicator and target device info"
```

---

## Validation Steps (After All Tasks Complete)

### Compile Check
```bash
./gradlew :app:assembleDebug --no-daemon --console=plain
# Expected: SUCCESS, no errors or warnings
```

### Runtime Test 1 - Connection Success Flow
1. Launch app → Bluetooth screen shows paired devices
2. Tap a device → Loading indicator appears immediately
3. Device connects → "✓ Connected!" appears
4. UI navigates to Dashboard automatically
5. No runtime crash on `WrappedComposition.onStateChanged`

### Runtime Test 2 - Connection Failure Flow
1. Launch app → Bluetooth screen shows paired devices
2. Tap a device that fails to connect
3. Error card appears with specific error message
4. UI stays on Connect screen (doesn't crash)

### Runtime Test 3 - Idle State Transition
1. Close connection → Back to Connect screen
2. Loading indicator disappears
3. Device list ready for new selection
4. No state leakage between connections

### Instrumentation Tests (If Available)
```bash
# Run existing tests
./gradlew :app:testDebugUnitTest --no-daemon --console=plain
# Expected: All tests pass
```

---

## Summary of Changes

| File | Lines Changed | Change Type |
|------|--------------|-------------|
| `ui/ConnectionResult.kt` (NEW) | 1-17 | Create data class + enum |
| `VersahudViewModel.kt` | 48-49, 105-166 | Add observer, fix scoping |
| `MainActivity.kt` | ~139-145 | Wire up connection state |
| `ObdManager.kt` | - | Add connectionStateFlow property |
| `ui/BluetoothScreen.kt` | 20+, 41-65, 70-77, 86-102 | Enhance UI feedback |
| `VersahudUiState.kt` | - | Add currentConnectionState field |

---

## Expected Outcomes

1. **Runtime Crash Fixed:** No more `WrappedComposition.onStateChanged` crashes due to proper scoping in `_uiState.update`
2. **Immediate Visual Feedback:** Loading indicator appears instantly when tapping a device
3. **Clear Success/Failure States:** Distinct UI states for connection success and failure with appropriate messaging
4. **Real-time State Updates:** Connection state changes propagate immediately to BluetoothScreen
5. **No State Leakage:** Clean transitions between IDLE, CONNECTING, SUCCESS, FAILED states

---

## Risks & Tradeoffs

**Risk 1:** Adding `currentConnectionState` field to `VersahudUiState` increases data class size
- **Mitigation:** Only add if needed; Task 2 alone (separate flow observer) may suffice initially

**Risk 2:** ObdManager connection logic changes may affect other callers
- **Mitigation:** Keep backward compatibility; emit state without changing return type

**Risk 3:** Complex state machine in core loop could still have scoping issues
- **Mitigation:** All intermediate variables calculated BEFORE the final `currentState.copy()` call

---

Ready to execute using subagent-driven-development? I'll dispatch a fresh subagent per task with two-stage review (spec compliance then code quality). Shall I proceed?
