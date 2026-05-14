# Data Persistence (Settings)

In VersaHUD, we need to remember the MAC address of the last connected OBD-II adapter so we can auto-connect next time. We use **Jetpack DataStore** for this.

## DataStore vs. Python
If you were writing this in Python, you might do something like this:

```python
import json

def save_setting(address):
    with open("settings.json", "w") as f:
        json.dump({"last_address": address}, f)

def load_setting():
    try:
        with open("settings.json", "r") as f:
            return json.load(f).get("last_address")
    except FileNotFoundError:
        return None
```

In Android, **DataStore** is the modern replacement for `SharedPreferences`. Its key features are:
1.  **Asynchronous**: It uses Coroutines/Flows, so it never blocks the main UI thread (no "Application Not Responding" errors).
2.  **Reactive**: You don't just "get" a value; you "observe" a stream of values.

## How it's implemented in `SettingsRepository.kt`

### 1. Defining the Store
We define the data store using a delegate. This is roughly like a singleton global variable in Python.
```kotlin
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")
```

### 2. Reading Data (The Flow)
Instead of a simple return value, we return a `Flow`. This is like a generator that yields a new value every time the underlying file changes.
```kotlin
val lastDeviceAddress: Flow<String?> = context.dataStore.data
    .map { preferences -> preferences[LAST_DEVICE_ADDRESS] }
```

### 3. Writing Data
Writing is a `suspend` function (async).
```kotlin
suspend fun saveLastDeviceAddress(address: String) {
    context.dataStore.edit { preferences ->
        preferences[LAST_DEVICE_ADDRESS] = address
    }
}
```

## Why this matters
Because the data is a `Flow`, the `VersahudViewModel` can "collect" it. If another part of the app updates the settings, the UI will automatically react and update without any extra code.
