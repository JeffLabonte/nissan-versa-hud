# 📜 Open Car HUD Project Specification

## 📌 Project Overview
Open Car HUD is a production-grade Android application that displays real-time vehicle telemetry via a Bluetooth OBD-II (ELM327) adapter. It is designed for hands-free operation while driving, featuring automatic trip detection and detailed session summaries.

---

## 📈 Core Features

### 1. Dashboard (Real-Time Telemetry)
- **Primary Metrics**:
    - **Speed**: Displayed in KM/H.
    - **Trip metrics**: Fuel level, distance, elapsed time, average speed, and fuel used.
- **Connection Health Monitoring**:
    - **Status Indicator**: Clearly displays the current connection state, including **CONNECTED**, **STALE**, **OFFLINE** (reconnecting), and **DISCONNECTED**.
    - **Latency Display**: Shows the Round-Trip Time (RTT) of the OBD protocol in milliseconds.
    - **Staleness Logic**: Data is marked as **STALE** when fresh speed/RPM data has not arrived for 5000ms while the physical link remains connected.
- Coolant temperature and real-time fuel consumption rate are not dashboard features. Coolant
  temperature is available in trip summary information, while fuel rate is used internally for
  trip fuel accumulation.

### 2. Automatic Trip Lifecycle
- **Trip Start**: Triggered automatically when Engine RPM > 400.
- **Trip Accumulation**: Continuously calculates distance (km) and fuel consumed (L) based on speed and fuel rate.
- **Trip End**: Triggered when the engine stops (RPM is 400 or below).
- **Summary Transition**: Upon trip completion, the app automatically transitions to the **Summary** screen.

### 3. Trip Summary & Info
- **Trip Data**:
    - Total Distance Traveled (km).
    - Average Speed (km/h).
    - Total Fuel Consumed (L).
    - Duration (HH:MM:SS).
    - Fuel Level (current).
    - Engine Coolant (Start and Current/Final Temperature).
- **Persistence**: Summaries are automatically saved to the local Room database (`versahud_db`) once per trip. Uninitialized trips and trips with both zero distance and zero fuel consumed are never written, and duplicate saves are prevented.
- **Persistence Logic**: The current summary remains available until a brand-new trip begins. An unexpected link loss finalizes an active trip with an end time and engine-off state, then persists it once.

### 4. Connectivity & UX
- **Auto-Reconnect**: After permissions are granted, restores the saved OBD-II device at startup. An unexpected mid-trip link loss changes the state to **OFFLINE**, saves the partial trip, and retries the saved device every three seconds until reconnection or cancellation.
- **Landscape Optimization**: The dashboard adapts its layout and typography to compact
  landscape and portrait bounds; it is not forcibly rotated by the app.
- **Navigation Suite**: Adaptive navigation (side rail/bottom bar) automatically hides three seconds after appearing on the dashboard. A persistent labelled menu button can restore it.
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
- **Unified Logic**: Connectivity status is determined centrally in the ViewModel based on the physical link and data freshness. Data is marked STALE after 5000ms without fresh speed/RPM data while the link remains up.
- **Robust Persistence**: Trip summaries are protected against accidental resets during navigation or reconnection; normal trip completion and unexpected mid-trip disconnects finalize and persist partial totals exactly once.
- **Unit Testing**: 100% logic coverage for state machine transitions and metrics parsing (JUnit 5 + MockK + Turbine).
