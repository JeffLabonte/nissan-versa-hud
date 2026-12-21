# Open Car HUD project documentation

Open Car HUD is an Android/Kotlin head-up display that connects to a paired
Bluetooth OBD-II adapter and presents live vehicle metrics, trip summaries, and
local trip history.

## Current functionality

- Paired Bluetooth-device selection and SPP connection
- ELM327 adapter initialisation and periodic OBD polling
- Dashboard speed/status/latency display
- Trip start/stop detection from RPM
- Distance and fuel-consumption accumulation with long-gap protection
- Trip summary and Room-backed saved-trip history
- Offline state and foreground-process reconnect after unexpected link loss
- State-driven Compose navigation with dashboard navigation auto-hide

The current model tracks one trip at a time. There is no lifetime
`accumulatedDistanceKm` counter.

## Architecture

`MainActivity` hosts the Compose UI and runtime permission launcher.
`VersahudViewModel` owns `VersahudUiState` and coordinates use cases,
repositories, connection lifecycle, and trip persistence.

The `domain` package contains models, repository interfaces, and use cases.
The `data` package contains Bluetooth/OBD, DataStore, Room, and Android system
implementations. Hilt wires the boundaries in `di`.

See:

- `ARCHITECTURE_README.md` for component responsibilities and invariants.
- `docs/obd_communication.md` for transport, parsing, and PID behaviour.
- `docs/persistence.md` for DataStore, Room, migrations, and backup policy.
- `docs/ui_concepts.md` for Compose UI patterns.

## Development commands

```bash
./gradlew build
./gradlew test
./gradlew lint
./gradlew jacocoTestReport
./gradlew connectedDebugAndroidTest
```

Run one JVM test with:

```bash
./gradlew :app:testDebugUnitTest \
  --tests 'com.jefflabonte.versa_hud.domain.usecase.CalculateTripStatsUseCaseTest'
```

Instrumented tests require a connected emulator or device. Reconnect is scoped
to the running application process; this project does not currently use a
foreground service for background monitoring.
