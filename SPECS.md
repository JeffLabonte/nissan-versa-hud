# 📜 Open Car HUD Project Specification

## 📌 Project Overview
Open Car HUD is a production-grade Android application that displays real-time vehicle telemetry via a Bluetooth OBD-II (ELM327) adapter. It is designed for hands-free operation while driving, featuring automatic trip detection and detailed session summaries.

---

## 📈 Core Features

### 1. Dashboard (Real-Time Telemetry)
- **Primary Metrics**:
    - **Speed**: Displayed in KM/H.
    - **Engine Coolant Temperature**: Current reading in °C.
    - **Fuel Consumption Rate**: Real-time rate in L/h.
- **Connection Health Monitoring**:
    - **Status Indicator**: Clearly displays **CONNECTED** (Green), **STALE** (Orange), or **DISCONNECTED** (Red).
    - **Latency Display**: Shows the Round-Trip Time (RTT) of the OBD protocol in milliseconds.
    - **Staleness Logic**: Data is marked as **STALE** if no valid response is received for more than 2 seconds.

### 2. Automatic Trip Lifecycle
- **Trip Start**: Triggered automatically when Engine RPM > 400.
- **Trip Accumulation**: Continuously calculates distance (km) and fuel consumed (L) based on speed and fuel rate.
- **Trip End**: Triggered when the engine stops (RPM falls below 400).
- **Summary Transition**: Upon trip completion, the app automatically transitions to the **Summary** screen.

### 3. Trip Summary & Info
- **Trip Data**:
    - Total Distance Traveled (km).
    - Total Fuel Consumed (L).
    - Duration (HH:MM:SS).
    - Engine Coolant (Start and Current/Final Temperature).
- **Persistence**: Summaries are automatically saved to the local Room database (`versahud_db`) once per trip — uninitialized or zero-distance trips are never written.
- **Persistence Logic**: The last trip summary is preserved on the Info screen until a brand-new trip begins.

### 4. Connectivity & UX
- **Auto-Reconnect**: Remembers and automatically attempts to connect to the last used OBD-II device (startup restore + persistent retry loop after mid-trip link loss).
- **Landscape Optimization**: The dashboard is rotated 90 degrees for landscape mounting.
- **Navigation Suite**: Adaptive navigation (side rail/bottom bar) that automatically hides during active driving to minimize distraction.
- **Always-On Screen**: Prevents device sleep during an active session.

---

## 🏗️ Architecture
- **Pattern**: MVVM (Model-View-ViewModel) with Clean Architecture principles.
- **Reactive State**: `VersahudUiState` as the single source of truth, exposed via `StateFlow`.
- **Concurrency**: Kotlin Coroutines and Flow for non-blocking I/O and telemetry streaming.
- **Data Layer**:
    - `BluetoothObdRepository`: Handles Bluetooth socket lifecycles and ELM327 protocol initialization.
    - `DataStoreSettingsRepository`: Manages device preferences.
    - `RoomTripRepository`: Handles Room-based storage for trip history.

---

## 📋 Quality Standards
- **Unified Logic**: Connectivity status is determined centrally in the ViewModel based on physical link and data freshness. Data is marked STALE when no valid response arrives within 5000ms (must exceed the 2s polling cadence).
- **Robust Persistence**: Trip summaries are protected against accidental resets during navigation or reconnection; unexpected mid-trip disconnects finalize and persist partial totals exactly once.
- **Unit Testing**: 100% logic coverage for state machine transitions and metrics parsing (JUnit 5 + MockK + Turbine).
