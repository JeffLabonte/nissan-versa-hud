# Open Car HUD - Android Architecture Documentation

This document explains how Open Car HUD manages state, handles trips, and preserves accumulated distance data across car shutdowns and restarts.

## MVVM Architecture Overview

```mermaid
graph TD
    A[MainActivity - UI Layer] -->|collectAsStateWithLifecycle| B(VersahudViewModel)
    C[ObdManager] -->|Sensors (speed, RPM)| B
    D[DataStore - Settings] -.->|Settings| B
    E[Bluetooth Adapter] -.->|Device Connection| C
```

### Key Components

#### 1. ViewModel (`VersahudViewModel.kt`)
- Manages the central state with `accumulatedDistanceKm` that persists across trips
- Contains core logic for detecting trip boundaries (car on/off)
- Provides navigation menu control via `showNav` flag

#### 2. MainActivity (`MainActivity.kt`)
- Uses Jetpack Compose to display UI
- Collects ViewModel state changes and renders components accordingly
- Handles Bluetooth permission requests

#### 3. ObdManager (`ObdManager.kt`)
- Low-level communication with OBD-II device over Bluetooth
- Reads RPM, speed, fuel rate data at ~1 second intervals
- Provides `isConnected()` status

## Trip Accumulation Logic (Key Behavior)

### State Structure
```kotlin
data class VersahudUiState(
    val accumulatedDistanceKm: Double = 0.0,  // PERSISTS ACROSS ALL TRIPS
    val tripData: TripData,                    // Display-only per-trip data
    val showNav: Boolean = true                 // Navigation menu visibility
)

data class TripData(
    val distanceKm: Double = 0.0,              // Resets when new trip starts
    val fuelConsumedLiters: Double = 0.0,     // Accumulates per trip display
    val fuelLevelStart: Float? = null,         // For calculations only
    val fuelLevelCurrent: Float? = null        // For calculations only
)
```

### The Loop: How Trip State Changes Work

The core logic runs in a continuous loop (`startCoreLogicLoop()`):

1. **Read Sensors**: RPM, speed, fuel rate every 1 second
2. **Detect Trip Start** (car turns on while we weren't tracking):
   - Reset `tripData.distanceKm` to 0 (for fresh display)
   - Preserve `accumulatedDistanceKm` from previous trips
   
3. **Detect Trip End** (car turns off):
   - Switch to `SUMMARY` destination
   - Add completed trip distance to `accumulatedDistanceKm`
   - Keep navigation menu visible

4. **Accumulate While Driving**:
   - Update trip data with time elapsed and fuel rate
   - But don't modify `accumulatedDistanceKm` during normal driving
   
5. **Display on Summary Screen**:
   - Show `accumulatedDistanceKm` as "Total Distance"
   - Display clean/reset `tripData` (0 km) to indicate new trip ready

### Flow Diagram

```mermaid
sequenceDiagram
    participant User
    participant View
    participant ViewModel
    participant ObdManager

    Note over User: Car drives for 10 minutes
    ObdManager->>ViewModel: Speed: 60 km/h, RPM: 2000
    
    alt Trip Start (car on)
        ViewModel->>View: Show Dashboard with speed
    end
    
    Note over User: Turn off car at destination
    
    obdManager->>ViewModel: Speed: 0, isCarOn=false
    
    alt Trip End detected
        ViewModel->>View: Show Summary
        Note right of View: Total: 15.2 km<br/>shows accumulatedDistanceKm
    end

    Note over User: Turn car on for next trip
    
    obdManager->>ViewModel: Speed: 60, isCarOn=true
    
    Note right of ViewModel: TripData resets to 0<br/>but accumulatedDistanceKm = 15.2 continues
```

### Key Invariants

1. **`accumulatedDistanceKm` NEVER RESETS**: This value continuously grows and represents total km driven by the vehicle since it was last reset
2. **Navigation Menu Always Visible**: After trip end or car shutdown, `showNav=true` is maintained
3. **Car On/Off Detection**: Uses RPM threshold (>400 RPM indicates engine running)

### Code References

- **Trip accumulation logic**: `VersahudViewModel.startCoreLogicLoop()` (lines 126-220)
- **Summary destination handling**: When `currentDestination == SUMMARY`, displays accumulated distance
- **Navigation control**: `restoreNav()`, `hideNav()`, `toggleNav()` methods

## Testing the Behavior

Unit tests verify:
1. Km counter persists across multiple trips and shutdowns
2. Navigation menu is always visible after trip end
3. Connection drop while driving shows summary with nav visible
