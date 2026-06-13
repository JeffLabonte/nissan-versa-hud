# Versahud Trip State Management Implementation Plan

> **For Hermes:** Use subagent-driven-development skill to implement this plan task‑by‑task.
>
**Goal:** Add a fully‑tested, clean‑architecture compliant trip lifecycle that locks the screen during active tracking, persists the last connected OBD device, calculates latency, and produces a post‑trip summary.

**Architecture:** Separate concerns into Presentation (ViewModel), Domain (UseCases & Entities), Data (Repository & DAO). All new logic lives in Domain; UI only consumes state.

**Tech Stack:** Kotlin, Coroutines/Flow, StateFlow, SharedPreferences, Room (for time‑series data).
---

## Tasks Overview
1. Persist last known Bluetooth MAC address.
2. Extend `ObdRepositoryImpl` to expose a Flow of telemetry and persist device ID.
3. Implement `TripManagerUseCase` with start/stop, screen‑lock handling, latency calculation.
4. Add UI flags for `FLAG_KEEP_SCREEN_ON` during active trip.
5. Calculate post‑trip summary metrics in Domain.
6. Write unit tests for use cases and repository.
7. Write integration test simulating a full trip flow.
8. Update documentation & run full CI.
---

### Task 1: Persist Last Known Bluetooth MAC
**Objective:** Store the MAC address of the last successfully connected OBD device in `SharedPreferences`.

**Files Modified:**
- `app/src/main/java/com/versahud/data/ObdRepositoryImpl.kt`
- `app/src/main/java/com/versahud/data/PrefsHelper.kt` (new)

**Steps:**
1. Create `PrefsHelper` with methods `saveLastMac(mac: String)` and `loadLastMac(): String?`.
2. In `ObdRepositoryImpl.connectToDevice(mac)`, after successful connection, call `prefsHelper.saveLastMac(mac)`.
3. On repository init, expose a Flow of the saved MAC via `lastKnownMacFlow`.
4. Add unit test verifying persistence.

**Verification:**
- Unit test: mock SharedPreferences; connect to device; assert value stored.
---

### Task 2: Telemetry Flow & Data Model Update
**Objective:** Emit timestamped telemetry (`VehicleData`) and store raw data for summary.

**Files Modified:**
- `app/src/main/java/com/versahud/domain/entities/VehicleData.kt`
- `app/src/main/java/com/versahud/data/ObdRepositoryImpl.kt`
- `app/src/main/java/com/versahud/data/dao/TelemetryDao.kt` (new)

**Steps:**
1. Extend `VehicleData` to include `timestamp: Long`, `coolantTemp: Float`, `fuelLevel: Float`.
2. Add Room entity `TelemetryRecord` mapping raw data.
3. In repository, on each OBD packet received, insert into DAO and emit via Flow.
4. Create unit test for mapping logic.

**Verification:**
- Unit test asserts emitted `VehicleData` contains correct timestamp.
---

### Task 3: TripManagerUseCase Implementation
**Objective:** Manage trip start/stop, screen lock state, latency, and summary calculation.

**Files Modified:**
- `app/src/main/java/com/versahud/domain/usecases/TripManagerUseCase.kt` (new)
- `app/src/main/java/com/versahud/ui/VersahudViewModel.kt`

**Steps:**
1. In `TripManagerUseCase`, expose a StateFlow<TripState> with states: Idle, Active(startTime), Summary(data).
2. On `startTrip()`: record start time, set screen flag via callback to ViewModel.
3. On each telemetry event during active trip, compute latency (`SystemClock.elapsedRealtime()` difference) and store data points.
4. On `stopTrip()`: calculate summary metrics from stored records using helper functions (distance, fuel, duration, coolant stats).
5. Emit Summary state with calculated values.
6. Add unit tests for each transition and calculation.

**Verification:**
- Unit test: simulate start/stop; assert correct states emitted.
---

### Task 4: UI Screen‑Lock Handling
**Objective:** Prevent the device from sleeping during active trip.

**Files Modified:**
- `app/src/main/java/com/versahud/ui/VersahudViewModel.kt`
- `app/src/main/res/layout/activity_main.xml` (add flag usage if needed)

**Steps:**
1. In ViewModel, expose a LiveData<Boolean> `keepScreenOn` tied to TripState.
2. Activity observes and sets `window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)` when true; clears when false.
3. Write UI test verifying flag toggling.

**Verification:**
- UI test: start trip, check flag set; stop trip, flag cleared.
---

### Task 5: Post‑Trip Summary Calculations
**Objective:** Compute distance, fuel consumption, duration, and coolant stats.

**Files Modified:**
- `app/src/main/java/com/versahud/domain/utils/SummaryCalculator.kt` (new)
- `app/src/main/java/com/versahud/domain/usecases/TripManagerUseCase.kt`

**Steps:**
1. Implement functions: `calculateDistance(records)`, `estimateFuelUsed(records)`, `duration(start, end)`, `coolantStats(records)`.
2. Use speed and timestamp for distance; fuel level delta for consumption.
3. Add unit tests with mock data sets.

**Verification:**
- Unit test: known sequence yields expected metrics within tolerance.
---

### Task 6: Unit Tests for Repository & UseCase
**Objective:** Ensure 100 % coverage of new logic.

**Files Created:**
- `app/src/test/java/com/versahud/data/ObdRepositoryImplTest.kt`
- `app/src/test/java/com/versahud/domain/usecases/TripManagerUseCaseTest.kt`

**Steps:**
1. Mock Bluetooth service and SharedPreferences.
2. Verify telemetry emission, latency calculation, and state transitions.
3. Use JUnit5 + Mockito.

**Verification:**
- Run `./gradlew test` expecting all tests PASS.
---

### Task 7: Integration Test (Full Flow)
**Objective:** Simulate a trip from start to summary.

**Files Created:**
- `app/src/androidTest/java/com/versahud/integration/TripFlowTest.kt`

**Steps:**
1. Use Robolectric or AndroidX Test to launch Activity.
2. Mock OBD service to emit predetermined telemetry.
3. Trigger start, wait for emissions, stop.
4. Assert UI displays correct summary values.

**Verification:**
- Run `./gradlew connectedAndroidTest` expecting all tests PASS.
---

### Task 8: Documentation & CI Update
**Objective:** Update README and CI to reflect new features.

**Files Modified:**
- `README.md`
- `.github/workflows/android.yml`

**Steps:**
1. Add section on trip lifecycle.
2. Ensure CI runs unit and integration tests.
3. Commit all changes.

---

## Risk & Open Questions
- **Screen‑Lock Implementation**: Android API changes may affect FLAG_KEEP_SCREEN_ON; confirm behavior on target SDKs.
- **Latency Measurement Accuracy**: Need to decide whether to measure from send to receive or just timestamp of packet arrival.
- **Fuel Consumption Formula**: Requires clarification on available data (fuel level, engine RPM). Will use simple delta for now.
- **Time‑Series Storage Size**: For long trips, Room may grow large; consider pruning older records if needed.
---

## Next Steps
Once this plan is saved, proceed with subagent-driven-development. Each task will be dispatched to a subagent with the `android-versahud-feature-workflow` skill for consistent workflow and test enforcement.
