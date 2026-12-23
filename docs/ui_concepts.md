# UI Concepts (Jetpack Compose)

If you are coming from a background of imperative UI (like Tkinter, PyQt, or even standard HTML/JS), Jetpack Compose will feel like a shift in mindset. It is a **declarative** UI framework.

## Declarative vs. Imperative
- **Imperative (Traditional)**: "Find the text label with ID 'speed_text' and change its text property to '120'."
- **Declarative (Compose)**: "Here is a function that takes a `speed` value and returns a text label. When `speed` changes, I will automatically call this function again."

### Python Analogy: React or Streamlit
If you've used **Streamlit** for data apps or **React** for web, you've seen this before. You describe what the UI should look like for a given state, and the framework handles the "diffing" and redrawing.

## The Composable Function
In Kotlin, UI components are just functions annotated with `@Composable`.

```kotlin
@Composable
fun SpeedScreen(speed: Int?) {
    Text(text = "Speed: ${speed ?: 0}")
}
```

## State & Recomposition
The magic happens when the UI "observes" state. In Open Car HUD, we use `collectAsStateWithLifecycle()` to bridge our data flows into the UI.

```kotlin
val uiState by viewModel.uiState.collectAsStateWithLifecycle()

// Whenever uiState changes, everything below is potentially re-run (recomposed)
SpeedScreen(uiState.currentSpeed)
```

## Layouts & Modifiers
- **Column / Row / Box**: These are the building blocks, similar to `flexbox` in CSS or `BoxLayout` in Python GUIs.
- **Modifiers**: These are used to style or position elements. They are chained together.
  - `Modifier.fillMaxSize()`: Like `width: 100%; height: 100%`.
  - `Modifier.padding(16.dp)`: Adds spacing.
  - `Modifier.graphicsLayer(rotationZ = 90f)`: Used in Open Car HUD to rotate the UI for landscape/HUD reflection use.

## Current Dashboard
The dashboard currently displays the live speed, connection status, OBD latency, and trip
metrics: fuel level, distance, elapsed time, average speed, and fuel used. Coolant temperature
and real-time fuel rate are not dashboard features; coolant temperature is shown with trip
summary information, and fuel rate supports trip fuel calculations.

## Side Effects (`LaunchedEffect`)
Sometimes you need to do something that *isn't* just drawing UI, like starting a timer or changing the system brightness.
- **Python equivalent**: A `threading.Timer` or an event loop callback.
- **Compose**: `LaunchedEffect` runs code in a coroutine scoped to the UI's lifecycle. It restarts if its "keys" (the variables passed to it) change.

In Open Car HUD, we use this to:
1.  Automatically hide the navigation suite after 3 seconds on the dashboard.
    The dashboard keeps a persistent, labelled menu button visible so the
    navigation can always be restored without tapping the metric display.
2.  Transition to the Summary screen when the car stops.

An active trip summary is persisted once to Room when the trip ends, including when an
unexpected link loss finalizes the trip. The link-loss path enters OFFLINE and retries the
saved device every three seconds; manual cancellation stops that retry loop.
