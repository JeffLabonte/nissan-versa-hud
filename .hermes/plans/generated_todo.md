# VersaHUD Implementation TODOs

## Feature Checklist (from SPECS.md)

1. **OBDII Data Acquisition & Display**
   - Speed in KM/H
   - Current Engine Coolant Temperature (`T`)
   - Latency Monitoring
2. **Trip State Management & UX Flow**
   - Idle/Searching state
   - Active Trip (Tracking) with screen lock prevention
   - Post‑Trip Summary triggered on trip end or connection loss >1 min
3. **Post‑Trip Summary Report Generation**
   - Total Distance Traveled (km)
   - Fuel Consumption (L)
   - Trip Duration (HH:MM:SS)
   - Engine Coolant Temperature Profile (avg, min, max)
4. **Connection Persistence & Reliability**
   - Persist last connected Bluetooth OBDII device
   - Auto‑reconnect on startup

## Missing Implementations
- Latency monitoring logic in `LiveObdDataRepository` and exposed via ViewModel.
- Trip state machine (enum, transitions) and screen lock handling.
- Persistence of last device MAC in `SettingsRepository`.
- Post‑trip summary calculations and exposure to UI.
- UI updates to display new metrics on `InfoScreen`.
- Comprehensive unit tests for the above logic.

---
