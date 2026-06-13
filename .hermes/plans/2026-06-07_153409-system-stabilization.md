# [System Build Stabilization] Implementation Plan

> **For Hermes:** Use subagent-driven-development skill to implement this plan task-by-task.

**Goal:** Restore stable compilation for the Versahud Android project by systematically diagnosing and resolving deep, systemic Kotlin compiler errors that are blocking all feature development (Task 2B/2C). The immediate deliverable is a passing `./gradlew clean assembleDebug`.

**Architecture:** This plan assumes the underlying business logic (state management, data flow) is correct but corrupted by syntax conflicts across multiple files. We will adopt an **Audit-First Refactoring** approach: Diagnose $\rightarrow$ Fix $\rightarrow$ Verify. All fixes must be minimal and restricted to resolving compiler warnings/errors, not adding new features.

**Tech Stack:** Kotlin (Idiomatic), Android Gradle Plugin, Coroutines Flow Management.

---

### Task 1: Global Dependency & Build Audit

**Objective:** Identify version conflicts or outdated configurations in the primary build files that are causing the deep structural errors across all modules and prevent compilation entirely.

**Files:**
- Modify: `build.gradle` (Project Level)
- Modify: `app/build.gradle` (Module Level)
- Test: None initially; verification is a successful compile run.

**Step 1.1: Audit Dependency Versions**
Read the contents of the project's root and module build files to identify declared versions for Kotlin, Coroutines, Lifecycle components, and AndroidX libraries.
*Run:* `read_file("app/build.gradle")` (and project-level equivalents).
*Expected:* A clear list of all major library versions in use.

**Step 1.2: Check Gradle Compatibility**
Check the `gradle-wrapper.properties` file to ensure the installed Gradle version is compatible with the Android Gradle Plugin (AGP) and Kotlin compiler versions declared.
*Run:* `read_file("gradle/wrapper/gradle-wrapper.properties")`.
*Action:* If discrepancies are found, recommend updating these files using the latest stable compatibility matrix.

**Step 1.3: Clean and Verify Build Configuration**
Attempt a simple build check *without* touching feature logic, solely verifying basic compile-time integrity.
*Run:* `terminal(command="gradlew clean assembleDebug", timeout=60)`
*Expected:* Successful execution with no compiler errors (only warnings are acceptable at this stage).

### Task 2: Repository Syntax Refactor and Cleanup

**Objective:** Syntactically rewrite the entire `LiveObdDataRepository.kt` file, removing all redundant declarations and structural conflicts encountered previously, while preserving the logic for both persistence (Task 1) and latency calculation (Task 2A). This task must be atomic to prevent incremental breakage.

**Files:**
- Modify: `app/src/main/java/com/jefflabonte/versa_hud/data/LiveObdDataRepository.kt`

**Step 2.1: Analyze Current State and Determine Clean Structure**
Read the file one last time, focusing only on identifying which declarations are truly necessary versus those causing conflicts (e.g., redundant `private val _rawTelemetryFlow`).
*Run:* `read_file("app/src/main/java/com/jefflabonte/versa_hud/data/LiveObdDataRepository.kt")`

**Step 2.2: Rewrite the File Content**
Based on the analysis, generate a single, complete, and syntactically perfect replacement for `LiveObdDataRepository.kt` that encapsulates all logic correctly within the class scope (as planned in my previous internal thought process).
*Action:* Use `write_file` to replace the entire content of `LiveObdDataRepository.kt`.

**Step 2.3: Verify Local Compilation**
Run the clean build again, focusing solely on the compilation phase for this file.
*Run:* `terminal(command="gradlew :app:compileDebugKotlin", timeout=60)`
*Expected:* Successful completion of `:app:compileDebugKotlin` without fatal syntax errors related to this file.

### Task 3: Component Validation (Smoke Test)

**Objective:** Verify that the foundational components (`LiveObdDataRepository`, `VersahudViewModel`) can now compile and interact correctly, confirming the build block is lifted enough for minimal functionality testing.

**Files:**
- Modify: `MainActivity.kt` (Minimal change to just satisfy compilation if possible).
- Test: Run a targeted test on the ViewModel/Repository interaction that does *not* rely on screen lock or persistence initially—just the core data flow passing through.

**Step 3.1: Minimal Code Integration Check**
Make the smallest possible modification to `MainActivity.kt` (e.g., changing one variable name) and attempt a full build to confirm no further immediate syntax errors exist across the app module.
*Run:* `terminal(command="gradlew clean assembleDebug", timeout=60)`
*Expected:* The entire build succeeds, confirming structural integrity.