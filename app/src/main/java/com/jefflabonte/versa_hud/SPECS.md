# 📜 Versahud AI Development Specification (Merged V2)

This document merges the core project specifications from **ARCHITECTURE.md** and **ARCHITECTURE_SPEC.md**, consolidating all functional, architectural, and quality mandates into a single source of truth for the VersaHUD application.

---

## 📌 Project Overview & Goal

> Build a robust, production‑grade Android application that displays real‑time vehicle telemetry data via Bluetooth OBDII while adhering to industry best practices. The app must provide real‑time speed and latency metrics, trip tracking with screen lock management, comprehensive post‑trip summaries, and persistent connection handling.

---

## 📈 Core Feature Specifications

### 1. OBDII Data Acquisition & Display
- **Speed** in *Kilometers per Hour (KM/H)* – convert from raw sensor units if necessary.
- **Current Engine Coolant Temperature (`T`)** and other relevant metrics such as RPM, fuel level, etc.
- **Latency Monitoring** – calculate end‑to‑end latency between sending an OBD request and receiving the response; display prominently on the main screen in milliseconds (ms).

### 2. Trip State Management & UX Flow
| State | Description |
|-------|-------------|
| **Idle/Searching** | Shows connectivity status, allows manual connection setup, displays cached data. |
| **Active Trip (Tracking)** | Screen lock is prevented (`FLAG_KEEP_SCREEN_ON`). All metrics are streamed; latency monitoring active. |
| **Post‑Trip Summary** | Triggered when the trip ends or connection lost >1 min. Shows a detailed summary screen.

### 3. Post‑Trip Summary Report Generation
Upon entering the summary state, display:
- **Total Distance Traveled (km)**
- **Fuel Consumption (L)** – derived from fuel level changes or tank capacity assumptions.
- **Trip Duration** – formatted as HH:MM:SS.
- **Engine Coolant Temperature Profile** – average, min, max temperatures.

### 4. Connection Persistence & Reliability
- Persist the last connected Bluetooth OBDII device (MAC/address) using `SharedPreferences` or a local database.
- On startup, automatically reconnect to this remembered device (“snatch” the connection as quickly as possible).

---

## 🏗️ Architectural Principles & Development Mandates
1. **Clean Architecture** – strict separation: *Presentation* (View/ViewModel), *Domain* (UseCases/Entities), *Data* (Repositories, DAOs). No business logic in UI.
2. **SOLID Principles** – SRP, OCP, LSP, ISP, DIP.
3. **DRY** – extract repeated calculations and formatters into utilities (`InfoFormatter`, `Utils`).
4. **KISS** – keep implementations simple; avoid over‑engineering unless required for correctness or performance.
5. **TDD/Testing** – 100 % test coverage mandatory: unit tests for business logic, integration tests simulating the full flow.
6. **Code Standards** – Kotlin idiomatic code, Coroutines/Flow for async streams, StateFlow/SharedFlow for state.

---

## 📋 Implementation Roadmap (Phased Approach)
1. **Phase 0: Setup & Foundation** – Robust Bluetooth abstraction and persistence of last device MAC.
2. **Phase 1: Core Telemetry** – Speed capture + latency calculation.
3. **Phase 2: Trip Lifecycle & Screen Lock** – Start/Stop trip, lock screen during active trip, unlock on completion.
4. **Phase 3: Summary Generation** – Store time‑series data; compute distance, fuel usage, duration, coolant stats.
5. **Phase 4: Finalization & QA** – Write comprehensive tests, review code for compliance with principles.

---

## 🔧 Development Workflow
Follow the `android-versahud-feature-workflow` skill strictly:
- Review/Update model (`VersahudUiState.kt`).
- Implement/Modify business logic in `VersahudViewModel.kt`.
- Patch UI composables (`InfoScreen.kt`).
- Create/update unit & integration tests.
- Run `./gradlew test` until all checks pass with no warnings or failures.

---

## 📚 Additional Notes
- All new code should reside under `/home/jflabonte/AndroidStudioProjects/versahud` and follow the existing package structure.
- The specification is a living document; updates must be reflected in `SPECS.md`.
