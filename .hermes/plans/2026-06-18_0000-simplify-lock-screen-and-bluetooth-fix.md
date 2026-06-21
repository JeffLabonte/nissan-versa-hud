# Simplify Lock Screen Logic and Fix Bluetooth Permission Issue Implementation Plan

> **For Hermes:** Use subagent-driven-development skill to implement this plan task‑by‑task.

## Goal
Remove the legacy screen‑lock management code, replace it with a lightweight flag that turns the device display on while the car is running, and add runtime permission handling for Bluetooth connectivity to prevent crashes during app startup.

## Current Context & Assumptions
- The project is an Android Jetpack Compose application (`app/src/main/java/com/jefflabonte/versa_hud`).
- `MainActivity.kt` currently calls `window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)` unconditionally at launch.
- A dedicated `ScreenKeepOnManager` / `TrackingService` exists but is not wired to the trip state.
- The app accesses `BluetoothAdapter.getBondedDevices()` in a lambda that runs on composable initialization, causing a `SecurityException` if the `BLUETOOTH_CONNECT` permission has not been granted.
- Target SDK is 33 (Android 13), which requires runtime permissions for Bluetooth.
- Users expect the screen to stay awake only when a trip is active; otherwise it should sleep.

## Proposed Approach
1. **Remove legacy lock‑screen manager** – delete or comment out unused classes (`ScreenKeepOnManager`, `TrackingService`).
2. **Add a simple TripState observer** that toggles the keep‑screen flag on the `Window` based on whether the car is running.
3. **Guard Bluetooth access** with a runtime permission check and request flow, ensuring the call to `getBondedDevices()` only happens after permission is granted.
4. **Update tests** to cover the new behavior: screen flag changes and permission handling.
5. **Cleanup**: remove unused imports, update documentation, and run lint/tests.

## Step‑by‑Step Plan
### Task 1 – Identify & Remove Unused Lock‑Screen Code
- **Files Modified:**
  - `app/src/main/java/com/jefflabonte/versa_hud/ScreensKeepOnManager.kt` (if present)
  - `app/src/main/java/com/jefflabonte/versa_hud/TrackingService.kt`
  - Any references in other files.
- **Actions:**
  1. Search for occurrences of `ScreenKeepOnManager`, `TrackingService`, and `FLAG_KEEP_SCREEN_ON` outside `MainActivity`. Use `search_files("ScreenKeepOnManager", target="content")`.
  2. Delete the classes or comment them out if they might be reused later.
  3. Remove any imports of these classes from other files.
- **Verification:** Run `./gradlew app:assembleDebug` and ensure no compilation errors.

### Task 2 – Implement TripState‑Based Screen Flag in MainActivity
- **File Modified:** `app/src/main/java/com/jefflabonte/versa_hud/MainActivity.kt`
- **Actions:**
  1. Remove the unconditional `window.addFlags(...)` call.
  2. Create a composable state `var isCarRunning by remember { mutableStateOf(false) }` (or use existing TripViewModel if present).
  3. Observe trip start/stop events via `LaunchedEffect` or Flow collection, and inside the effect toggle:
     ```kotlin
     if (isCarRunning) {
         window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
     } else {
         window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
     }
     ```
  4. Ensure this code runs on the UI thread.
- **Verification:** Unit test a simple composable that simulates trip start/stop and checks flag state via `InstrumentationRegistry` or mocking `Window`. Also run app to visually confirm screen stays awake during active trip.

### Task 3 – Add Runtime Bluetooth Permission Guard
- **File Modified:** `app/src/main/java/com/jefflabonte/versa_hud/MainActivity.kt` (or a dedicated Bluetooth helper).
- **Actions:**
  1. Declare `BLUETOOTH_CONNECT` in `AndroidManifest.xml` if not already present.
  2. In the lambda that calls `BluetoothAdapter.getBondedDevices()`, first check `ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED`.
  3. If not granted, request permission using `ActivityResultLauncher` or `requestPermissions`. Add a callback to retry the operation once granted.
  4. Ensure the lambda is only executed after permission is granted.
- **Verification:** Write an instrumented test that launches MainActivity without granting Bluetooth permission, triggers the code path, and asserts no crash occurs. Also test that when permission is granted, `getBondedDevices()` returns expected list.

### Task 4 – Update Tests & Documentation
- **Files Modified:***
  - Existing unit tests in `app/src/test/java/...` to cover new screen‑flag logic.
  - Add a new test class `BluetoothPermissionTest.kt`.
  - Update README or documentation notes about runtime permission handling.
- **Actions:**
  1. Write tests using `runBlockingTest` and `MockK` (or Mockito) to simulate permission grant/deny.
  2. Verify that no SecurityException is thrown.
- **Verification:** Run `./gradlew testDebugUnitTest` and ensure all tests pass.

### Task 5 – Cleanup & Lint
- **Files Modified:** None specific; run global tools.
- **Actions:**
  1. Execute `./gradlew ktlintCheck` or equivalent lint task.
  2. Resolve any formatting or unused import warnings.
  3. Commit changes with clear message: "feat: simplify screen‑lock and add bluetooth permission guard".

## Risks & Open Questions
- **Risk:** Removing the existing `ScreenKeepOnManager` may break other parts of the app that previously relied on it indirectly. Mitigation: search for imports before deletion.
- **Risk:** Runtime permission flow might interfere with the Compose lifecycle if not handled correctly. Mitigation: use `rememberLauncherForActivityResult` and ensure state persists across recompositions.
- **Open Question:** Should we persist trip state in a ViewModel so that screen flag survives configuration changes? Likely yes; plan assumes existing TripViewModel exists.

## Deliverables
1. Updated `MainActivity.kt` with trip‑based screen flag logic.
2. Removed legacy lock‑screen classes/files.
3. Runtime permission guard for Bluetooth in the relevant code path.
4. New or updated unit tests covering these changes.
5. Lint-cleaned project and commit message.

## Next Steps
After saving this plan, you can hand it off to subagents using the `subagent-driven-development` skill, one task per agent. Once all tasks pass their tests and lint checks, merge into main.
