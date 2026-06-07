# 🛠️ Versahud AI Development Specification (V2.0)

## Overview and Goal
This document serves as the single source of truth for developing and maintaining the Versahud Heads-Up Display application at `/home/jflabonte/AndroidStudioProjects/versahud`. The goal is to build a robust, production-grade open-source application that displays real-time vehicle data acquired via Bluetooth OBDII interface while adhering to the highest industry standards.

Any code written or changed must pass through the mandated development workflow and satisfy all criteria listed below. Future work should treat this specification as Law.

---

## 🧠 Architecture & Quality Mandates
All development efforts **MUST** adhere to these principles:

1.  **Clean Architecture:** Strictly separate concerns into Model (Data/State), ViewModel (Business Logic), and View (UI/Composable). Data acquisition (OBDII handling) must be abstracted into a dedicated `DataSource` or repository layer, minimizing logic bleed into the ViewModel.
2.  **SOLID Principles:** Adhere to Single Responsibility, Open/Closed, Liskov Substitution, Interface Segregation, and Dependency Inversion principles rigorously.
3.  **DRY (Don't Repeat Yourself):** Identify and extract any repeating calculations, formatters, or logic into reusable utility classes (`Utils`, `Formatters`).
4.  **KISS (Keep It Simple, Stupid):** Prefer the simplest possible implementation that meets requirements. Avoid over-engineering solutions; complexity should only be introduced when necessary for correctness or performance optimization.
5.  **TDD/Testing:** **100% Test Coverage is MANDATORY.** No feature can be considered 'done' without corresponding passing Unit Tests (for logic/model) and Integration Tests (for data flow between layers). The process must follow the `android-versahud-feature-workflow` skill mandates.
6.  **Code Standards:** Follow Kotlin best practices, utilizing Coroutines/Flow for asynchronous stream processing and StateFlow/SharedFlow for state management.

## 🛰️ Core Feature Specifications (Functionality)

### 1. OBDII Data Acquisition & Display
*   **Source:** Bluetooth OBDII connection.
*   **Metrics to Display:**
    *   Speed in **KM/H**. (Must include robust unit conversion logic).
    *   Current Engine Coolant Temperature (`T`).
    *   Vehicle Speed Signal, Fuel Level, etc., as required by the connected device standard.
*   **Latency Monitoring:** The application must calculate and display the end-to-end latency between receiving a data packet from the OBDII adapter and updating the UI state. This should be displayed prominently to inform the user about connection health.

### 2. Trip State Management & UX Flow
The application lifecycle is defined by its trip state:

*   **[A] Idle/Searching:** The primary view shows connectivity status, allows manual connection setup, and displays cached/last-known data.
*   **[B] Active Trip (Tracking):**
    *   **Screen Lock Management:** When the OBDII stream is active, the application **MUST** trigger a mechanism to prevent the device screen from being locked by the OS (e.g., setting `FLAG_KEEP_SCREEN_ON`).
    *   **State:** All relevant metrics are streamed and updated in real-time. Latency monitoring is active.
*   **[C] Post-Trip Summary:** Triggered when the OBDII connection is deliberately terminated or lost for an extended period (e.g., 1 minute).

### 3. Post-Trip Summary Report Generation
Upon entering the summary state, a dedicated report screen must appear containing the following calculated metrics:

*   **Total Distance:** Sum of all measured distance units during the trip (Reported in **Kilometers**).
*   **Fuel Consumption:** Total fuel used for the trip (Requires tracking differential volume/rate; reported with unit clarity).
*   **Trip Duration:** Total elapsed time from start to end.
*   **Engine Coolant Temperature Profile:** Calculate and display:
    *   Average temperature (°C or °F, user preference).
    *   Minimum temperature encountered during the trip.
    *   Maximum temperature encountered during the trip.

### 4. Connection Persistence & Reliability
*   **Device Remembering (Crucial):** The application **MUST** persist and remember the MAC address and/or name of the last successfully connected OBDII Bluetooth device using `SharedPreferences` or a persistent local database.
*   **Connection Logic:** On startup, the app must prioritize automatically attempting to connect to this remembered device ("Snatch the connection ASAP").

---

## 🏗️ Development Workflow (How to Implement This)
Any developer working on this project should strictly follow the procedures outlined in the `android-versahud-feature-workflow` skill. This ensures state consistency, test coverage, and modularity across all new features.

**Mandatory Steps:**
1.  Review/Update `VersahudUiState.kt` (Model).
2.  Implement/Modify Logic in `VersahudViewModel.kt` (Business Layer).
3.  Patch the UI Composable (`InfoScreen.kt`) (Presentation Layer).
4.  Create/Update Tests: Write comprehensive Unit and Integration tests that validate every calculation, state transition, and data path defined above.
5.  Execute `./gradlew app:test` until all checks pass **without warning or failure**.

---
*This specification is living document and will be updated as the project matures.*