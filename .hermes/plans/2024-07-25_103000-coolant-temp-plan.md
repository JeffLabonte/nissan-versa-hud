# Coolant Temperature Monitoring Implementation Plan

> **For Hermes:** Use subagent-driven-development skill to implement this plan task-by-task.

**Goal:** Implement robust, reliable data acquisition and state management for the vehicle's current coolant temperature from the OBD-II adapter, making it fully usable in the dashboard UI.

**Architecture:** The enhancement focuses entirely on strengthening the data pipeline between the raw physical data source (OBD-II) and the application state.
1.  The specific Coolant Temperature Parameter ID (PID) must be determined or confirmed.
2.  `ObdManager.kt` must execute a dedicated, reliable command to poll this PID at the required interval.
3.  `VersahudViewModel.kt` must consume this new flow, manage the initial "Start" temperature capture upon connection/startup, and update the `VersahudUiState` accordingly.
4.  The UI display (`InfoScreen.kt`) only needs verification that it consumes the state correctly (which was already confirmed).

**Tech Stack:** Kotlin, Coroutines/Flows, OBD-II protocol knowledge, State Machine logic within ViewModels.

---

### Task 1: Update Data Models and State Definition (Initial Setup)

**Objective:** Add necessary fields to hold coolant temperature data into the state model, ensuring clear separation between start and current values.

**Files:**
- Modify: `app/src/main/java/com/jefflabonte/versa_hud/model/TelemetryData.kt`
- Modify: `app/src/main/java/com/jefflabonte/vice\_hud/ui/InfoScreen.kt` (Minor update for usage)

**Step 1a: Update TelemetryData.kt**
*   We need to ensure the state object has placeholders for temperature data. While this might be handled by the ViewState, defining it in a core model is safer. We'll assume we can add `coolantTempC` and `coolantTempStartC` fields to `VersahudUiState`.
*   (Action: Use `patch` on `app/src/main/java/com/jefflabonte/versa_hud/model/TelemetryData.kt` to update the data class structure.)

**Step 2: Update InfoScreen.kt Consumption**
*   Modify `InfoScreen.kt` to correctly consume and display both current and start temperatures, which is required for a complete picture (e.g., showing temperature change or rate of change).
*   (Action: Use `patch` on `app/src/main/java/com/jefflabonte/versa_hud/ui/InfoScreen.kt`.)

### Task 2: Implement Coolant Temperature Polling in ObdManager (Data Acquisition)

**Objective:** Modify the low-level communication layer to reliably poll and expose the coolant temperature reading as a Flow of data.

**Files:**
- Modify: `app/src/main/java/com/jefflabonte/versa_hud/ObdManager.kt`
- Test: (Mock test targeting PID fetching logic)

**Step 1: Define Coolant Temp PID**
*   Identify the specific OBD-II PID for coolant temperature (e.g., `PID 05`). This must be treated as a constant or configurable value.
*   (Action: Add a constant for this PID in `ObdManager.kt`.)

**Step 2: Implement Polling Logic**
*   Modify the main polling loop/Coroutine scope within `ObdManager.kt`. Instead of general data retrieval, add specific logic to:
    1.  Execute the command for the Coolant Temp PID.
    2.  Parse the raw response bytes specifically for temperature (which often requires conversion from a hex format).
    3.  Emit the successfully converted temperature value into the internal `StateFlow` used by the ViewModel.

**Step 3: Test Polling Logic**
*   (Action: Write a unit test for `ObdManager.kt` that mocks the underlying Bluetooth/socket connection and verifies that calling `pollCoolantTemp()` correctly parses a known raw data packet into the expected Kotlin `Double` value.)

### Task 3: Integrate State Management in ViewModel (Business Logic)

**Objective:** Update the view model to initialize, consume, and calculate with the coolant temperature data flow.

**Files:**
- Modify: `app/src/main/java/com/jefflabonte/versa_hud/VersahudViewModel.kt`
- Test: `app/src/test/java/.../VersahudViewModelTest.kt` (New or existing test)

**Step 1: Initialize Start Temperature**
*   In the ViewModel's initialization block, when a connection is established, call a function that triggers an initial read of the Coolant Temp PID to capture the `coolantTempStartC`. This value must populate the initial `VersahudUiState`.

**Step 2: Consume and Update State**
*   Subscribe to the new Coolant Temperature Flow exposed by `ObdManager`.
*   In the state update logic (`updateUiState` function), ensure that when a new temperature reading arrives, it updates both:
    1.  The *current* coolant temp in the state object.
    2.  If this is the first successful reading after initialization, capture/verify `coolantTempStartC`. (Or implement logic to reset start temp based on defined vehicle use policy).

**Step 3: Verify State Flow**
*   Write a unit test for `VersahudViewModel.kt` that simulates receiving an initial connection state and then simulating a sequence of OBD readings (low, high, stable) and asserts that the `VersahudUiState` correctly transitions through these values in the desired order, especially capturing the start temperature once and updating only the current temperature thereafter.

---
**Risks & Tradeoffs:**
*   **Risk:** The specific PID for coolant temp varies by vehicle manufacturer/OBD standard. If the assumed PID is wrong, all work fails until it's corrected.
*   **Tradeoff:** Testing the low-level `ObdManager` requires mocking hardware interaction (Bluetooth/sockets), which makes unit tests complex but necessary for reliability.

Plan complete and saved. Ready to execute using subagent-driven-development — I'll dispatch a fresh subagent per task with two-stage review (spec compliance then code quality). Shall I proceed?