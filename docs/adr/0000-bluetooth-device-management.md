# 0000 – Bluetooth Device Management Feature
## Title
Bluetooth Device Management – UI & Persistence

## Context
The Open Car HUD Android app currently lacks a dedicated interface for managing paired Bluetooth devices. Users need to know when a device was last connected, the status of its data collection, and must manually forget or reconnect devices.

## Decision
Implement a lightweight persistence layer using **SharedPreferences** (JSON stored as a string) to keep a list of known devices with their address, name, last connection timestamp, and last status. The UI will be added under `BluetoothDevicesScreen.kt` and integrated via the existing navigation graph.

### Rationale
* **Simplicity** – SharedPreferences is already used in the project for settings; no schema migrations are required.
* **Performance** – Small amounts of data (device list) fit comfortably in prefs without impacting startup time.
* **Future‑proofing** – Should the feature grow, it can be migrated to Room with minimal refactor.

## Alternatives Considered
| Alternative | Pros | Cons |
|-------------|------|------|
| **Room database** | Strong typing, query capabilities | Adds dependency on Room, migration complexity, overkill for small list |
| **Local file (JSON)** | Explicit file control | Requires manual read/write, no easy observers |
| **ContentProvider** | System‑wide sharing | Overly complex for internal use |

## Consequences
* A new data class `BluetoothDeviceInfo` will be introduced.
* New repository `BluetoothDeviceRepository` with CRUD methods.
* ViewModel and UI screens to consume the repository.
* Device management is limited to bonded devices. The app does not perform
  Bluetooth discovery or scanning.
* Android 12+ requests only `BLUETOOTH_CONNECT` at runtime. On API <31,
  `BLUETOOTH` and `BLUETOOTH_ADMIN` are supplied by the manifest and no
  runtime location permission is requested.

## Implementation Plan
Refer to the *Test‑First & ADR Documentation Plan* for test‑first development steps. Once tests pass, implement the repository and UI components accordingly.

---
