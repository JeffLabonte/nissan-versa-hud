# VersaHUD - Project Documentation for Python Developers

Welcome to the **VersaHUD** project! This documentation is designed to help a Python developer understand the Kotlin/Android codebase by drawing parallels to familiar Python concepts.

## Project Overview
VersaHUD is an Android application that acts as a Head-Up Display (HUD) for cars. It connects to an OBD-II Bluetooth adapter to fetch real-time data like speed, RPM, and fuel consumption.

### Quick Tech Stack Comparison

| Concept | Android (Kotlin) | Python Equivalent |
| :--- | :--- | :--- |
| **Language** | Kotlin (Statically typed) | Python (Dynamically typed, but like Type Hints) |
| **Async Logic** | Coroutines & Flows | `asyncio` & Generators/Streams |
| **UI Framework** | Jetpack Compose | Like React, or modern web-based GUIs |
| **Persistence** | DataStore | `json` config files or a local `sqlite` / `dict` |
| **Entry Point** | `MainActivity` | `if __name__ == "__main__":` + App initialization |

## Project Structure
- **`MainActivity.kt`**: The main entry point and UI definition.
- **`VersahudViewModel.kt`**: The "Brain". Manages state and logic. Think of it as a long-running service.
- **`ObdManager.kt`**: Handles low-level Bluetooth communication and OBD-II protocol. Like a hardware driver.
- **`SettingsRepository.kt`**: Manages app settings (e.g., last connected device).

## Deep Dives
1. [Architecture & State Management](architecture.md)
2. [OBD-II & Bluetooth Communication](obd_communication.md)
3. [Data Persistence (Settings)](persistence.md)
4. [UI Concepts (Jetpack Compose)](ui_concepts.md)
