# Bluetooth Permission Fix Plan

> **For Hermes:** Use subagent-driven-development skill to implement this plan task‑by‑task.

## Goal
Replace the incorrect `BLUETOOTH` permission with the required `BLUETOOTH_CONNECT` runtime permission and update all code that references it, ensuring no SecurityException occurs at startup.

## Current Context & Assumptions
- The app declares `<uses-permission android:name="android.permission.BLUETOOTH" />` in AndroidManifest.xml.
- Kotlin code checks for `ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH)` and requests the same permission.
- Target SDK 33 requires `BLUETOOTH_CONNECT` (and optionally `BLUETOOTH_SCAN`) for Bluetooth operations at runtime.

## Proposed Approach
1. Update AndroidManifest.xml to declare `BLUETOOTH_CONNECT`.
2. Replace all code references of `Manifest.permission.BLUETOOTH` with `Manifest.permission.BLUETOOTH_CONNECT`.
3. Ensure the permission request flow uses `ActivityResultContracts.RequestPermission()` for `BLUETOOTH_CONNECT`.
4. Add unit tests verifying that the correct permission is requested and granted.

## Step‑by‑Step Plan
### Task 1 – Update Manifest
- **File Modified:** `app/src/main/AndroidManifest.xml`
- **Actions:**
  1. Remove or comment out `<uses-permission android:name="android.permission.BLUETOOTH" />`.
  2. Add `<uses-permission android:name="android.permission.BLUETOOTH_CONNECT" />` (and optionally `BLUETOOTH_SCAN`).
- **Verification:** Build the app (`./gradlew assembleDebug`) and confirm no manifest merge errors.

### Task 2 – Replace Permission Constants in Code
- **Files Modified:** Search for `Manifest.permission.BLUETOOTH` across Kotlin files.
- **Actions:**
  1. Use `search_files("BLUETOOTH", target="content")` to list occurrences.
  2. Patch each file replacing `Manifest.permission.BLUETOOTH` with `Manifest.permission.BLUETOOTH_CONNECT`.
- **Verification:** Compile and run; the SecurityException should no longer reference the old permission.

### Task 3 – Update Permission Request Flow
- **File Modified:** Likely `MainActivity.kt` or a Bluetooth helper class.
- **Actions:**
  1. Replace any usage of `requestPermissions(arrayOf(Manifest.permission.BLUETOOTH))` with `launcher.launch(Manifest.permission.BLUETOOTH_CONNECT)` using `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())`.
  2. Update the callback to retry Bluetooth operations after permission granted.
- **Verification:** Instrumented test that denies and then grants the permission, asserting no crash.

### Task 4 – Add/Update Tests
- **Files Modified:** `app/src/test/java/...`
- **Actions:**
  1. Write a unit test that mocks the permission check to return denied initially, then granted after request.
  2. Verify that BluetoothAdapter operations only execute when permission is granted.
- **Verification:** Run `./gradlew testDebugUnitTest` and ensure all tests pass.

## Risks & Mitigations
- **Risk:** Other parts of the code might still reference the old permission string, causing compile errors.
  - *Mitigation:* Perform a global search after patching to confirm no remaining references.
- **Risk:** Runtime permission flow may not be invoked before first Bluetooth call.
  - *Mitigation:* Ensure the request is triggered during composable initialization or before any adapter usage.

## Deliverables
1. Updated AndroidManifest.xml with `BLUETOOTH_CONNECT`.
2. Patched Kotlin files using the new constant.
3. Revised permission request logic.
4. Unit tests covering permission handling.
