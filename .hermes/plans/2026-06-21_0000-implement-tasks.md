# VersaHUD TODO Implementation Plan
> **For Hermes:** Use subagent-driven-development skill to implement this plan task-by-task.
>
> **Goal:** Execute the 10 tasks outlined in the attached spec and ensure all code compiles with full test coverage.
>
> **Architecture:** Clean Architecture – Domain, Data, Presentation layers. Tasks are broken into bite‑size units that can be delegated to subagents.
>
> **Tech Stack:** Kotlin (Android), Gradle, Coroutines, Flow, StateFlow, SharedPreferences.
---

## Task 1: Generate a high‑level feature checklist
**Objective:** Enumerate all functional items from `SPECS.md` that are not yet implemented or verified in the codebase.
**Files to inspect:**
- `app/src/main/java/com/jefflabonte/versa_hud/SPECS.md`
- `app/src/main/java/com/jefflabonte/versa_hud/data/repository/*`
- `app/src/main/java/com/jefflabonte/versa_hud/domain/usecase/*`
- `app/src/main/java/com/jefflabonte/versa_hud/ui/*` (especially `VersahudViewModel.kt`, `InfoScreen.kt`)
**Steps:**
1. Parse SPECS.md for feature headings (#1, #2, #3, #4).
2. Cross‑reference each item with code to see if implementation exists.
3. Note missing implementations or incomplete coverage (e.g., latency monitoring, trip state machine, summary calculations).
4. Produce a markdown TODO list.
**Verification:**
- Run `./gradlew test` to confirm no compilation errors.
- Ensure the generated TODO file is saved in `.hermes/plans/`. 
---

## Task 2: Document missing domain entities & use‑cases
**Objective:** Identify any domain models or use‑case classes referenced in specs but not present.
**Files to inspect:**
- `app/src/main/java/com/jefflabonte/versa_hud/domain/model/*`
- `app/src/main/java/com/jefflabonte/versa_hud/domain/usecase/*`
**Steps:**
1. List all entities required: `TripData`, `TelemetryReading`, `TripSummaryData`.
2. Check if each has a corresponding data class in the domain package.
3. If missing, create a placeholder data class with minimal properties.
4. Add unit test skeletons for each new entity.
**Verification:**
- Build succeeds.
- `./gradlew test` passes existing tests.
---

## Task 3: Implement latency monitoring logic
**Objective:** Add code to compute end‑to‑end latency between sending an OBD request and receiving the response, as required in SPECS #1.
**Files to modify:**
- `app/src/main/java/com/jefflabonte/versa_hud/data/repository/LiveObdDataRepository.kt`
- `app/src/main/java/com/jefflabonte/versa_hud/domain/usecase/TripStateUseCase.kt` (or new use‑case)
**Steps:**
1. Extend `LiveObdDataRepository` to record timestamp when request is sent.
2. Capture response time and compute latency.
3. Expose a Flow<Int> of latency values.
4. Update `VersahudViewModel` to collect latency and expose it via StateFlow.
5. Create unit tests in `app/src/test/java/.../ObdParserTest.kt` or new test file.
**Verification:**
- Unit test asserts latency value is non‑negative.
- UI shows latency field (manual check).
---

## Task 4: Complete trip state machine and screen lock handling
**Objective:** Ensure the app correctly transitions between Idle, Active Trip, and Post‑Trip Summary states and manages `FLAG_KEEP_SCREEN_ON` accordingly.
**Files to modify:**
- `app/src/main/java/com/jefflabonte/versa_hud/domain/usecase/TripStateUseCase.kt`
- `app/src/main/java/com/jefflabonte/versa_hud/ui/SystemLifecycleController.kt`
- `app/src/main/java/com/jefflabonte/versa_hud/ui/ScreenKeepOnManager.kt`
**Steps:**
1. Define an enum `TripState { IDLE, ACTIVE, SUMMARY }`.
2. Implement state transitions based on Bluetooth connection and trip start/stop events.
3. In `SystemLifecycleController`, observe state flow and set/unset `FLAG_KEEP_SCREEN_ON`.
4. Add unit tests for state transitions.
**Verification:**
- Unit test simulates connection loss >1 min triggers SUMMARY.
- Manual check: when active trip starts, screen stays on.
---

## Task 5: Persist last connected Bluetooth device MAC
**Objective:** Store and restore the last connected OBDII device address to satisfy SPECS #4.
**Files to modify:**
- `app/src/main/java/com/jefflabonte/versa_hud/data/repository/SettingsRepository.kt`
- `app/src/main/java/com/jefflabonte/versa_hud/domain/usecase/TripStateUseCase.kt` (or new use‑case)
**Steps:**
1. Add a method in `SettingsRepository` to save and retrieve MAC string.
2. On app start, read stored MAC and attempt reconnection automatically.
3. Handle permissions and Bluetooth state changes.
4. Unit test persistence logic using an in‑memory SharedPreferences mock.
**Verification:**
- Build passes.
- Test confirms saved MAC is retrieved correctly.
---

## Task 6: Implement post‑trip summary calculations
**Objective:** Compute total distance, fuel consumption, duration, and coolant temperature stats as described in SPECS #3.
**Files to modify / create:**
- `app/src/main/java/com/jefflabonte/versa_hud/domain/usecase/TripManagerUseCase.kt`
- `app/src/main/java/com/jefflabonte/versa_hud/domain/model/TripSummaryData.kt` (if not present)
**Steps:** 
1. Accumulate telemetry readings during active trip.
2. On trip end, calculate:
   - Distance: integrate speed over time.
   - Fuel consumption: difference in fuel level assuming known tank capacity.
   - Duration: elapsed time.
   - Temperature stats: min/max/average.
3. Return a `TripSummaryData` object.
4. Expose via ViewModel and display on summary screen.
5. Add unit tests for each calculation.
**Verification:**
- Unit test with mock telemetry data verifies calculations.
---

## Task 7: Expand UI to show new metrics
**Objective:** Update `InfoScreen.kt` and related composables to display speed, latency, distance, fuel, duration, coolant stats.
**Files to modify:**
- `app/src/main/java/com/jefflabonte/versa_hud/ui/InfoScreen.kt`
- `app/src/main/java/com/jefflabonte/versa_hud/ui/VersahudViewModel.kt` (state exposure)
**Steps:**
1. Add new StateFlow properties in ViewModel.
2. Update composables to consume and display them.
3. Ensure layout remains responsive.
4. Add UI tests if available.
**Verification:**
- Manual check: screen shows all metrics during active trip.
---

## Task 8: Write comprehensive unit tests for all new logic
**Objective:** Reach 100 % test coverage per SPECS requirement.
**Files to create:**
- `app/src/test/java/com/jefflabonte/versa_hud/domain/usecase/*Test.kt`
- `app/src/test/java/com/jefflabonte/versa_hud/ui/*Test.kt`
**Steps:**
1. For each new use‑case, write tests covering normal and edge cases.
2. Mock dependencies (BluetoothManager, SharedPreferences, etc.).
3. Use Robolectric or AndroidX Test for UI components if needed.
4. Run `./gradlew test` to confirm coverage.
**Verification:**
- Coverage report shows 100 % for new modules.
---

## Task 9: Review code against Clean Architecture & SOLID principles
**Objective:** Ensure no business logic leaks into UI, and all dependencies are injected properly.
**Files to inspect:**
- All modified files from previous tasks.
**Steps:**
1. Run static analysis (Detekt) if configured.
2. Check for any `@Inject` or manual construction that violates DIP.
3. Refactor if necessary.
**Verification:**
- Detekt passes with no critical warnings.
---

## Task 10: Final build & CI verification
**Objective:** Confirm the entire project builds and tests pass on Gradle.
**Steps:**
1. Execute `./gradlew clean assembleDebug test`.
2. Resolve any failures.
3. Commit all changes.
**Verification:**
- Build outputs APK.
- Test suite passes with 100 % coverage.
---

## Risks & Open Questions
- **Bluetooth permissions**: Do we have runtime permission handling? If not, need to add.
- **Battery usage**: Continuous OBD polling may drain battery; consider throttling.
- **Data persistence**: Using SharedPreferences for telemetry might be insufficient for large data sets.
- **UI thread safety**: Ensure all state updates happen on main thread.
- **Testing environment**: Some tests may require Android instrumentation; consider mocking.
---

**Next steps:** Use the `subagent-driven-development` skill to execute each task. Let me know if you want me to start executing or refine any part of this plan.