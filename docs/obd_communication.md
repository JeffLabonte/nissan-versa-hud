# OBD-II and Bluetooth communication

Open Car HUD communicates with an ELM327-compatible OBD-II adapter over Bluetooth
Classic RFCOMM using the Serial Port Profile (SPP).

## Transport

`BluetoothObdRepository` owns the socket through the `ObdSocket` abstraction.
The SPP UUID is:

```text
00001101-0000-1000-8000-00805F9B34FB
```

The repository:

1. Creates and connects the socket on the IO dispatcher.
2. Serialises command exchanges with a mutex.
3. Initialises the adapter with `ATZ`, `ATE0`, `ATL0`, `ATS0`, `ATH0`, and
   `ATSP0`.
4. Sends each command with a carriage return.
5. Reads until the ELM327 `>` prompt or the read timeout.
6. Polls supported PIDs every two seconds while monitoring is active.

`stopMonitoring()` cancels polling but keeps the socket open. `close()` cancels
polling before closing the socket and clears the current metrics.

## Supported metrics

| Metric | Command | Positive response | Conversion |
| --- | --- | --- | --- |
| Speed | `010D` | `410D` | One byte, km/h |
| RPM | `010C` | `410C` | `((A * 256) + B) / 4` |
| Fuel level | `012F` | `412F` | `A * 100 / 255` |
| Coolant temperature | `0105` | `4105` | `A - 40` °C |
| Fuel rate | `015E` | `415E` | `((A * 256) + B) / 20` L/h |

Each PID is independent. A failed or unsupported PID becomes `null` while
other fields in the same `ObdMetrics` snapshot remain usable.

## Response parsing

`ObdParser` removes whitespace, line endings, and the `>` prompt, then looks
for the expected positive-response marker and validates the complete required
hex payload before conversion. It returns `null` for missing, malformed, or
truncated payloads.

Adapter responses are untrusted input. Preserve the response-size bound,
read-timeout, framing, and parser validation when changing this code. Do not
pass raw adapter data into Compose or use it to construct commands.

## Error and lifecycle handling

Blocking socket operations stay on the injected IO dispatcher. Permission
checks are handled by `AndroidBluetoothDeviceSource` and the Activity/ViewModel
permission flow before a device is enumerated or connected.

Connection failures return a failed `Result` and clean up the socket. An
unexpected link loss during an active trip is handled by the ViewModel, which
finalises the partial trip and may retry the saved device while the app process
remains active.
