# VersaHUD - Copilot Instructions

VersaHUD is an Android/Kotlin application that functions as a Head-Up Display (HUD) for cars. It connects via Bluetooth to OBD-II adapters to display real-time vehicle data (speed, RPM, fuel consumption, etc.).

## Build & Test Commands

**Build the app:**
```bash
./gradlew build
```

**Run debug build:**
```bash
./gradlew assembleDebug
```

**Run tests:**
```bash
./gradlew test                    # Unit tests
./gradlew connectedAndroidTest    # Instrumented tests on device/emulator
```

**Run a single test:**
```bash
./gradlew test --tests ClassName.testMethodName
```

**Check Gradle versions:**
```bash
./gradlew --version
```

**Clean build:**
```bash
./gradlew clean build
```

## Code Formatting & Linting

This project follows **Google Kotlin Style Guide** and **Android Code Style Guidelines**.

### Code Formatting Rules

**Indentation & Spacing:**
- Use **2 spaces** for indentation (not tabs)
- Max line length: **100 characters**
- No trailing whitespace
- Single blank line between class members

**Kotlin Naming Conventions:**
- `ClassName`: PascalCase for classes, interfaces, enums
- `functionName()`: camelCase for functions and local variables
- `CONSTANT_NAME`: UPPER_SNAKE_CASE for object constants only
- `_privateField`: Leading underscore for private mutable properties (e.g., `_uiState`)
- Avoid single-letter variable names except loop counters (`i`, `j`)

**Imports:**
- Organize imports: `android.*` → `androidx.*` → `com.*` → `kotlinx.*` → `java.*` → `kotlin.*`
- No wildcard imports (`import com.example.*`)
- Remove unused imports

**Strings & String Resources:**
- All user-facing strings must be in `strings.xml` (not hardcoded)
- Use `String.format(Locale.US, ...)` for locale-safe formatting
- String literals with `\r\n` or similar use raw strings when possible

**Multiline Statements:**
```kotlin
// ✓ Good
val result = function(
    argument1,
    argument2,
    argument3
)

// ✗ Bad
val result = function(argument1, argument2, argument3)
```

**Function Spacing:**
```kotlin
fun exampleFunction() {
    // opening brace on same line
    val x = 1
    val y = 2
}

// single blank line between functions
fun anotherFunction() {
    // ...
}
```

**Data Class & Object Declaration:**
```kotlin
// ✓ Good: 2-space indentation for properties
data class VersahudUiState(
  val currentDestination: AppDestinations = AppDestinations.CONNECT,
  val isConnected: Boolean = false,
  val currentSpeed: Int? = null
)
```

### Linting Best Practices (Google Android)

**Null Safety:**
- Use nullable types (`String?`) explicitly; prefer non-null defaults
- Use Elvis operator: `value ?: default`
- Avoid `!!` operator (non-null assertion) except in guaranteed-safe contexts

**Collections:**
- Prefer immutable collections (`listOf`, `mapOf`) for read-only data
- Use `mutableListOf` only when mutations are needed
- Use sequences for chained operations on large collections

**Scope Functions:**
```kotlin
// ✓ Prefer `apply` for object configuration
socket?.apply {
    connect()
    inputStream
}

// ✓ Prefer `with` for multiple operations
with(viewModel.state) {
    currentSpeed
    isConnected
}

// Avoid nesting multiple scope functions
```

**Resources & Cleanup:**
```kotlin
// ✓ Good: Resource cleanup
try {
    socket?.connect()
} catch (e: IOException) {
    close()
    Result.failure(e)
} finally {
    socket?.close()
}
```

**Extension Functions:**
- Document with KDoc comments when non-obvious
- Place in separate `*Extensions.kt` file if used across multiple files

**Coroutine Safety:**
- Always launch coroutines in `viewModelScope` (not `GlobalScope`)
- Specify dispatcher explicitly: `withContext(Dispatchers.IO)` or `Dispatchers.Main`
- Use `try-catch` around suspend functions

**Logging:**
```kotlin
// Use Android Log, not System.out.println
Log.d("TAG", "Debug message")       // Debug
Log.i("TAG", "Info message")        // Info
Log.w("TAG", "Warning message")     // Warning
Log.e("TAG", "Error message", e)    // Error with exception
```

**Comments:**
- Prefer self-documenting code over comments
- Use KDoc (`/** */`) for public APIs and complex logic
- Avoid obvious comments (`i++ // increment i`)
- Reference bug/issue IDs in comments when applicable

**Performance:**
- Avoid creating objects in loops or frequent callbacks
- Use `@SuppressLint("MissingPermission")` only when permissions are guaranteed
- Don't perform heavy I/O on main thread; use coroutines

**Testing:**
- Test file names: `ClassName + "Test"` (e.g., `ObdManagerTest.kt`)
- Place in `src/test/java/` (unit tests) or `src/androidTest/java/` (instrumented)
- Use descriptive test names: `testShouldReturnSpeedWhenCommandSucceeds()`

### Setting Up Code Quality Tools

**For IDE Integration (Android Studio/IntelliJ):**
1. EditorConfig is already configured (`.editorconfig`)
2. Open `Preferences/Settings` → `Editor` → `Code Style` → `Kotlin`
3. Enable "Optimize imports" and "Reformat code" on save
4. Code style automatically inherits from `.editorconfig`

**Recommended Gradle Plugins (Optional - to add if needed):**

Add to `app/build.gradle.kts` to enable linting:
```kotlin
plugins {
    id("io.gitlab.arturbosch.detekt") version "1.23.6"
}

detekt {
    config.setFrom("detekt-config.yml")
    buildUponDefaultConfig = true
    allRules = false
}

tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
    reports {
        html.required.set(true)
        txt.required.set(false)
    }
}
```

**Run Detekt (if added):**
```bash
./gradlew detekt              # Full analysis
./gradlew detektBaseline      # Generate baseline for incremental checks
```

**Format Code with IDE Built-in Tools:**
```bash
# In Android Studio: Code → Reformat Code (Ctrl+Alt+L / Cmd+Option+L)
# Or enable "Reformat Code on Save" in Editor settings
```

**Manual Format Check Script (optional):**
```bash
# Use Kotlin's built-in formatter via IDE or IDE-agnostic tools
# Recommended: Use Android Studio built-in formatter with EditorConfig
```

## Project Structure

```
.
├── .editorconfig             # Code style rules (Google Android style)
├── .github/
│   └── copilot-instructions.md
├── app/src/main/java/com/jefflabonte/versa_hud/
│   ├── MainActivity.kt           # UI entry point (Jetpack Compose)
│   ├── VersahudViewModel.kt      # State management & business logic (MVVM pattern)
│   ├── ObdManager.kt             # Bluetooth/OBD-II communication driver
│   ├── SettingsRepository.kt     # DataStore-based settings persistence
│   └── ui/theme/                 # Material3 theme definitions
├── docs/                     # Architecture and development guides
└── gradle/                   # Gradle wrapper and configuration
```

## Architecture & Key Patterns

### MVVM Pattern
VersaHUD follows **Model-View-ViewModel** architecture:
- **View** (`MainActivity.kt`): Jetpack Compose UI layer that renders state
- **ViewModel** (`VersahudViewModel.kt`): Manages `VersahudUiState` and handles user interactions; survives configuration changes (phone rotation)
- **Model** (`ObdManager.kt`, `SettingsRepository.kt`): Hardware/storage abstraction layers

### State Management
- Uses **Kotlin Flow** (specifically `MutableStateFlow` + `StateFlow`)
- All UI state flows through `VersahudUiState` data class
- Updates are immutable copies: `_uiState.update { it.copy(field = newValue) }`
- View observes via `collectAsStateWithLifecycle()` for lifecycle-aware collection

### Core Logic Loop
`VersahudViewModel.startCoreLogicLoop()` runs a continuous 1-second polling loop that:
1. Queries OBD adapter for speed, RPM, fuel rate
2. Calculates trip metrics (distance, fuel consumed)
3. Detects car state transitions (on/off)
4. Updates UI state reactively

### Async Operations
- Uses **Kotlin Coroutines** (`viewModelScope.launch`, `suspend` functions)
- Heavy I/O (Bluetooth, DataStore) runs on `Dispatchers.IO`
- No callbacks; everything flows through StateFlow

### Persistence
- **DataStore** (androidx.datastore.preferences) replaces deprecated SharedPreferences
- Non-blocking, asynchronous; returns `Flow<T>` instead of direct values
- Used to store last connected device address for auto-reconnect

## Key Conventions

### Bluetooth/OBD-II Protocol
- Uses **SPP (Serial Port Profile)** UUID: `00001101-0000-1000-8000-00805F9B34FB`
- OBD-II commands are AT commands (e.g., `ATZ` reset, `010D` speed, `010C` RPM, `015E` fuel rate)
- Response parsing relies on hex string manipulation; responses end with `>` character
- See `docs/obd_communication.md` for OBD command reference

### UI Patterns
- **Screen rotation**: UI rotated 90° via `graphicsLayer(rotationZ = 90f)` to display in portrait mode on rotated device
- **Navigation**: Uses `AppDestinations` enum with `NavigationSuiteScaffold` for adaptive nav (rail on tablet, bottom bar on phone)
- **Screen brightness**: Controlled programmatically based on car state and UI destination
- **Auto-dormant**: App enters low-power "DORMANT" screen after 2 minutes of car being off

### Dependency Injection
- ViewModel dependencies (ObdManager, SettingsRepository, BluetoothAdapter) injected via constructor
- View-level objects created in MainActivity's Compose scope and passed to ViewModel factory

### Data Classes
- Use immutable `data class` with `copy()` for state updates
- Trip data (`TripData`): nullable fields for optional sensor data (some OBD adapters don't support all queries)

## Tech Stack

- **Language**: Kotlin (Java 11+)
- **Min SDK**: 23 | **Target SDK**: 36 | **Compile SDK**: 37
- **UI Framework**: Jetpack Compose + Material3
- **Async**: Kotlin Coroutines
- **State Management**: Flow/StateFlow
- **Persistence**: DataStore Preferences
- **Gradle**: 9.3.1+
- **Testing**: JUnit, Espresso, Compose UI testing framework

## Documentation References

For deeper context, see:
- `docs/architecture.md` - MVVM & state flow patterns with Python developer analogies
- `docs/obd_communication.md` - OBD-II command reference and Bluetooth protocol details
- `docs/persistence.md` - DataStore usage patterns
- `docs/ui_concepts.md` - Jetpack Compose patterns specific to this app

## Common Tasks

**Add a new OBD query:**
1. Add suspend function in `ObdManager` (e.g., `suspend fun getEngineTemp()`)
2. Add parse function to decode hex response
3. Query in `VersahudViewModel.startCoreLogicLoop()`
4. Add field to `VersahudUiState` and display in appropriate screen

**Add a new settings preference:**
1. Define `preferencesKey` in `SettingsRepository`
2. Create `Flow<T>` property and `suspend` setter
3. Inject SettingsRepository into ViewModel and read via `.first()`

**Modify UI state transitions:**
1. Edit relevant conditions in `startCoreLogicLoop()` or user action handlers
2. Update `_uiState` via `.update { it.copy(...) }`
3. Ensure screens listen to the changed state field via `collectAsStateWithLifecycle()`

## Code Quality Checklist

Before committing code, verify:

- [ ] **Formatting**: Code matches `.editorconfig` rules (2-space indent, max 100 char lines)
- [ ] **Naming**: Follow Google conventions (PascalCase for classes, camelCase for functions)
- [ ] **Imports**: Organized and no wildcards or unused imports
- [ ] **Null Safety**: Use `?` notation explicitly; avoid `!!` operator
- [ ] **Coroutines**: All async work in `viewModelScope`, with explicit `Dispatchers`
- [ ] **Resources**: No hardcoded strings; use localized resources
- [ ] **Comments**: KDoc for public APIs; self-documenting code otherwise
- [ ] **Performance**: No heavy I/O on main thread; no objects created in loops
- [ ] **Tests**: Added/updated tests for new functionality
- [ ] **Build**: `./gradlew build` passes without warnings

### Pre-Commit Verification
```bash
# Before pushing, run:
./gradlew clean build test        # Full build + unit tests
./gradlew connectedAndroidTest    # Instrumented tests (if device available)
```
