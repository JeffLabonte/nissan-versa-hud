# OBD-II & Bluetooth Communication

The hardware interaction in VersaHUD happens in `ObdManager.kt`. If you've ever used `pyserial` or `socket` in Python, this will feel familiar.

## Bluetooth SPP (Serial Port Profile)
Android uses RFCOMM sockets for Bluetooth classic communication.
- **Python equivalent**: `bluetooth` library or `socket.socket(socket.AF_BLUETOOTH, socket.SOCK_STREAM, socket.BTPROTO_RFCOMM)`.

In Kotlin:
```kotlin
socket = device.createRfcommSocketToServiceRecord(sppUuid)
socket?.connect()
```

## The OBD-II Protocol (ELM327)
The OBD-II adapter usually runs an ELM327 chip. It's essentially a serial-to-CAN bus bridge. Communication is strictly "Request-Response".

1.  **Commands**: Text-based strings followed by a carriage return `\r`.
2.  **Responses**: Text-based hex strings ending with a `>` prompt character.

### Example: Getting Speed
- **Command**: `010D` (01 = current data, 0D = vehicle speed)
- **Response**: `41 0D 64` (41 = response to 01, 0D = speed PID, 64 = 100 in hex)
- **Calculation**: Hex `64` -> Decimal `100` km/h.

### Python vs. Kotlin Parsing
In Python, you might use `int(hex_val, 16)`. In Kotlin, it's `hexValue.toInt(16)`.

The `ObdManager` handles this loop:
1.  `sendCommand(cmd)`
2.  Wait for `>` (the "I'm ready" prompt from the adapter).
3.  Clean up whitespace and "echoes".
4.  Parse the bytes based on the PID formula.

## Error Handling
Unlike Python where you might catch `SerialException`, we catch `IOException` and `Exception` in Kotlin. If a connection drops, we nullify the socket and wait for the user (or auto-reconnect logic) to try again.
