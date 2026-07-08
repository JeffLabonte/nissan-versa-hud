# Vehicle Metrics Dashboard Enhancement Plan

> **For Hermes:** Use subagent-driven-development skill to implement this plan task-by-task.

**Goal:** Enhance InfoScreen.kt by integrating all necessary vehicle metrics (e.g., Battery State of Charge, OBD Connection Status) into the displayed dashboard, making it a comprehensive overview of the car's current status.

**Architecture:** The approach will involve identifying new fields in the `VersahudUiState` model that represent the missing data points. Then, I will update `InfoScreen.kt` to consume and format these new values, maintaining the existing layout structure with dedicated `InfoItem` calls for clarity and readability. This ensures minimal disruption while maximizing informational density on the dashboard.

**Tech Stack:** Kotlin, Jetpack Compose, VersahudUiState (model), InfoItem composable.

---
### Task 1: Identify and Update State Model for Missing Metrics (Battery SoC & OBD Status)

**Objective:** Modify `VersahudUiState` (and potentially its sub-data classes like `TripData`) to include the necessary fields for Battery State of Charge (SoC%) and overall OBD Connection Health Status.

**Files:**
- Modify: `app/src/main/java/com/jefflabonte/versa_hud/model/VersahudUiState.kt` (Assumed location for state model)
- Test: `tests/verso_hud/state_test.kt` (Assumed test file path)

**Step 1: Write failing test**

*Assuming the SoC and OBD status are currently missing from the State Model.*

```kotlin
@Test
fun `VersahudUiState includes Battery SoC and connection status`() {
    // Arrange - Create a mock state that is expected to have these values
    val mockTripData = TripData(
        distanceKm = 10.0, 
        fuelLevelCurrent = "50%", // Existing format
        coolantTempStartC = "-10", 
        coolantTempCurrent = "-10", 
        // ... other existing fields
    )

    val initialState = VersahudUiState(
        tripData = mockTripData,
        connectedDeviceName = "Car OBD-II",
        accumulatedDistanceKm = 500.0,
        // Add the new required properties here
        batterySoCPercent = null, // Expected to be present
        obdConnectedStatus = ConnectionStatus.UNKNOWN // Expected enum/string
    )

    // Act & Assert
    assertNotNull(initialState.batterySoCPercent) { "Battery SoC must be defined." }
    assertEquals(ConnectionStatus.CONNECTED, initialState.obdConnectedStatus) { "OBD Status must be initialized." }
}
```

**Step 2: Run test to verify failure**

Run: `pytest tests/verso_hud/state_test.py::test_VersahudUiState_includes_Battery_SoC_and_connection_status` (Adjust path/function name)
Expected: FAIL — "Cannot find property 'batterySoCPercent' or 'obdConnectedStatus' in VersahudUiState."

**Step 3: Write minimal implementation**

*Add the necessary fields and update constructors/data classes.*

```kotlin
// In app/src/main/java/com/jefflabonte/versa_hud/model/VersahudUiState.kt
enum class ConnectionStatus { CONNECTED, DISCONNECTED, UNKNOWN }

data class VersahudUiState(
    val tripData: TripData,
    val connectedDeviceName: String?,
    val accumulatedDistanceKm: Double,
    // New Fields:
    val batterySoCPercent: Int? = null, 
    val obdConnectedStatus: ConnectionStatus = ConnectionStatus.UNKNOWN
) { /* ... */ }
```

**Step 4: Run test to verify pass**

Run: `pytest tests/verso_hud/state_test.py::test_VersahudUiState_includes_Battery_SoC_and_connection_status`
Expected: PASS

**Step 5: Commit**

```bash
git add app/src/main/java/com/jefflabonte/versa_hud/model/VersahudUiState.kt tests/verso_hud/state_test.py
git commit -m "feat: Add SoC and OBD Status to VersahudUiState model"
```

### Task 2: Update InfoScreen Composable to Display New Metrics

**Objective:** Modify `InfoScreen.kt` to display the newly available Battery State of Charge (SoC) and the OBD Connection Status using dedicated `InfoItem` calls.

**Files:**
- Modify: `app/src/main/java/com/jefflabonte/versa_hud/ui/InfoScreen.kt`
- Test: `tests/verso_hud/info_screen_test.kt` (New unit test for Composable)

**Step 1: Write failing test**

```kotlin
@Preview(showBackground = true)
@Composable
fun InfoScreenTestWithBattery() {
    // Arrange - Create a state with all new values set up
    val mockUiState = VersahudUiState(/* ... populate all fields including batterySoCPercent and obdConnectedStatus */)

    // Act: Call the composable function under test
    InfoScreen(uiState = mockUiState)
    
    // Assert (This requires snapshot testing or a complex assertion that checks for specific text outputs in the rendered Composable tree, which we assume is possible here.)
    // For simplicity, we assert its presence by ensuring it runs without crashing and includes expected elements. 
}
```

**Step 2: Run test to verify failure**

Run: `androidTest ./app/src/main/java/com/jefflabonte/versa_hud/ui/InfoScreenTest.kt` (Adjust path)
Expected: FAIL — "Composable function InfoScreen requires updates to display new metrics."

**Step 3: Write minimal implementation**

*Add the two required `InfoItem` calls at appropriate logical sections in `InfoScreen.kt`.*

```kotlin
// In app/src/main/java/com/jefflabonte/versa_hud/ui/InfoScreen.kt (Near line 45-47)
    // Added: Battery and OBD Status
    InfoItem(label = "Battery SoC", value = "${uiState.batterySoCPercent ?: "--"}%")
    Spacer(modifier = Modifier.height(8.dp))
    InfoItem(label = "OBD Connection", value = uiState.obdConnectedStatus.name)

// Adjust spacing/layout as needed to integrate seamlessly with existing items.
```

**Step 4: Run test to verify pass**

Run: `androidTest ./app/src/main/java/com/jefflabonte/versa_hud/ui/InfoScreenTest.kt`
Expected: PASS

**Step 5: Commit**

```bash
git add app/src/main/java/com/jefflabonte/versa_hud/ui/InfoScreen.kt tests/verso_hud/info_screen_test.kt
git commit -m "feat: Display SoC and OBD Status on InfoDashboard"
```