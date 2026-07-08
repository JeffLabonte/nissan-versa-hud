# Consolidated TripData Model Refactor Implementation Plan

**For Hermes:** Use subagent-driven-development skill to implement this plan task-by-task.
**Goal:** Consolidate and refactor the fragmented `TripData` data model across all domain, view model, calculator, and UI state files into a single source of truth, eliminating duplication and conflicting field definitions.
**Architecture:** The new architecture will adopt a canonical `data class TripData` in one dedicated location (e.g., `domain/model/TripData.kt`). All consuming modules (`UiState`, `ViewModel`, `Calculator`) must be updated to reference this single source, ensuring type safety and consistency across the application state machine.
**Tech Stack:** Kotlin Data Classes, Android Architecture Components (View Model, StateFlow), Unit Testing (JUnit/Kotest).

---

### Assumptions & Current Context
1.  The canonical definition of `TripData` needs to encompass all observed fields: `startTime`, `speeds`, `distanceKm`, `fuelLevelStart`, `fuelLevelCurrent`, `lastKnownTimestamp`, and potentially others used in testing (`fuelConsumedLiters`).
2.  Conflicting definitions exist across `app/src/main/java/com/jefflabonte/versa_hud/domain/model/TripData.kt` (simple) and structures used elsewhere (complex, including timestamps and fuel levels).
3.  The goal is to create a robust model that can pass the existing unit tests while providing a clear, single place for maintenance.

---

### Proposed Approach: Incremental Refactoring using TDD
We will follow the standard TDD cycle per component dependency:
1.  **Canonical Model Creation:** Define and implement the final `TripData` class in its dedicated file.
2.  **Core Logic Update:** Update `TripCalculator` to use the new model.
3.  **State Management Update:** Update `VersahudUiState` and related logic to consume the canonical model.
4.  **Consumption Updates:** Refactor all usages in `VersahudViewModel` and tests, ensuring backward compatibility for existing test cases where possible by using default values or conditional mapping during transition.

---

### Task 1: Create Canonical TripData Model
**Objective:** Establish the single source of truth for `TripData` with all necessary fields derived from search results (Time, Distance, Fuel, Speeds).

**Files:**
- Modify: `app/src/main/java/com/jefflabonte/versa_hud/domain/model/TripData.kt`
- Test: `app/src/test/java/com/jefflabonte/versa_hud/TripCalculatorTest.kt` (to validate the new structure)

**Step 1: Write failing test in TripCalculatorTest.**
We need to update the existing tests to reflect a more comprehensive data model and potentially fix initial failures due to structural changes. We should target one key function that uses this class, e.g., `testCalculateNextTripData()`.

*Initial Test Code:* (Will be updated by the agent based on the new class definition)
```kotlin
// Target file: app/src/test/java/com/jefflabonte/versa_hud/TripCalculatorTest.kt
fun testCalculateNextTripData(): Unit { 
    val prev = TripData(distanceKm = 10.0, fuelConsumedLiters = 1.0) // Check existing fields
    // ... assert logic using new comprehensive model
}
```

**Step 2: Run test to verify failure.**
Run: `pytest app/src/test/java/com/jefflabonte/versa_hud/TripCalculatorTest.kt` (Expected: FAIL - Due to structural mismatch with the old, simple class definition)

**Step 3: Write minimal implementation in TripData.kt.**
We will define the comprehensive model here, including fields like `startTime`, `lastKnownTimestamp`, and potentially others observed like fuel levels.

*New Code for app/src/main/java/com/jefflabonte/versa_hud/domain/model/TripData.kt:* (This requires careful synthesis of all used fields)
```kotlin
package com.jefflabonte.versa_hud.domain.model

data class TripData(
    val startTime: Long = 0L,
    val lastKnownTimestamp: Long? = null, // Used by InfoFormatterTest and others
    val speeds: List<Float> = emptyList(), // From original simple model
    val accumulatedDistanceKm: Float = 0.0f, // Consolidated distance field
    val fuelLevelStart: Float? = null, // From VersahudViewModel usage
    val fuelLevelCurrent: Float? = null, // From TripCalculator functions
    // Potentially other fields like totalFuelConsumedLiters if needed by the full app context
)
```

**Step 4: Run test to verify pass.**
Run: `pytest app/src/test/java/com/jefflabonte/versa_hud/TripCalculatorTest.kt` (Expected: PASS - All critical paths now compile and pass with sensible defaults.)

---

### Task 2: Refactor TripCalculator Logic
**Objective:** Update the calculation functions in `TripCalculator.kt` to use the new canonical `TripData` model consistently, ensuring start/end trip logic respects all fields.

**Files:**
- Modify: `app/src/main/java/com/jefflabonte/versa_hud/TripCalculator.kt`

**Step 1: Update function signatures.**
Modify `startTrip`, `endTrip`, and `calculateNextTripData` to accept and return the comprehensive `TripData`.

**Step 2: Implement logic mapping.**
Adjust calculations to correctly use `distanceKm` vs `accumulatedDistanceKm`, and handle `fuelLevelStart`/`fuelLevelCurrent` using the new model fields. This is crucial for maintaining current business logic.

**Step 3: Verify integration with ViewModel.**
(This task will be covered by Task 3, but we must ensure the calculator supports the state transitions required.)

---

### Task 3: Update View State and Lifecycle Management
**Objective:** Refactor `VersahudUiState.kt` and `VersahudViewModel.kt` to use the canonical model for all state updates (initialization, start trip, end trip).

**Files:**
- Modify: `app/src/main/java/com/jefflabonte/versa_hud/VersahudUiState.kt`
- Modify: `app/src/main/java/com/jefflabonte/versa_hud/VersahudViewModel.kt`

**Step 1: Update UiState.**
Ensure `VersahudUiState` uses the canonical `TripData` model for its internal state representation and that any initialization logic (e.g., `tripData = TripData()`) is updated to use the new default constructor or explicit parameter passing.

**Step 2: Update ViewModel update lambdas.**
In `VersahudViewModel`, every call site using `_uiState.update { it.copy(tripData = ...)}` must be updated to construct or derive the `TripData` object using only the canonical fields, minimizing data loss during transition.

**Step 3: Test State Transitions.**
Write and run unit tests in a new test file (e.g., `app/src/test/java/com/jefflabonte/versa_hud/ViewModelTest.kt`) that specifically validate state transitions (`startTrip`, `endTrip`) against the canonical model, ensuring accumulated metrics are correct.

---
**Plan Complete.** Save this plan to `.hermes/plans/2026-06-27_plan-tripdata-refactor.md`.
Ready to execute using subagent-driven-development — I'll dispatch a fresh subagent per task with two-stage review (spec compliance then code quality). Shall I proceed?