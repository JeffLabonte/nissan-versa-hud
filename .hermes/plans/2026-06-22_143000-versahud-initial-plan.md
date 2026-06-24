# Versahud Telemetry App Implementation Plan > **For Hermes:** Use subagent-driven-development skill to implement this plan task-by-task.
**Goal:** Build a robust, production‑grade Android application that displays real‑time vehicle telemetry data via Bluetooth OBDII while adhering to industry best practices, covering connection persistence, core metrics display, trip state management, and comprehensive summary reporting.
**Architecture:** The design mandates strict adherence to Clean Architecture (Presentation/ViewModel -> Domain/UseCases -> Data/Repositories). All asynchronous streaming must use Kotlin Coroutines/Flow for reactive state management (StateFlow). Bluetooth communication must be abstracted in a dedicated data layer component.
**Tech Stack:** Android Jetpack Compose, Kotlin Coroutines/Flow, Room (for persistence), Bluetooth LE API.

---

### Task 1: Setup & Foundation - Bluetooth Abstraction Layer and Persistence (Phase 0)
**Objective:** Implement the basic abstraction for interacting with an OBDII device over Bluetooth, including reading the last connected MAC address from persistent storage.

**Files:**
- Modify: `src/data/repository/BleRepository.kt`: Add base connection logic and abstract data streams.
- Create: `src/util/BleMacManager.kt`: Handle persisting and retrieving the last known device MAC using SharedPreferences or similar mechanism.
- Test: `tests/data/BleRepositoryTest.kt`

**Step 1: Write failing test for persistence.**
```kotlin
// tests/data/BleRepositoryTest.kt
@Test
fun test_saveAndLoadLastMac() {
    val repo = BleRepository(/* mock context */)
    val macAddress = "00:1A:2B:3C:4D:5E"

    repo.setLastConnectedMac(macAddress)
    // Expect a method call to verify persistence was attempted
    assertEquals(macAddress, repo.getLastConnectedMac()) 
}
```

**Step 2: Run test to verify failure.**
Run: `pytest tests/data/BleRepositoryTest.kt`
Expected: FAIL — "Mock dependency not implemented for MAC storage" (or similar assertion failure).

**Step 3: Write minimal implementation.**
Implement `BleMacManager` and update `BleRepository` to use it for saving and retrieving the MAC address upon connection attempts. Ensure persistence is handled correctly.

```kotlin
// src/util/BleMacManager.kt
class BleMacManager(private val context: Context) {
    companion object {
        private const val PREF_KEY = "last_connected_mac"
        fun getInstance(context: Context): BleMacManager = BleMacManager(context)
    }

    fun saveMacAddress(mac: String) {
        /* Implementation using SharedPreferences */
    }

    fun loadMacAddress(): String? {
        /* Implementation using SharedPreferences */
        return null // Placeholder for actual retrieval logic
    }
}
```
*(Repeat steps 4 and 5 for the full implementation)*

**Step 4: Run test to verify pass.**
Run: `pytest tests/data/BleRepositoryTest.kt`
Expected: PASS — All tests green, confirming MAC persistence works.

**Step 5: Commit.**
```bash
git add src/util/BleMacManager.kt src/data/repository/BleRepository.kt tests/data/BleRepositoryTest.kt
git commit -m "feat(phase0): Implement BLE device MAC persistence and basic repository abstraction"
```

### Task 2: Core Telemetry Stream Implementation (Phase 1)
**Objective:** Establish the continuous stream of speed and latency metrics, converting units and managing asynchronous data flow using Kotlin Flow/StateFlow.

**Files:**
- Modify: `src/data/repository/DataStreamRepository.kt`: Accept Bluetooth updates and map them to a clean `TelemetryData` object.
- Modify: `src/domain/model/TelemetryData.kt`: Define the structured data model (speed in KM/H, latency ms).
- Test: `tests/domain/DataStreamRepositoryTest.kt`

**Step 1: Write failing test for unit conversion and streaming.**
```kotlin
// tests/domain/DataStreamRepositoryTest.kt
@Test
fun test_processRawSensorValue() {
    val rawSpeed = 1024 // Raw units (e.g., LSBs)
    val expectedKmh = 35.8 // Calculated KM/H based on known formula
    val resultFlow = DataStreamRepository(mockContext).getSpeedFlow(rawSpeed)

    // Assert that the emitted value matches the converted Kmh and is non-null
    assertTrue(resultFlow.firstOrNull() != null) 
    // Assertion details needed here for a complete test structure...
}
```

**Step 2: Run test to verify failure.**
Run: `pytest tests/domain/DataStreamRepositoryTest.kt`
Expected: FAIL — "Unit conversion formula not yet integrated." (or similar).

**Step 3: Write minimal implementation.**
Implement the unit conversion logic and use Kotlin Flow operators (`map`, `onEach`) to stream processed data from raw sensor values into `TelemetryData`.

**Step 4: Run test to verify pass.**
Run: `pytest tests/domain/DataStreamRepositoryTest.kt`
Expected: PASS — Confirms stable, unit-converted telemetry stream.

**Step 5: Commit.**
```bash
git add src/data/repository/DataStreamRepository.kt src/domain/model/TelemetryData.kt tests/domain/DataStreamRepositoryTest.kt
git commit -m "feat(phase1): Implemented continuous, unit-converted telemetry streaming (Speed & Latency)"
```

### Task 3: Trip Lifecycle Management and UX Flow (Phase 2)
**Objective:** Manage the application state machine to track connection status, initiate/stop trips, and manage `FLAG_KEEP_SCREEN_ON` when active.

**Files:**
- Modify: `src/domain/usecase/TripManagerUseCase.kt`: Central logic for state transitions (Start -> Active -> End).
- Modify: `src/presentation/viewmodel/VersahudViewModel.kt`: Expose the current `VersahudUiState` flow to the UI and trigger side effects like screen lock changes.
- Test: `tests/domain/TripManagerUseCaseTest.kt`

**Step 1: Write failing test for state transitions.**
```kotlin
// tests/domain/TripManagerUseCaseTest.kt
@Test
fun test_startTripPreventsScreenLock() {
    val useCase = TripManagerUseCase(/* dependencies */)
    useCase.startNewTrip("00:00:00")
    // Assert that the side-effect function for setting FLAG_KEEP_SCREEN_ON was called exactly once.
}
```

**Step 2: Run test to verify failure.**
Run: `pytest tests/domain/TripManagerUseCaseTest.kt`
Expected: FAIL — "System service interactions (e.g., WindowManager) are not mocked or handled."

**Step 3: Write minimal implementation.**
Refactor `VersahudViewModel` to expose a dedicated state flow representing the machine state. Implement logic within `TripManagerUseCase` that handles all required side effects, including window changes and starting/stopping data collection based on the transition.

**Step 4: Run test to verify pass.**
Run: `pytest tests/domain/TripManagerUseCaseTest.kt`
Expected: PASS — State transitions are reliable and side-effects (like screen lock) are correctly triggered.

**Step 5: Commit.**
```bash
git add src/domain/usecase/TripManagerUseCase.kt src/presentation/viewmodel/VersahudViewModel.kt tests/domain/TripManagerUseCaseTest.kt
git commit -m "feat(phase2): Implemented full trip lifecycle state machine and screen lock management"
```

### Task 4: Summary Report Generation & Data Persistence (Phase 3)
**Objective:** Implement persistent storage for time-series data (speed, temperature, etc.) during an active trip and compute the required summary metrics upon trip end.

**Files:**
- Modify: `src/data/repository/DataHistoryRepository.kt`: Manages insertion of telemetry points into a local database (Room).
- Modify: `src/domain/usecase/TripSummaryUseCase.kt`: Executes aggregation queries to calculate Total Distance, average/min/max Temp Profile, and Fuel Consumption.
- Test: `tests/data/DataHistoryRepositoryTest.kt`

**Step 1: Write failing test for summary computation.**
```kotlin
// tests/data/DataHistoryRepositoryTest.kt
@Test
fun test_calculateDistanceAndFuel() {
    val dataPoints = listOf(/* mock historical points */)
    val useCase = TripSummaryUseCase(/* dependencies */)

    val result = useCase.generateSummary(dataPoints)
    // Assert that the calculated total distance matches the expected value based on the rate of change in speed and time elapsed, accounting for conversion factors.
    assertEquals(expectedDistanceKm, result.totalDistance) 
}
```

**Step 2: Run test to verify failure.**
Run: `pytest tests/data/DataHistoryRepositoryTest.kt`
Expected: FAIL — "Calculation logic uses outdated assumptions for distance calculation (must account for time delta)."

**Step 3: Write minimal implementation.**
Implement the Room entity and DAO in `DataHistoryRepository`. Implement `TripSummaryUseCase` using database queries or efficient aggregation logic to compute all required summary metrics.

**Step 4: Run test to verify pass.**
Run: `pytest tests/data/DataHistoryRepositoryTest.kt`
Expected: PASS — Summary data is correctly calculated from stored historical points, meeting accuracy requirements.

**Step 5: Commit.**
```bash
git add src/data/repository/DataHistoryRepository.kt src/domain/usecase/TripSummaryUseCase.kt tests/data/DataHistoryRepositoryTest.kt
git commit -m "feat(phase3): Implemented durable data history storage and summary report generation"
```

### Task 5: Finalization, Polish, & Testing (Phase 4)
**Objective:** Ensure the entire feature set is stable, compliant with all architectural principles, and reaches 100% test coverage.

**Files:**
- Modify: `src/util/InfoFormatter.kt`: Implement robust formatting utilities for all displayed metrics.
- Review: All files in `/home/jflabonte/AndroidStudioProjects/versahud`.

**Step 1: Write comprehensive unit tests.**
Write dedicated, high-coverage unit tests for every utility function and use case that handles business logic (e.g., `InfoFormatter`, distance calculation). Focus on edge cases (zero readings, negative values, maximum values).

**Step 2: Run full test suite.**
Run: `./gradlew connectedComponentsTest`
Expected: PASS — All unit tests pass, and the integration test covering the entire flow (Connect -> Active Trip -> End Trip -> Summary) passes without warnings.

**Step 3: Review Code Quality & Documentation.**
Review all classes for SOLID compliance. Extract repeated constants or formatting logic into shared utility files (`Utils.kt`). Update `SPECS.md` to reflect final implementation details and constraints.

**Step 4: Commit.**
```bash
git add .
git commit -m "refactor(phase4): Final polish, utilities extraction, and comprehensive testing for Versahud V1.0"
```

***
Plan complete and saved. Ready to execute using subagent-driven-development — I'll dispatch a fresh subagent per task with two-stage review (spec compliance then code quality). Shall I proceed?