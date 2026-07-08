# Versahud OBD-II Data Flow Architecture Documentation

## 🚀 Overview
This document outlines the robust, reactive architecture for integrating real-time vehicle data from an OBD-II adapter into the main application state machine. The core principle is to separate physical I/O (data acquisition) from business logic (state calculation). This structure ensures maximum resilience against real-world networking issues and resource leaks.

## 🛠️ Architecture Diagram Components
The system follows a unidirectional, reactive pipeline:
`OBD Adapter $\rightarrow$ ObdManager (Data Stream) $\rightarrow$ VersahudViewModel (State Logic) $\rightarrow$ UI (Display)`

### A. `ObdManager` (The Data Source / I/O Layer)
*   **Role:** Manages the physical connection to the OBD-II socket and performs all Bluetooth/serial communications. Its sole responsibility is *data acquisition*.
*   **Output Mechanism:** It exposes a Kotlin `StateFlow<ObdMetrics?>`. This flow serves as the single, canonical stream of raw data that all other components must consume.
*   **Key Functionality:**
    *   **`startDataMonitoring()`:** Launches a persistent, cancellable coroutine job (`pollingJob`) on an `IO` dispatcher to poll metrics at regular intervals (e.g., every 2000ms).
    *   **Resource Safety (CRITICAL):** It must guarantee that when the application disconnects, the `pollingJob` is canceled (`job?.cancel()`) *before* the socket is closed (`socket.close()`). This prevents race conditions and resource leaks.

### B. `VersahudViewModel` (The Brain / Business Logic Layer)
*   **Role:** Consumes the raw stream from `ObdManager`. It applies all business rules, calculates derived metrics, and determines the final UI state. **It never touches hardware.**
*   **Mechanism:** Uses Kotlin Flow's reactive collector (`obdManager.metricsFlow.collectLatest {}`). This makes the ViewModel *reactive*, meaning it automatically updates whenever a new value is emitted by the flow.
*   **Central Logic: `calculateState(metrics: ObdMetrics, now: Long)`** - This function contains all state transition rules and integrity checks (see below).

## 🛡️ Mandatory Safety Guardrails (The Anti-Failure Logic)

These three guards are non-negotiable for a production-grade system:

### 1. Data Freshness Check (Staleness Policy)
*   **Goal:** Prevents displaying metrics that are too old, even if the connection is technically "up."
*   **Rule:** If `(Current Time - Metrics Timestamp) > ${STALE_TIMEOUT_MS}` (Recommended: **5000ms**), immediately set the UI state flag to **STALE**. Calculation stops.

### 2. Accumulation Integrity Check (Gap Detection)
*   **Goal:** Prevents catastrophic overestimation of cumulative metrics (like distance or fuel remaining) during long pauses or signal loss.
*   **Rule:** If `(Current Time - Last Calculation Time) > ${MAX_ACCUMULATION_GAP_MS}` (Recommended: **15000ms**), skip all accumulation calculations for this cycle. The previous totals are preserved and flagged as potentially inaccurate due to interruption, but the application must *not* crash or over-calculate.

### 3. Trip Finalization
*   **Goal:** Ensuring the end-of-trip metrics are permanent and final.
*   **Trigger:** When the vehicle transitions from `Speed > 0` to `Speed = 0`.
*   **Action:** The ViewModel must capture and store the accumulated totals at this precise moment, locking them into a "finalized" state field so subsequent cycles do not overwrite it.

## ✨ Best Practices & Pitfalls
*   **Decoupling:** Always use `StateFlow` for inter-component communication to ensure immutability and predictable updates.
*   **Concurrency:** Use Kotlin Coroutines with appropriate dispatchers (`IO`, `Default`) and always manage the lifecycle of background jobs (`scope.cancel()`).
*   **Test Coverage Mandate:** All features must be covered by 100% unit and integration tests. Test mocks for `ObdManager`'s flow output to validate state transitions under stale/interrupted conditions.

## 📚 Technical Constants Reference
| Constant | Value | Purpose |
| :--- | :--- | :--- |
| **STALE\_TIMEOUT\_MS** | 5000L | Time threshold for marking raw metrics as outdated. |
| **MAX\_ACCUMULATION\_GAP\_MS** | 15000L | Time gap limit before trip accumulation calculations are paused/disabled. |