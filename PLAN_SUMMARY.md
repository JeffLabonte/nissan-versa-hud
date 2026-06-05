# Project Improvement Plan: Rhia OBD-II Integration Refinement

## Status Assessment
The core functionality for reading and displaying Coolant Temperature has been successfully implemented in logic (Steps 1-3 of the previous cycle), and unit tests have validated the data transformation pipeline. The system currently relies heavily on manual state transitions, which is fragile. Warnings also indicate underlying dependency/SDK version mismatches that must be addressed to ensure long-term stability.

## Improvement Strategy: Structured, Testable Phases
We will tackle this in three phases, strictly adhering to the 'Plan $\rightarrow$ Implement $\rightarrow$ Test' cycle for each step.

### 🎯 Phase 1: Code Robustness & State Machine Refinement (Highest Priority)
*   **Goal:** Make the application resilient to transient hardware and connectivity failures.
*   **Focus Areas:** `ObdManager` and `VersahudViewModel`.
*   **Tasks:**
    1.  Refactor `ObdManager.kt`: Ensure the Bluetooth socket is deterministically closed in all exit paths (`close()` must be called reliably).
    2.  Enhance State Machine: Update `startCoreLogicLoop()` to manage an explicit **`Offline` state**. When connectivity drops mid-trip, the ViewModel must transition from `DASHBOARD` $\rightarrow$ `OFFLINE`, preserving data but signaling a connection failure rather than silently jumping to `SUMMARY`.
    3.  Improve Parsing Fallbacks: In all parsing functions (`ObdParser.*`), ensure that if multiple consecutive reads fail (e.g., 3 times), the error is escalated and flagged in the ViewModel, preventing continuous display of "Error" or "--".

### 🏗️ Phase 2: Build Stability & Dependency Hardening (Addressing Warnings)
*   **Goal:** Eliminate warnings related to Gradle compatibility and Java reflection access.
*   **Focus Areas:** `build.gradle.kts` files (root and app).
*   **Tasks:**
    1.  Investigate the *Illegal Reflective Access Warning*: This usually means an outdated library or a need to explicitly declare runtime permissions/SDK versions in the build file. I will check the current SDK versions used vs. modern standards.
    2.  Address Gradle Deprecation Warnings: Run the full `--warning-mode all` and apply the necessary version bumps or configuration changes recommended by Gradle documentation.

### 🚀 Phase 3: Feature Completion & Validation (Next Feature)
*   **Goal:** Complete the core sensor suite required for a full diagnostic HUD.
*   **Focus Areas:** New AT codes, `ObdManager`, `ObdParser`, and UI update.
*   **Tasks (Example): Oil Pressure:**
    1.  Research/Identify: Get the AT code (`01XX`) and parsing formula for Oil Pressure.
    2.  Implement: Repeat Step 1-3 from Phase 1, focusing on the new metric.

---
This plan provides a clear, sequenced roadmap to reach a stable, high-quality product that meets all your specified engineering standards. I recommend starting with **Phase 1**, as improving state handling will make us more robust before we tackle external dependency versioning in Phase 2.