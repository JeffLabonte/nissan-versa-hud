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
    val fuelRate: String? = "...", // Real-time L/h rate reading
    val communicationDelayMs: Long? = null // Added for measuring RTT
)

/**
 * Manages the Bluetooth connection and communication with an OBD-II ELM327 adapter.
 * Also handles periodic data polling once connected via a dedicated Flow.
 */
open class ObdManager {
  private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

  // --- Constants for OBD PIDs ---
  companion object {
    const val PID_COOLANT_TEMP = "0105" // Coolant Temperature (ºC) in Hex format
  }

  private var socket: BluetoothSocket? = null
  private var atzInfo: String = "Not Connected"
  private val socketMutex = Mutex()

  // Internal flow to expose real-time data from the OBD adapter
  private val _metricsFlow = MutableStateFlow<ObdMetrics?>(null)
  val metricsFlow: StateFlow<ObdMetrics?> = _metricsFlow

  @Volatile
  private var pollingJob: Job? = null

  open fun getAtzInfo(): String = atzInfo

  open fun isConnected(): Boolean {
    return socket?.isConnected == true
  }

  /**
   * Establishes the Bluetooth connection and initializes the ELM327 adapter.
   * NOTE: This function handles setup only. The calling component MUST call startDataMonitoring()
   * after a successful result to begin data polling.
   */
  @SuppressLint("MissingPermission")
  open suspend fun connect(device: BluetoothDevice): Result<String> = withContext(Dispatchers.IO) {
    try {
      // Close existing socket if any - ensures clean state before connection attempt
      close()

      socket = device.createRfcommSocketToServiceRecord(sppUuid)
      Log.d("ObdManager", "Attempting to connect to ${device.name}...")
      socket?.connect()
      Log.i("ObdManager", "Connection established successfully.")


      // Initialize the ELM327 adapter with a sequence of commands
      socketMutex.withLock {
        delay(10) // 10 ms is more than enough
        atzInfo = sendCommandLocked("ATZ")   // Reset
        sendCommandLocked("ATE0")           // Echo off
        sendCommandLocked("ATL0")           // Linefeeds off
        sendCommandLocked("ATS0")           // Spaces off
        sendCommandLocked("ATH0")           // Headers off
        sendCommandLocked("ATSP0")          // Protocol Auto (may take time)
      }

      Log.d("ObdManager", "OBD initialization complete. Initial state: $atzInfo")
      Result.success(atzInfo)
    } catch (e: Exception) {
      Log.e("ObdManager", "Connection failed during setup or connection attempt: ${e.message}", e)
      close()
      Result.failure(e)
    }
  }

  /**
   * Starts a background job to periodically poll and update the internal ObdMetrics flow.
   */
  open fun startDataMonitoring(scope: CoroutineScope, intervalMs: Long = 2000) {
    if (pollingJob?.isActive == true) return // Already running

    // Cancel previous job if running before starting a new one
    pollingJob?.cancel()
    Log.d("ObdManager", "Starting OBD data monitoring loop...")


    pollingJob = scope.launch(Dispatchers.IO) {
      try {
        while (isActive) {
          val pair = pollAllMetricsWithDelay() ?: run {
            Log.w("ObdManager", "Polling failed: Device disconnected or error.")
            // Emit a placeholder state if the polling fails but the job is still active
            _metricsFlow.value = ObdMetrics(fuelRate = "---", communicationDelayMs = null)
            delay(5000) // Wait longer before retrying on persistent failure
            continue
          }

          val (metrics, delayMs) = pair
          if (metrics != null && delayMs != null) {
            // Update the flow with all gathered data, including the measured delay.
            _metricsFlow.value = metrics.copy(communicationDelayMs = delayMs)
            Log.d("ObdManager", "Metrics updated successfully. Speed: ${metrics.speed}") // Added log for visibility
          } else {
            // Fallback if somehow polling succeeds but gets no data.
            _metricsFlow.value = ObdMetrics(fuelRate = "---", communicationDelayMs = null)
          }

          delay(intervalMs)
        }
      } catch (e: CancellationException) {
        Log.i("ObdManager", "Data monitoring loop cancelled.")
      } catch (e: Exception) {
        Log.e("ObdManager", "Critical error in data monitoring job.", e)
      } finally {
        // Ensure that if the coroutine exits for any reason, we clean up.
        if (!isActive) close()
      }
    }
  }

  /**
   * Polls all required OBD-II parameters in one go and measures the time taken.
   * Returns a Pair of (ObdMetrics, Communication Delay Time in ms).
   */
  private suspend fun pollAllMetricsWithDelay(): Pair<ObdMetrics?, Long?>? =
    withContext(Dispatchers.IO) {
      val startTime = System.currentTimeMillis()
      var speed: Int? = null
      var rpm: Int? = null
      var fuelLevel: Float? = null
      var coolantTemp: String? = null
      var fuelRate: String? = null

      try {
        speed = getSpeed()
        rpm = getRPM()
        fuelLevel = getFuelLevel()
        coolantTemp = getCoolantTemperature()
        fuelRate = getFuelRate()

        // Log is kept for debugging visibility, but not required for logic.
        Log.d("ObdManager", "Polling cycle complete.")

        val metrics = ObdMetrics(
          speed = speed,
          rpm = rpm,
          fuelLevel = fuelLevel,
          coolantTemperature = coolantTemp,
          fuelRate = fuelRate
        )
        val endTime = System.currentTimeMillis()
        val delay = endTime - startTime
        return@withContext Pair(metrics, delay)

      } catch (e: Exception) {
        Log.e("ObdManager", "Error during full metrics polling cycle.", e)
        null
      }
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
    ObdParser.parseCoolantTemperatureFromResponse(sendCommandLocked(PID_COOLANT_TEMP))
  }

  open suspend fun getFuelRate(): String? = runCommand {
    ObdParser.parseFuelRateFromResponse(sendCommandLocked("015E"))
  }

  /**
   * Helper to run a command with the lock and IO dispatcher.
   */
  private suspend fun <T> runCommand(block: suspend () -> T?): T? = withContext(Dispatchers.IO) {
    if (!isConnected()) return@withContext null
    socketMutex.withLock {
      try {
        block()
      } catch (e: Exception) {
        Log.e("ObdManager", "Command execution failed during read/write.", e)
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
      Log.d("ObdManager", "Sending command: $command") // Log sent command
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
          // Use read() instead of read(byte[]) for simplicity in this context
          val b = inputStream.read()
          if (b == -1) break
          val c = b.toChar()
          // Stop reading if we see the next prompt '>'
          if (c == '>') break
          res.append(c)
        } else {
          // Small sleep to prevent tight loop while waiting for bytes
          Thread.sleep(10)
        }
      }

      val response = res.toString().trim()
      if (response.contains("ERROR") || response.contains("NO DATA") || response.contains("?")) {
        Log.w("ObdManager", "OBD Error response received for command: $response") // Use a placeholder log to avoid crashing if needed
      } else if (response.isNotBlank()) {
         Log.d("ObdManager", "Received OBD Response: ${response.take(50)}...") // Log successful data receipt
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
      // Reset state when connection is lost/closed
      atzInfo = "Disconnected"
      _metricsFlow.value = ObdMetrics(speed = null, rpm = null, fuelLevel = null, coolantTemperature = null, fuelRate = null)
    }
  }
}
