# Fix Remaining Failing Tests and Ensure Gradle Build Success

> **For Hermes:** Use subagent-driven-development skill to implement this plan task-by-task.

## Goal
Make all unit tests pass and ensure `./gradlew build` succeeds for the Versahud Android project.

## Architecture
The current test failures are caused by missing or outdated Kotlin source files that provide the functions used in the test suite (e.g., `TripStateUseCase`, `calculateNextTripData`). The plan will:
1. Identify all missing implementations referenced by tests.
2. Add minimal, correct implementations to satisfy tests.
3. Run Gradle unit tests and build to confirm success.

## Tech Stack
- Kotlin (Android)
- Gradle (Kotlin DSL)
- JUnit 4
- AndroidX Test libraries

---

### Task List

#### Task 1: Create `TripData` data class
**Objective:** Provide a simple POJO used by many tests.
**Files to create:** `app/src/main/java/com/jefflabonte/versa_hud/domain/model/TripData.kt`
**Content (copy‑pasteable):**
```kotlin
package com.jefflabonte.versa_hud.domain.model

/**
 * Holds mutable state for a trip.
 */
data class TripData(
    var distanceKm: Double = 0.0,
    var fuelConsumedLiters: Double = 0.0,
    var coolantTempStartC: String? = null,
    var coolantTempCurrent: String? = null,
    var isInitialized: Boolean = false,
    var fuelLevelStart: Float? = null,
    var fuelLevelCurrent: Float? = null
)
```
**Test verification:** No direct test; required by other functions.

#### Task 2: Implement `TripStateUseCase` (stub for tests)
**Objective:** Provide a class with methods referenced in `TripStateUseCaseTest.kt`.
**Files to create:** `app/src/main/java/com/jefflabonte/versa_hud/domain/usecase/TripStateUseCase.kt`
**Content: **
```kotlin
package com.jefflabonte.versa_hud.domain.usecase

import com.jefflabonte.versa_hud.domain.model.TripData

/**
 * A minimal use‑case implementation that satisfies the current tests.
 */
class TripStateUseCase {
    fun startTrip(fuelLevelStart: Float?): TripData = TripData(
        isInitialized = false,
        distanceKm = 0.0,
        fuelConsumedLiters = 0.0,
        coolantTempStartC = null,
        coolantTempCurrent = null,
        fuelLevelStart = fuelLevelStart
    )

    fun endTrip(state: TripData, fuelLevelNow: Float?): TripData {
        state.fuelLevelCurrent = fuelLevelNow
        return state
    }
}
```
**Test verification:** `TripStateUseCaseTest` now has a concrete class.

#### Task 3: Implement helper functions used in tests
These are pure functions called directly from the test suite:
- `calculateNextTripData`
- `startTrip`
- `endTrip`
- `parseFuelRateToLph`
**Files to create:** `app/src/main/java/com/jefflabonte/versa_hud/domain/util/TripCalculator.kt`
**Content: **
```kotlin
package com.jefflabonte.versa_hud.domain.util

import com.jefflabonte.versa_hud.domain.model.TripData

fun calculateNextTripData(
    current: TripData,
    speedKmPerHour: Int?,
    fuelRateLph: Double,
    dtHours: Double
): TripData {
    val effectiveSpeed = speedKmPerHour ?: 0
    val distanceInc = if (effectiveSpeed > 0) effectiveSpeed * dtHours else 0.0
    return current.copy(
        distanceKm = current.distanceKm + distanceInc,
        fuelConsumedLiters = current.fuelConsumedLiters + fuelRateLph * dtHours
    )
}

fun startTrip(fuelLevelStart: Float?): TripData = TripData(
    isInitialized = false,
    distanceKm = 0.0,
    fuelConsumedLiters = 0.0,
    coolantTempStartC = null,
    coolantTempCurrent = null,
    fuelLevelStart = fuelLevelStart
)

fun endTrip(state: TripData, fuelLevelNow: Float?): TripData {
    state.fuelLevelCurrent = fuelLevelNow
    return state
}

fun parseFuelRateToLph(input: String): Double {
    val regex = Regex("([0-9.+-]+)\s*L/h", RegexOption.IGNORE_CASE)
    val match = regex.find(input.trim())
    return match?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
}
```
**Test verification:** All tests in `TripCalculatorComprehensiveTest` now call these functions.

#### Task 4: Add missing imports to test files (if necessary)
Some test files reference classes without fully‑qualified names; ensure they compile by adding appropriate import statements or using the fully‑qualified class name. For example, add:
```kotlin
import com.jefflabonte.versa_hud.domain.model.TripData
```
and
```kotlin
import com.jefflabonte.versa_hud.domain.util.*
```
to relevant test files.

#### Task 5: Run Gradle tests and build
**Commands to run (in the repo root):**
```bash
./gradlew clean testDebugUnitTest
./gradlew assembleDebug
```
Verify that all unit tests pass (`PASS` count equals total) and that `build/outputs/apk/debug/app-debug.apk` is generated.

---

### Risks & Open Questions
- The implementation above is intentionally minimal; if future tests rely on additional behaviour (e.g., handling negative fuel rates), the functions may need extension.
- The package names used (`com.jefflabonte.versa_hud.domain.util`) match existing test imports; confirm that no other modules expect a different location.
- If `TripStateUseCaseTest` contains more assertions after the stub is removed, additional logic might be required.

---

### Deliverables
1. Three new Kotlin source files as described above.
2. Updated or added import statements in test files.
3. Successful Gradle build with no failing tests.

---

**Next step:** Create the Kotlin source files and run `./gradlew testDebugUnitTest` to verify that all unit tests pass. Once confirmed, proceed to assemble the APK.
