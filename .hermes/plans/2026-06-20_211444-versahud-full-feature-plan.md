# Versahud Full Feature Implementation Plan
> **For Hermes:** Use subagent‑driven‑development skill to implement this plan task‑by‑task.
**Goal:** Deliver a fully functional Android app that reads real‑time OBDII telemetry, tracks trips, manages screen lock, and generates post‑trip summaries with 100 % test coverage.
**Architecture:** Clean Architecture split into Presentation (ViewModel + Compose UI), Domain (UseCases & Entities), Data (BluetoothRepo, PersistenceRepo). StateFlow drives UI; coroutines handle async streams.
**Tech Stack:** Kotlin 1.9+, AndroidX, Coroutines, Flow, SharedPreferences, JUnit5/KotlinTest, MockK, Gradle.

---

## Task Overview
| # | Task Name | Objective |
|---|-----------|-----------|
| 1 | Project Scaffold & Tooling | Add missing build files, lint config, and test harness. |
| 2 | Bluetooth Abstraction Layer | Implement `BluetoothOBDRepository` with connection persistence. |
| 3 | Data Model & Utilities | Create telemetry data classes and formatters. |
| 4 | ViewModel Core Logic | Handle trip state machine, latency calc, speed conversion. |
| 5 | UI Composables | Build `InfoScreen`, lock‑screen handling, summary screen. |
| 6 | Persistence | Store last device MAC & trip history in SharedPreferences. |
| 7 | Unit Tests (Domain) | TDD for ViewModel and utilities. |
| 8 | Integration Test Harness | Simulate OBD stream, verify state transitions. |
| 9 | Coverage & CI | Generate JaCoCo coverage report, enforce thresholds.

---

## Detailed Tasks

### Task 1: Project Scaffold & Tooling
**Objective:** Ensure build system and testing framework are in place.
**Files to modify or create:**
- `build.gradle.kts` (root)
- `app/build.gradle.kts`
- `.gitignore`
**Steps:**
1. Open root `build.gradle.kts`. Add plugins: kotlin("jvm"), kotlin("android"), plugin("org.jetbrains.kotlin.plugin.serialization").
2. In `app/build.gradle.kts`, add dependencies:
   - implementation "androidx.lifecycle:lifecycle-viewmodel-ktx"
   - implementation "androidx.compose.ui:ui"
   - testImplementation "org.junit.jupiter:junit-jupiter-api"
   - testRuntimeOnly "org.junit.jupiter:junit-jupiter-engine"
   - testImplementation "io.mockk:mockk"
3. Add Android default entries to `.gitignore`.
4. Run `./gradlew :app:test` to confirm tests run.

### Task 2: Bluetooth Abstraction Layer
**Objective:** Implement repository that connects, streams data, and persists last device MAC.
**Files to create:**
- `src/main/kotlin/com/versahud/data/BluetoothOBDRepository.kt`
- optional `src/main/res/xml/bt_connection.xml` (placeholder)
**Steps:**
1. Create interface in `data` package:
   ```kotlin
   interface BluetoothOBDRepository {
       fun connect(deviceMac: String): Flow<ObdTelemetry>
       suspend fun disconnect()
       fun lastConnectedDevice(): String?
   }
   ```
2. Implement concrete class using Android Bluetooth APIs (mockable for tests).
3. Add persistence helper `PersistenceRepo` that uses `SharedPreferences`.

### Task 3: Data Model & Utilities
**Objective:** Define telemetry data classes and conversion utilities.
**Files to create:**
- `src/main/kotlin/com/versahud/domain/model/ObdTelemetry.kt`
- `src/main/kotlin/com/versahud/domain/util/Formatters.kt`
**Steps:**
1. Telemetry data:
   ```kotlin
   data class ObdTelemetry(
       val speedRaw: Int,
       val coolantTempRaw: Int,
       val rpm: Int,
       val fuelLevel: Double,
       val timestamp: Long = System.currentTimeMillis()
   )
   ```
2. Utility to convert speed raw to km/h and compute latency:
   ```kotlin
   object TelemetryUtils {
       fun speedKmH(raw: Int): Float = raw * 0.1f // example factor
       fun latency(startMs: Long, endMs: Long) = (endMs - startMs).toFloat()
   }
   ```

### Task 4: ViewModel Core Logic
**Objective:** Implement trip state machine, latency calculation, and expose StateFlow for UI.
**Files to create/modify:**
- `src/main/kotlin/com/versahud/presentation/VersahudViewModel.kt`
**Steps:**
1. Define sealed class `TripState` (Idle, Active, Summary).
2. Use `MutableStateFlow<VersahudUiState>` to emit UI state.
3. On connect, start coroutine collecting from repository, update state, compute latency, convert speed.

### Task 5: UI Composables
**Objective:** Build main screen showing telemetry and summary.
**Files to create/modify:**
- `src/main/kotlin/com/versahud/ui/InfoScreen.kt`
- `src/main/kotlin/com/versahud/ui/SummaryScreen.kt`
**Steps:**
1. Use Compose to display speed, coolant temp, latency.
2. Add `FLAG_KEEP_SCREEN_ON` in Activity when state is Active.

### Task 6: Persistence
**Objective:** Store last device MAC and trip history.
**Files to create/modify:**
- `src/main/kotlin/com/versahud/data/PersistenceRepo.kt`
**Steps:**
1. Provide methods `saveLastDevice(mac)` and `loadLastDevice()`.
2. On app start, ViewModel reads last device and auto‑connects.

### Task 7: Unit Tests (Domain)
**Objective:** Achieve 100 % coverage for utilities and ViewModel logic.
**Files to create/modify:**
- `src/test/kotlin/com/versahud/domain/util/FormattersTest.kt`
- `src/test/kotlin/com/versahud/presentation/VersahudViewModelTest.kt`
**Steps:**
1. Write tests for speed conversion, latency calc.
2. Mock repository to emit telemetry; assert ViewModel state transitions.

### Task 8: Integration Test Harness
**Objective:** Simulate full OBD stream and verify UI state machine.
**Files to create/modify:**
- `src/androidTest/kotlin/com/versahud/integration/OdBIntegrationTest.kt`
**Steps:**
1. Use Robolectric or AndroidJUnitRunner to start Activity, inject mock BluetoothRepo.
2. Assert that after a sequence of telemetry events, the summary screen shows correct metrics.

### Task 9: Coverage & CI
**Objective:** Generate JaCoCo coverage report and enforce 100 % threshold.
**Files to modify:**
- `app/build.gradle.kts` – add JaCoCo plugin and set `minimumCoverage = 1.0`.
**Steps:**
1. Run `./gradlew :app:testDebugUnitTest -Pandroid.testInstrumentationRunnerArguments.class=com.versahud.IntegrationTest` to generate report.
2. Verify report shows 100 % coverage.

---

## Risks & Open Questions
- **Bluetooth API permissions** – ensure manifest entries and runtime permission handling are added.
- **Latency measurement accuracy** – confirm timestamp resolution on device.
- **Screen lock handling** – verify `FLAG_KEEP_SCREEN_ON` works across Android versions.
- **Test environment** – need a mock OBD adapter or simulated data source.

---

## Next Steps
1. Create the plan file via `write_file`. 
2. Confirm plan is saved and ready for execution.

---

**Action:** Writing plan to `.hermes/plans/2026-06-20_211444-versahud-full-feature-plan.md` now.