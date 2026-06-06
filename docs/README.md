# VersaHUD - Project Documentation for Android Developers

Welcome to the **VersaHUD** project! This documentation helps you understand how kilometers are accumulated across car trips and how the navigation menu behaves throughout the app lifecycle.

## Project Overview
VersaHUD is an Android Head-Up Display (HUD) that connects to OBD-II Bluetooth adapters to show real-time vehicle data like speed, RPM, and fuel consumption. It tracks total accumulated distance driven across multiple trips.

### Key Features
- **Real-time Speed Display**: Shows current speed in km/h with connection status
- **Trip Tracking**: Automatically detects trip start/stop via car on/off state
- **Accumulated Distance Counter**: Continuously accumulates total km across ALL trips - the counter PERSISTS after car shutdown/restart (not reset)
- **Navigation Menu**: Always visible by default, can be toggled with swipe or button press

## Project Structure
- **`MainActivity.kt`**: UI layer using Jetpack Compose (Material 3 + Adaptive layouts)
- **`VersahudViewModel.kt`**: Business logic - manages state including `accumulatedDistanceKm` field
- **`ObdManager.kt`**: Low-level OBD-II Bluetooth communication driver
- **`TripCalculator.kt`**: Helper functions for distance calculations

## How the Km Counter Works (Important)

### Old Behavior (BROKEN):
- Trip counter would reset to 0 when each trip ended
- Navigation menu could disappear after car shutdown, making app unusable

### New Behavior (FIXED):

#### 1. Accrued Distance Persists Across Shutdowns
```kotlin
// In VersahudUiState:
val accumulatedDistanceKm: Double = 0.0  // NEVER RESETS between trips!
```

#### 2. Trip Cycle Flow
1. **Car ON (Dashboard)**: Displaying trip data, accumulating distance to `accumulatedDistanceKm`
2. **Car OFF (Summary)**: Shows total accumulated km, preserves it for future use
3. **Next Trip Start**: Continues from previous accumulated value - the counter continues!

#### 3. Navigation Menu Visibility
```kotlin
// In VersahudViewModel.kt:
fun restoreNav() {  // Ensure nav is visible when switching from SUMMARY to DASHBOARD
  _uiState.update { it.copy(showNav = true) }
}

fun hideNav() {
  _uiState.update { it.copy(showNav = false) }
}
```

The navigation menu remains visible by default and is restored properly after:
- Car shutdown → Summary screen shown with nav visible
- Car restart → Returns to DASHBOARD with nav still visible
- Connection drops while driving → Shows summary with nav visible

## Testing the Features

### Unit Tests for Trip Accumulation
```kotlin
@Test
fun accumulatedDistanceKm_persists_across_trips() {
  // 1. First trip: car drives 10 km → accumulatedDistanceKm = 10.0
  // 2. Car turns off → stays at 10.0 (preserved)
  // 3. Second trip: additional 5 km driven → accumulatedDistanceKm = 15.0
  // 4. Summary shown → shows "Total: 15.0 km"
  // 5. Car restarts → continues from 15.0, not starting fresh!
}

@Test  
fun navigationMenu_visible_after_trip_end() {
  // After trip ends (car off) → showNav = true (menu visible)
  // After car restarts → showNav remains true (not hidden)
}
```

## Code Highlights

### ViewModel State Structure
```kotlin
data class VersahudUiState(
    val currentDestination: AppDestinations,
    val accumulatedDistanceKm: Double = 0.0,  // PERSISTS!
    val tripData: TripData,                     // Resets per trip display
    val showNav: Boolean = true                  // Always starts visible
)
```

### Core Logic Loop (trip accumulation)
When car turns off during a trip:
```kotlin
if (!carNowOn && currentState.isCarOn) {
  nextDestination = AppDestinations.SUMMARY
  // Accumulate distance for future trips after shutdown
  val currentAccumulated = currentState.accumulatedDistanceKm + nextTripData.distanceKm
}
```

## Architecture Pattern

### MVVM Implementation
- **View** (`MainActivity.kt`): Observes ViewModel state via Compose
- **ViewModel** (`VersahudViewModel.kt`): Manages `accumulatedDistanceKm` and `showNav` state
- **Model** (`ObdManager.kt`): Provides sensor data (speed, RPM)

## Getting Started with Development
1. Build the app: `./gradlew assembleDebug`
2. Install on device: `adb install app/build/outputs/apk/debug/app-debug.apk`
3. Run tests: `./gradlew test`
4. Debug mode uses Android Studio's built-in emulators or physical devices

