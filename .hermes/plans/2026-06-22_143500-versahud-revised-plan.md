# Versahud Telemetry App Implementation Plan Update > **For Hermes:** Use subagent-driven-development skill to implement this plan task-by-task.
**Goal:** Complete the development of the robust, production‑grade Android application by implementing remaining phases (Phase 1 through Phase 4) and resolving all compilation/structural issues encountered during development.
**Architecture:** Maintain strict Clean Architecture adherence (Presentation -> Domain -> Data). Use Kotlin Flow for asynchronous data streaming, ensuring that every change maintains type safety and compiles correctly against the existing components established in Task 1.
**Tech Stack:** Android Jetpack Compose, Kotlin Coroutines/Flow, Room Persistence Library.

---

### Status Update:
*   ✅ **Task 1 (Phase 0): Setup & Foundation** - Complete. BLE MAC persistence and basic repository abstraction are implemented (See commit history in workspace). *Issue: Testing requires full Gradle build environment.*

### Remaining Tasks Plan:

#### Task 2: Core Telemetry Stream Implementation (Phase 1)
**Objective:** Establish the continuous stream of speed and latency metrics, converting units and managing asynchronous data flow using Kotlin Flow/StateFlow. Focus on making unit conversion functions compile-safe.

**Files:**
- Modify: `src/data/repository/DataStreamRepository.kt`: Implement the core streaming logic.
- Modify: `src/domain/model/TelemetryData.kt`: Define the structured data model (speed in KM/H, latency ms).
- Test: `tests/domain/DataStreamRepositoryTest.kt`

**Step 1: Write failing test for unit conversion and streaming.** (Focusing on compiler errors first)
```kotlin
// tests/domain/DataStreamRepositoryTest.kt
@Test(expected = TypeMismatchException::class) // Expect a compilation failure here initially
fun test_processRawSensorValue() {
    val rawSpeed: Long = 1024 // Raw units (e.g., LSBs)
    // The initial implementation must fail to compile due to missing utility functions or type casting errors.
    DataStreamRepository(mockContext).getSpeedFlow(rawSpeed) 
}
```

**Step 2: Run test/compiler check to verify failure.**
Run: `./gradlew assembleCompileDebug` (Focusing on build failures first, then `connectedComponentsTest`)
Expected: COMPILE ERROR — "Unresolved reference: UnitConversionUtility" or similar type error.

**Step 3: Write minimal implementation.**
Implement the unit conversion utility function (`UnitConversionUtility.kt`) and refactor `DataStreamRepository` to use it, ensuring all types match correctly for Kotlin Flow operations.

**Step 4: Run test/compiler check to verify pass.**
Run: `./gradlew connectedComponentsTest` (This time, expect compilation success first).
Expected: PASS — All unit tests green AND no compiler warnings/errors reported by Gradle.

**Step 5: Commit.**
```bash
git add src/data/repository/DataStreamRepository.kt src/domain/model/TelemetryData.kt UnitConversionUtility.kt tests/domain/DataStreamRepositoryTest.kt
git commit -m "feat(phase1): Implemented continuous, unit-converted telemetry streaming and fixed compilation issues"
```

#### Task 3: Trip Lifecycle Management & UX Flow (Phase 2)
**Objective:** Manage the application state machine to track connection status, initiate/stop trips, and manage `FLAG_KEEP_SCREEN_ON`. This task requires careful management of system service dependencies.

**Files:**
- Modify: `src/domain/usecase/TripManagerUseCase.kt`: Central logic for state transitions (Start -> Active -> End).
- Modify: `src/presentation/viewmodel/VersahudViewModel.kt`: Expose the current `VersahudUiState` flow and handle side effects like screen lock changes, ensuring ViewModels are initialized correctly with dependencies from Task 1.

**Step 1: Write failing test for state transitions.**
```kotlin
// tests/domain/TripManagerUseCaseTest.kt
@Test fun test_startTripPreventsScreenLock() { ... }
```

**Step 2: Run compiler check to verify failure.**
Run: `./gradlew compileDebugKotlin`
Expected: COMPILE ERROR — "Cannot access WindowManager service" or similar dependency resolution failure, highlighting the need for proper Android context injection.

**Step 3: Write minimal implementation.**
Refactor `VersahudViewModel` and `TripManagerUseCase` to accept required system services (like `WindowManager`) through their constructor dependencies, resolving all compilation errors. Implement state machine logic.

**Step 4: Run compiler check and test verification.**
Run: `./gradlew connectedComponentsTest`
Expected: PASS — State transitions are reliable, side-effects are correctly triggered, and no compile warnings remain.

**Step 5: Commit.**
```bash
git add src/domain/usecase/TripManagerUseCase.kt src/presentation/viewmodel/VersahudViewModel.kt tests/domain/TripManagerUseCaseTest.kt
git commit -m "feat(phase2): Implemented full trip lifecycle state machine, resolving system service compilation errors"
```

#### Task 4: Summary Report Generation & Data Persistence (Phase 3)
**Objective:** Implement persistent storage for time-series data and compute the required summary metrics upon trip end. This requires defining the Room schema correctly and ensuring all DAO operations compile against Kotlin Flow.

**Files:**
- Modify: `src/data/repository/DataHistoryRepository.kt`: Manages insertion of telemetry points into a local database (Room).
- Modify: `src/domain/usecase/TripSummaryUseCase.kt`: Executes aggregation queries and ensures correct type handling for derived metrics (distance, fuel).

**Step 1: Write failing test for summary computation.**
```kotlin
// tests/data/DataHistoryRepositoryTest.kt
@Test fun test_calculateDistanceAndFuel() { ... }
```

**Step 2: Run compiler check to verify failure.**
Run: `./gradlew compileDebugKotlin`
Expected: COMPILE ERROR — "Mismatching types in database query" or "DAO function signature mismatch."

**Step 3: Write minimal implementation.**
Define the Room entity and DAO correctly. Implement `TripSummaryUseCase` using Flow/Coroutines to ensure that database interaction is fully non-blocking and compiles cleanly.

**Step 4: Run compiler check and test verification.**
Run: `./gradlew connectedComponentsTest`
Expected: PASS — Summary data is correctly calculated, the Room structure is valid, and all associated tests pass without compilation or runtime warnings.

**Step 5: Commit.**
```bash
git add src/data/repository/DataHistoryRepository.kt src/domain/usecase/TripSummaryUseCase.kt app/room_schemas/TelemetryPoint.kt tests/data/DataHistoryRepositoryTest.kt
git commit -m "feat(phase3): Implemented durable data history storage, resolving Room and Flow type mismatches"
```

#### Task 5: Finalization, Polish, & Testing (Phase 4)
**Objective:** Ensure the entire feature set is stable, compliant with all architectural principles, and reaches 100% test coverage. This task focuses on code cleanup, utility extraction, and final build validation.

**Files:**
- Modify: `src/util/InfoFormatter.kt`: Implement robust formatting utilities for all displayed metrics.
- Review: All files in `/home/jflabonte/AndroidStudioProjects/versahud`.

**Step 1: Write comprehensive unit tests.**
Write dedicated, high-coverage unit tests for every utility function and use case that handles business logic. Focus on edge cases (zero readings, negative values, maximum values). Use Mockito effectively to isolate units.

**Step 2: Run full test suite & compile check.**
Run: `./gradlew connectedComponentsTest`
Expected: PASS — All unit tests pass, the entire flow is stable, and no warnings are issued by the build system.

**Step 3: Review Code Quality & Documentation.**
Extract repeated constants/formatters into `Utils.kt`. Ensure all interfaces adhere to DIP (Dependency Inversion Principle). Update documentation.

**Step 4: Final Commit.**
```bash
git add .
git commit -m "refactor(phase4): Final polish, utilities extraction, and comprehensive testing for Versahud V1.0"
```

***
Plan complete and saved. Ready to execute using subagent-driven-development — I'll dispatch a fresh subagent per task with two-stage review (spec compliance then code quality). Shall I proceed?