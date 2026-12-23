# Open Car HUD Copilot Instructions

Open Car HUD is a single-module Android application written in Kotlin. It connects to
OBD-II adapters over Bluetooth SPP and displays live vehicle metrics and trip
information using Jetpack Compose.

## Build, test, and lint

The project uses the Gradle wrapper and Kotlin DSL:

```bash
./gradlew build
./gradlew assembleDebug
./gradlew test
./gradlew lint
./gradlew jacocoTestReport
```

Run instrumented and Compose UI tests with a connected emulator or device:

```bash
./gradlew connectedDebugAndroidTest
```

Run one JVM test class or method with the debug unit-test task:

```bash
./gradlew :app:testDebugUnitTest \
  --tests 'com.jefflabonte.versa_hud.domain.usecase.CalculateTripStatsUseCaseTest'

./gradlew :app:testDebugUnitTest \
  --tests 'com.jefflabonte.versa_hud.domain.usecase.CalculateTripStatsUseCaseTest.testMethodName'
```

Unit tests are under `app/src/test`; instrumented tests are under
`app/src/androidTest`. The project uses JUnit 5, MockK, Turbine, and coroutine
test support. JaCoCo is configured by the `jacocoTestReport` task. Android lint
is available through `lint`; Detekt and ktlint are not configured.

Formatting is governed by `.editorconfig`: Kotlin and Kotlin DSL files use
2-space indentation, a 100-character limit, trailing-whitespace removal, final
newlines, and the repository's configured import layout.

## Architecture

The application follows a layered MVVM design:

- `MainActivity` hosts the Compose UI, navigation, lifecycle-aware state
  collection, and Hilt-provided dependencies.
- `VersahudViewModel` owns UI state and coordinates connection, monitoring,
  settings, trip calculations, and trip persistence. Expose UI state as a
  read-only `StateFlow` and update immutable state with `copy`.
- `domain` contains models, repository interfaces, Bluetooth device abstractions,
  formatters, and use cases. Keep trip calculations in domain use cases rather
  than in Compose code or repository implementations.
- `data` contains Android/Bluetooth implementations, OBD parsing, socket
  abstractions, DataStore settings persistence, and Room trip persistence.
- `di` contains Hilt modules. ViewModels use Hilt injection (`@HiltViewModel`);
  do not recreate the old pattern of constructing dependencies in a Compose
  scope or custom ViewModel factory.

Live metrics are polled by `BluetoothObdRepository.startMonitoring(intervalMs)`,
which defaults to 2000 ms. `VersahudViewModel.startCoreLogicFlow()` consumes
the repository flow, applies stale-data handling, updates the UI state, and
coordinates trip transitions. The implemented stale-data timeout is 5000 ms.

Trip calculations are centralised in `CalculateTripStatsUseCase`. Engine-on
transition detection uses RPM greater than 400, and accumulation skips samples
with gaps greater than 15000 ms. Trip finalisation and persistence must remain
guarded against duplicate or empty trips.

Settings are persisted with Preferences DataStore. Trip history is persisted
with Room. Keep both behind their domain repository interfaces.

## Repository-specific conventions

### Bluetooth and OBD

- Use the Bluetooth SPP UUID
  `00001101-0000-1000-8000-00805F9B34FB`.
- OBD communication and response decoding are implemented by
  `BluetoothObdRepository` and `ObdParser`; do not add protocol logic to the
  UI layer.
- OBD responses are prompt-terminated and require hex parsing. Preserve the
  existing command/response normalisation and parser behaviour when adding PIDs.
- Blocking socket work runs on the IO dispatcher.
- Stopping monitoring cancels polling but does not close the socket. Closing a
  connection cancels polling before closing the socket.

### State and asynchronous work

- Keep UI-facing state in `VersahudUiState` and expose it through
  `collectAsStateWithLifecycle()` in Compose.
- Use `viewModelScope` for ViewModel coroutines and preserve structured
  cancellation.
- Keep hardware and persistence access out of Composables; use repositories and
  use cases.
- Keep user-visible strings in Android string resources.

### Permissions and device discovery

- Permission requests belong in the Activity layer. On Android 12 and newer,
  request `BLUETOOTH_CONNECT`. On older Android versions, the legacy
  `BLUETOOTH` and `BLUETOOTH_ADMIN` manifest permissions are sufficient; do not
  request runtime location permission.
- Device discovery is intentionally limited to already-paired devices:
  `AndroidBluetoothDeviceSource` reads bonded devices and connects to them; it
  does not scan for new devices.
- Do not enumerate paired devices until the required permissions are granted.
  Report the combined permission result to the ViewModel, which refreshes the
  device list and may reconnect the saved adapter.
- Keep the manifest permissions and runtime-permission checks in sync when
  changing Bluetooth behaviour.

### Navigation and Compose UI

- Navigation is state-driven rather than based on a `NavController` graph.
  `VersahudUiState.currentDestination` selects the screen and `showNav` controls
  adaptive navigation visibility.
- Route user navigation through ViewModel methods. Preserve the dashboard's
  full-screen tap toggle and its automatic navigation hide after three seconds.
- Keep screen-specific UI in the existing `ui` packages and keep connection,
  trip, and settings decisions in the ViewModel.
- Add new user-facing text to `res/values/strings.xml` rather than adding more
  hard-coded labels or accessibility descriptions.

### Connection lifecycle and reconnect behaviour

- `BluetoothObdRepository` is a singleton with application-scoped monitoring.
  `stopMonitoring()` cancels polling but retains the socket; `close()` cancels
  polling before closing the socket and clears metrics.
- Serialise socket command exchanges with the repository's mutex and keep
  blocking socket operations on the IO dispatcher.
- A manual connection cancels reconnect attempts. Unexpected link loss during an
  active trip finalises and saves that trip, switches the UI to OFFLINE, and
  retries the saved adapter every three seconds until success or cancellation.
- Do not turn every disconnect into an unconditional reconnect loop; preserve
  the distinction between manual disconnects, failed connections, and link loss.

### Freshness and partial failures

- Individual PID failures produce nullable metric fields. Preserve a partial
  metric snapshot instead of failing the entire polling cycle.
- Repository command failures must retain the existing null/empty-response
  handling. Do not replace partial data with fabricated defaults.
- The ViewModel treats a connected link without fresh speed/RPM data as STALE
  after 5000 ms. Preserve this distinction from OFFLINE and CONNECTED.

### Persistence

- Preferences DataStore uses the `settings` store and the
  `last_device_address` key for the saved Bluetooth adapter. Preserve both when
  changing auto-reconnect behaviour.
- Room stores trip history through `RoomTripRepository`. `TripEntity` uses an
  auto-generated integer ID, and entity/domain conversions preserve the
  initialized state of loaded trips.
- The Room database is currently version 1 with schema export disabled. Any
  persisted-shape change must account for existing installations and update the
  database version/migration strategy rather than silently changing columns.
- Never persist an uninitialized trip, an empty trip with both distance and fuel
  consumed at or below zero, or the same trip more than once. Link-loss
  finalisation must set the end time and engine-off state before saving.

### OBD parsing

- `ObdParser` removes spaces, line endings, and the `>` prompt before parsing.
  Positive responses use the supported `41xx` PID markers.
- Preserve each PID's existing conversion formula and return `null` for absent,
  malformed, or truncated payloads.
- Add focused parser tests for normal responses, missing responses, and
  truncated or malformed payloads when adding or changing a PID.

### Adding or changing features

- For a new OBD metric, update the repository/parser path, the relevant domain
  model or use case, the ViewModel state mapping, and the appropriate Compose
  screen. Add focused unit tests for parsing and calculations.
- For a new setting, add the DataStore key and repository flow/setter, then
  consume it through the ViewModel rather than reading DataStore from the UI.
- For trip-state changes, update `CalculateTripStatsUseCase` and its tests first,
  then update ViewModel persistence and UI handling.
- When changing repository behaviour, inspect both the domain interface and its
  data implementation, along with their tests.

## Testing conventions

- Put deterministic parser, use-case, ViewModel, and repository tests in
  `app/src/test`. Use the existing JUnit 5, MockK, Turbine, and coroutine-test
  dependencies and follow the established fake/socket/Room test patterns.
- Put device-dependent Compose and Android framework tests in
  `app/src/androidTest`; run them with `connectedDebugAndroidTest`.
- For repository changes, cover both successful data and lifecycle/error paths,
  especially socket closure, polling cancellation, partial PID failures, and
  stale data.
- For trip changes, cover engine transitions, accumulation gaps, duplicate-save
  prevention, and link-loss finalisation.

## Project references

- `ARCHITECTURE_README.md` — current component responsibilities and data flow.
- `SPECS.md` — product behaviour and acceptance details; prefer implemented
  behaviour when a specification conflicts with source code.
- `docs/architecture.md` — broader architecture notes.
- `docs/obd_communication.md` — OBD command and Bluetooth protocol details.
- `docs/persistence.md` — DataStore and persistence guidance.
- `docs/ui_concepts.md` — Compose UI patterns.

The configured Android SDK values are min SDK 26, target SDK 35, and compile SDK
35. Java compilation uses Java 17. Dependency versions are managed in
`gradle/libs.versions.toml`; do not hard-code a separate Gradle or plugin
version in repository instructions.
