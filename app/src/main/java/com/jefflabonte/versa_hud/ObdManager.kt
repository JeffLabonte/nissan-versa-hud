package com.jefflabonte.versa_hud

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.util.UUID

/**
 * Manages the Bluetooth connection and communication with an OBD-II ELM327 adapter.
 */
open class ObdManager {
    private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private var socket: BluetoothSocket? = null
    private var atzInfo: String = "Not Connected"

    // Mutex to ensure only one command is sent at a time over the Bluetooth socket
    private val socketMutex = Mutex()

    open fun getAtzInfo(): String = atzInfo

    open fun isConnected(): Boolean {
        return socket?.isConnected == true
    }

    @SuppressLint("MissingPermission")
    open suspend fun connect(device: BluetoothDevice): Result<String> = withContext(Dispatchers.IO) {
        try {
            // Close existing socket if any
            close()

            socket = device.createRfcommSocketToServiceRecord(sppUuid)
            socket?.connect()

            // Initialize the ELM327 adapter with a sequence of commands
            socketMutex.withLock {
                // Give the adapter a moment to stabilize
                delay(200)
                atzInfo = sendCommandLocked("ATZ")   // Reset
                sendCommandLocked("ATE0")           // Echo off
                sendCommandLocked("ATL0")           // Linefeeds off
                sendCommandLocked("ATS0")           // Spaces off
                sendCommandLocked("ATH0")           // Headers off
                sendCommandLocked("ATSP0")          // Protocol Auto (may take time)
            }

            Log.d("ObdManager", "OBD initialized: $atzInfo")
            Result.success(atzInfo)
        } catch (e: Exception) {
            Log.e("ObdManager", "Connection failed: ${e.message}", e)
            close()
            Result.failure(e)
        }
    }

    open suspend fun getSpeed(): Int? = runCommand {
        ObdParser.parseSpeedFromResponse(sendCommandLocked("010D"))
    }

    open suspend fun getRPM(): Int? = runCommand {
        ObdParser.parseRpmFromResponse(sendCommandLocked("010C"))
    }

    open suspend fun getFuelLevel(): Float? = runCommand {
        ObdParser.parseFuelLevelFromResponse(sendCommandLocked("012F"))
    }

    open suspend fun getCoolantTemperature(): String? = runCommand {
        ObdParser.parseCoolantTemperatureFromResponse(sendCommandLocked("0105"))
    }

    open suspend fun getFuelRate(): String = runCommand {
        ObdParser.parseFuelRateFromResponse(sendCommandLocked("015E"))
    } ?: "Error"

    /**
     * Helper to run a command with the lock and IO dispatcher.
     */
    private suspend fun <T> runCommand(block: suspend () -> T): T? = withContext(Dispatchers.IO) {
        if (!isConnected()) return@withContext null
        socketMutex.withLock {
            try {
                block()
            } catch (e: Exception) {
                Log.e("ObdManager", "Command execution failed", e)
                null
            }
        }
    }

    /**
     * Sends a command and waits for a response.
     * MUST be called while holding socketMutex.
     */
    private fun sendCommandLocked(command: String): String {
        return try {
            val outputStream = socket?.outputStream ?: return ""
            outputStream.write((command + "\r").toByteArray())
            outputStream.flush()

            // Read response with a timeout to prevent hanging the mutex
            readResponse()
        } catch (e: IOException) {
            Log.e("ObdManager", "Error sending command: $command", e)
            ""
        }
    }

    /**
     * Reads the response from the input stream until the prompt character '>' is found.
     * Includes a simple guard against infinite blocking.
     */
    private fun readResponse(): String {
        val inputStream = socket?.inputStream ?: return ""
        val res = StringBuilder()
        val startTime = System.currentTimeMillis()
        val timeout = 2000L // 2 seconds timeout for any single command

        try {
            while (System.currentTimeMillis() - startTime < timeout) {
                if (inputStream.available() > 0) {
                    val b = inputStream.read()
                    if (b == -1) break
                    val c = b.toChar()
                    if (c == '>') break
                    res.append(c)
                } else {
                    // Small sleep to prevent tight loop while waiting for bytes
                    Thread.sleep(10)
                }
            }

            val response = res.toString().trim()
            if (response.contains("ERROR") || response.contains("NO DATA") || response.contains("?")) {
                Log.w("ObdManager", "OBD Error response for command: $response")
            }
            return response
        } catch (e: Exception) {
            Log.e("ObdManager", "Error reading response", e)
        }
        return res.toString().trim()
    }

    open fun close() {
        try {
            socket?.close()
        } catch (e: IOException) {
            Log.w("ObdManager", "Error while closing socket", e)
        } finally {
            socket = null
        }
    }
}
