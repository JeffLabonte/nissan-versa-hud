# Data persistence

Open Car HUD has two persistence boundaries:

- Preferences DataStore stores the last successfully connected adapter address.
- Room stores completed trip history.

Both are accessed through domain repository interfaces. UI code should not read
DataStore or Room directly.

## Settings DataStore

`DataStoreSettingsRepository` uses the Preferences DataStore named `settings`
and the key `last_device_address`.

The address is written only after a successful connection and is read by
`ManageConnectionUseCase` for startup reconnect. Reads are exposed as a `Flow`
and writes are suspend functions, so callers remain asynchronous and
lifecycle-aware.

The adapter address is device-associated metadata. The current backup policy
excludes the DataStore directory from both cloud backup and device transfer.
Keep the key/store names stable unless a deliberate migration is planned.

## Room trip history

`RoomTripRepository` maps the domain `TripData` model to `TripEntity` and
delegates persistence to `TripDao`. Trips are ordered by start time descending
and can be inserted or deleted through the repository.

The database is currently named `versahud_db`, version 1, and uses an
auto-generated integer trip ID. Stored trips are converted back to initialized
domain trips when loaded. Room schema export is enabled under `app/schemas`.

Before changing the entity or database version:

1. Establish a reviewable schema export process.
2. Add and test a Room migration.
3. Preserve existing user data during upgrades.

The ViewModel prevents uninitialized, empty, and duplicate trips from being
saved. Keep those guards consistent if another save path is introduced.

Trip history is also excluded from cloud backup and device transfer. Update
`res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml` together if
the policy changes.
