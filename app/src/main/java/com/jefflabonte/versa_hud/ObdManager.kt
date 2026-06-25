package com.jefflabonte.versa_hud

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.util.UUID

/**
 * Data structure holding all periodically polled OBD-II metrics.
 */
data class ObdMetrics(
    val speed: Int? = null,
    val rpm: Int? = null,
    val fuelLevel: Float? = null, // Current instantaneous fuel level (%)
    val coolantTemperature: String? = null,
    val fuelRate: String? = "..." // Real-time L/h rate reading
)

/**
 * Manages the Bluetooth connection and communication with an OBD-II ELM327 adapter.
 * Also handles periodic data polling once connected via a dedicated Flow.
 */
open class ObdManager {
    private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private var socket: BluetoothSocket? = null
    private var atzInfo: String = "Not Connected"

    // Mutex to ensure only one command is sent at a time over the Bluetooth socket
    private val socketMutex = Mutex()

    // Internal flow to expose real-time data from the OBD adapter
    private val _metricsFlow = MutableStateFlow<ObdMetrics?>(null)
    val metricsFlow: StateFlow<ObdMetrics?> = _metricsFlow

    @Volatile private var pollingJob: Job? = null


    open fun getAtzInfo(): String = atzInfo

    open fun isConnected(): Boolean {
        return socket?.isConnected == true
    }

    @SuppressLint("MissingPermission")
    open suspend fun connect(device: BluetoothDevice): Result<String> = withContext(Dispatchers.IO) {
        try {
            // Close existing socket if any - ensures clean state before connection attempt
            close()

            socket = device.createRfcommSocketToServiceRecord(sppUuid)
            socket?.connect()

            // Initialize the ELM327 adapter with a sequence of commands
            socketMutex.withLock {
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

    /**
     * Starts a background job to periodically poll and update the internal ObdMetrics flow.
     */
    open fun startDataMonitoring(scope: CoroutineScope, intervalMs: Long = 2000) {
        if (pollingJob?.isActive == true) return

        // Cancel previous job if running before starting a new one
        pollingJob?.cancel()

        pollingJob = scope.launch(Dispatchers.IO) {
            while (isActive) {
                val metrics = pollAllMetrics() ?: run {
                    Log.w("ObdManager", "Failed to retrieve all OBD metrics due to disconnection or error.")
                    // Emit a placeholder state if the polling fails but the job is still active
                    _metricsFlow.value = ObdMetrics(fuelRate = "---")
                    delay(5000) // Wait longer before retrying on persistent failure
                    continue
                }
                _metricsFlow.value = metrics

                delay(intervalMs)
            }
        }.also { job ->
            Log.d("ObdManager", "Data monitoring started with interval $intervalMs ms.")
        }
    }

    /**
     * Polls all required OBD-II parameters in one go.
     */
    private suspend fun pollAllMetrics(): ObdMetrics? = runCommandWithPoll {
        val speed = getSpeed()
        val rpm = getRPM()
        val fuelLevel = getFuelLevel()
        val coolantTemp = getCoolantTemperature()
        val fuelRate = getFuelRate()

        ObdMetrics(
            speed = speed,
            rpm = rpm,
            fuelLevel = fuelLevel,
            coolantTemperature = coolantTemp,
            fuelRate = fuelRate
        )
    }

    open suspend fun getSpeed(): Int? = runCommand {
        ObdParser.parseSpeedFromResponse(sendCommandLocked("010D"))
    }

    open suspend fun getRPM(): Int? = runCommand {
        ObdParser.parseRpmFromResponse(sendCommandLocked("010C"))
    }

    /**
     * Retrieves the current fuel level reading (used for both real-time and final snapshot).
     */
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
     * Helper to run a command and then process the result for metrics polling.
     */
    private suspend fun <T> runCommandWithPoll(block: suspend () -> T?): T? = withContext(Dispatchers.IO) {
        runCommand { block() }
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
        // CRITICAL FIX: Cancel the job *before* closing the socket to avoid race conditions/locks.
        pollingJob?.cancel()

        try {
            socket?.close()
        } catch (e: IOException) {
            Log.w("ObdManager", "Error while closing socket", e)
        } finally {
            socket = null
        }
    }
}
