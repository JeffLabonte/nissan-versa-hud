# Architecture & State Management

For a Python developer, the architecture of an Android app might seem "over-engineered" at first, but it's designed to handle the volatile nature of mobile devices (e.g., the app being killed in the background or the screen rotating).

## MVVM (Model-View-ViewModel)
VersaHUD follows the **MVVM** pattern:

1.  **View (`MainActivity.kt`)**: The UI layer. It only knows *how* to display things. It "observes" the state from the ViewModel.
2.  **ViewModel (`VersahudViewModel.kt`)**: The logic layer. It manages the state and handles user interactions. It survives configuration changes (like rotating the phone).
3.  **Model (`ObdManager.kt`, `SettingsRepository.kt`)**: The data layer. Handles hardware (Bluetooth) and storage.

### Python Analogy: The Background Worker
Think of the **ViewModel** as a class running in a background thread that maintains a dictionary of variables (the `UiState`). Whenever it updates a value in that dictionary, it emits a signal. The **View** is like a listener that automatically redraws the screen whenever it receives that signal.

## State Management with `StateFlow`
In Python, you might use a callback or a message queue. In Kotlin, we use **Flow**.
Specifically, `MutableStateFlow` is like a variable that you can "subscribe" to.

```kotlin
// In ViewModel
private val _uiState = MutableStateFlow(VersahudUiState())
val uiState = _uiState.asStateFlow()

// To update:
_uiState.update { it.copy(currentSpeed = 100) }
```

## Coroutines (The `asyncio` of Kotlin)
Kotlin uses **Coroutines** for asynchronous tasks.
- `viewModelScope.launch { ... }` is like `asyncio.create_task()`.
- `suspend` functions are like `async def` functions.
- `delay(1000)` is like `await asyncio.sleep(1)`.

In VersaHUD, the `startCoreLogicLoop` in the ViewModel is a continuous loop running in a coroutine that polls the OBD adapter every second.
