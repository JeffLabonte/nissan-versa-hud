# 📜 AI Project Specification: VersaHUD OBDII Integration (V2)

**Project Goal:** To build a high-standard, open-source Android application that displays real-time vehicle telemetry data (specifically Speed) from an OBD-II interface connected via Bluetooth. The system must provide robust trip tracking, comprehensive summaries, and maintain best practices in software architecture.

**Target Location for Specs:** `/home/jflabonte/AndroidStudioProjects/versahud/ARCHITECTURE.md` (This file will serve as the single source of truth.)
**Architectural Principles:** DRY, Clean Code, Clean Architecture, KISS (Keep It Simple, Stupid).
**Testing Standard:** Mandatory Unit Tests and Integration Tests for all new features to prevent regression.

---

## 🚗 I. Core Functional Requirements

### A. Real-Time Data Streaming & Display
1.  **Primary Metric:** Speed must be displayed in **Kilometers per Hour (KM/H)**.
2.  **Source:** OBD-II data received via a Bluetooth connection to the vehicle diagnostic device.
3.  **Latency Measurement:** The application *must* calculate and display the round-trip latency (time elapsed between sending an OBD request and receiving the corresponding response) in milliseconds (ms). This must be visible on the main screen.

### B. Trip Management & State Machine
1.  **Trip Start/Stop:** A clear mechanism to start a "Trip" recording session and end it.
2.  **Screen Locking:** During an active trip, the Android device **must lock the screen** (preventing user interaction) to ensure data capture is uninterrupted. The screen must automatically unlock immediately upon successfully ending the recorded trip.
3.  **Bluetooth Persistence & Connection Management:**
    *   The application *must* remember the MAC address/identifier of the last connected Bluetooth OBD device.
    *   Upon startup, it must attempt to **automatically reconnect (snatch)** this stored connection as quickly as possible. This requires persistent storage for the device ID.

### C. Trip Summary Generation (Post-Trip)
After a trip is successfully ended and data logging stops, the user must be presented with a comprehensive summary screen containing the following calculated metrics:
1.  **Total Distance Traveled:** Total distance in **Kilometers (KM)**.
2.  **Fuel Consumption:** Estimated fuel used for the trip (e.g., in Liters - L). *Assumption: This will require an input/lookup method or a derived formula based on tank capacity.*
3.  **Trip Duration:** Total time elapsed during the recorded trip (format: HH:MM:SS).
4.  **Coolant Temperature Statistics:** Calculated average, minimum ($\text{T}_{\min}$), and maximum ($\text{T}_{\max}$) engine coolant temperature recorded throughout the trip (°C).

---

## 🛠️ II. Technical Implementation Details & Constraints

### A. Data Handling and Modeling
*   **Data Model Update:** The `VehicleData` model must be expanded to store not only current readings (speed, RPM, etc.) but also time-series data required for the trip summary calculation (e.g., timestamped speed, coolant temp, fuel level).
*   **State Management:** All OBD communication and state management should be encapsulated within a single, reliable repository layer (`ObdRepositoryImpl.kt`).

### B. Architecture & Coding Standards
1.  **Clean Architecture/Modularization:** Strict separation of concerns must be maintained:
    *   **Presentation Layer (View/ViewModel):** Handles UI state, user input, and calls Use Cases. Should not contain business logic.
    *   **Domain Layer (UseCases/Entities):** Contains the core business rules (e.g., calculating summary statistics from raw data, managing the trip lifecycle). This is where most new logic will reside.
    *   **Data Layer (Repositories/DAOs):** Handles external communication (Bluetooth I/O, Database persistence) and mapping raw data into domain entities.
2.  **Design Patterns:** Adhere to Single Responsibility Principle (SRP), Open/Closed Principle (OCP).
3.  **Code Quality:** All code must be Kotlin idiomatic and follow Android best practices for readability and maintainability.

### C. Testing Strategy (Mandatory)
*   **Unit Tests (`*.kt` in `test/java/...`):** Focus on the business logic in the Domain layer (Use Cases). Test calculations (e.g., summary stats, latency calculation) with mocked dependencies. *Must pass.*
*   **Integration Tests:** Simulate the full flow: Bluetooth connection $\rightarrow$ Data reception $\rightarrow$ Trip State Management $\rightarrow$ Summary generation. Use mock services or controlled test environments to simulate physical hardware interaction. *Must pass.*

---

## 🚀 III. Implementation Roadmap (Phased Approach)

This project must be completed iteratively to ensure continuous testing and validation:

1.  **Phase 0: Setup & Foundation**
    *   (Already partially done, but needs review/update): Ensure the Bluetooth connectivity abstraction is robust and persists the last known device MAC address using `SharedPreferences` or a local database DAO update.
2.  **Phase 1: Core Telemetry (Speed + Latency)**
    *   Implement the mechanism to capture timestamped readings for **Speed (KM/H)** and calculate/display the round-trip **Latency**.
3.  **Phase 2: Trip Lifecycle Management & Screen Lock**
    *   Integrate the Start/Stop trip functionality into `TripManagerUseCase`.
    *   Implement the Android mechanism to lock the screen when a trip starts and unlock it upon completion.
4.  **Phase 3: Summary Generation**
    *   Update data collection in Phase 1 & 2 to store all necessary raw metrics (Coolant Temp, Fuel Level, Distance).
    *   Develop the summary calculation logic in `TripManagerUseCase` (Distance, Fuel Used, Duration, Min/Max Coolant).
5.  **Phase 4: Finalization & QA**
    *   Write comprehensive unit and integration tests for all new components.
    *   Review code against architectural principles and clean code standards.

---