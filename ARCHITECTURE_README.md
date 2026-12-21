# Open Car HUD Architecture

OBD-II HUD app for in-vehicle real-time telemetry over a Bluetooth ELM327 adapter.
Single-module app with strict package-per-layer Clean Architecture and MVVM.

## Data Flow

```
ELM327 adapter
   ↓ BluetoothSocket (SPP)
BluetoothObdRepository (data layer — I/O only)
   → StateFlow<ObdMetrics?>
   → VersahudViewModel (state machine, transitions, persistence)
   → StateFlow<VersahudUiState>
   → Compose UI (stateless screens, UDF)
```

## Layer Map

| Layer | Package | Contents |
| :--- | :--- | :--- |
| Presentation | `VersahudViewModel`, `ui/`, `ui/theme/` | Stateless Composables, `VersahudUiState` (single source of truth), `DeviceUi`/`DashboardContext` view models |
| Domain | `domain/` | `ObdMetrics`, `TripData`, `TripStateResult`/`TripTransition`, repository interfaces, use cases (`CalculateTripStatsUseCase`, `ManageConnectionUseCase`, `GetObdMetricsUseCase`), `BluetoothDeviceSource` abstraction |
| Data | `data/` | `BluetoothObdRepository` (+ `ObdSocket` test seam), `ObdParser`, `RoomTripRepository` + Room DB, `DataStoreSettingsRepository`, `AndroidBluetoothDeviceSource` |
| DI | `di/` | Hilt modules (`DatabaseModule`, `RepositoryModule`, `CoroutinesModule`) |

## Connection Lifecycle (`ConnectionStatus`)

`DISCONNECTED → CONNECTING → CONNECTED ⇄ STALE` with an additional
`OFFLINE` state: unexpected mid-trip link loss finalizes the partial trip
(endTime + persist) and enters an auto-reconnect loop (3s interval) that may
be cancelled by the user (→ `DISCONNECTED`).

- Status is resolved centrally in `VersahudViewModel` (SPECS mandate).
- A metrics emission arriving = fresh data; `STALE` only when the link is up
  but payloads are empty, or no emissions arrive within `STALE_TIMEOUT_MS`.

## Mandatory Guardrails

### 1. Data Freshness (Staleness Policy)
If no OBD response has arrived for `STALE_TIMEOUT_MS` the UI state is marked
`STALE`. The threshold must exceed the polling interval (2s) plus expected
command round-trip time — it is **5000ms**.

### 2. Accumulation Integrity (Gap Detection)
If the gap between updates exceeds `MAX_ACCUMULATION_GAP_MS` (15000ms),
distance/fuel accumulation is skipped for that cycle; totals are preserved,
never over-estimated.

### 3. Trip Finalization
- Engine off (RPM ≤ 400) or unexpected link loss finalizes the trip:
  `endTimeMillis` is set and totals are persisted **exactly once**
  (`tripSaved` guard; uninitialized or zero-distance trips are never written).
- Transitions are explicit: `CalculateTripStatsUseCase` returns
  `TripStateResult(tripData, transition: STARTED/ENDED)` — the ViewModel never
  infers transitions from timestamp equality.

## Resource Safety Contract (`BluetoothObdRepository`)
- `close()` cancels the polling job *before* closing the socket.
- `stopMonitoring()` stops polling only — it never closes the socket.
- Blocking socket I/O runs exclusively on the injected IO dispatcher; `close()`
  is suspend-safe and dispatches internally.
- The repository holds an injected `@ApplicationScope CoroutineScope` and an
  `ObdSocketFactory` seam so the whole pipeline is unit-testable.

## Best Practices Enforced
- MVVM + Clean Architecture, single-module with strict package layering.
- Jetpack Compose, stateless screens + state hoisting + UDF; no framework
  types (e.g. `BluetoothDevice`) cross the UI boundary.
- Coroutines + `StateFlow`/`SharedFlow`; UI collection via
  `collectAsStateWithLifecycle`.
- Hilt for all wiring (`@Singleton` repositories, `@HiltViewModel`).
- Material 3 theming (`VersahudTheme`, HUD dark scheme), ≥48dp touch targets,
  content descriptions for accessibility.

## Test Coverage
- Unit: JUnit 5 + MockK + Turbine + kotlinx-coroutines-test (virtual time),
  `./gradlew test`.
- Compose UI: instrumentation tests per screen (`androidTest`), run with a
  connected device (`connectedDebugAndroidTest`).
- Coverage: `./gradlew jacocoTestReport` (generated Hilt/Room code excluded).

## Constants

| Constant | Value | Purpose |
| :--- | :--- | :--- |
| `STALE_TIMEOUT_MS` | 5000L | Mark data stale after this much time without responses. |
| `MAX_ACCUMULATION_GAP_MS` | 15000L | Skip accumulation across larger gaps. |
| `ENGINE_ON_RPM_THRESHOLD` | 400 | RPM above this = engine running. |
| `RECONNECT_DELAY_MS` | 3000L | Auto-reconnect retry interval while OFFLINE. |
| Polling interval | 2000L | Default OBD metric polling cadence. |
