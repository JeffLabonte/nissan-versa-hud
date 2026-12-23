package com.jefflabonte.versa_hud.data.repository

import android.util.Log
import com.jefflabonte.versa_hud.data.bluetooth.ObdSocket
import com.jefflabonte.versa_hud.data.bluetooth.ObdSocketFactory
import com.jefflabonte.versa_hud.data.local.ObdParser
import com.jefflabonte.versa_hud.di.ApplicationScope
import com.jefflabonte.versa_hud.di.IoDispatcher
import com.jefflabonte.versa_hud.domain.model.ObdMetrics
import com.jefflabonte.versa_hud.domain.repository.ObdRepository
import android.bluetooth.BluetoothDevice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * OBD-II data source over a Bluetooth SPP (RFCOMM) socket.
 *
 * Resource-safety contract (see ARCHITECTURE_README.md):
 * - [close] always cancels the polling job *before* the socket is closed.
 * - [stopMonitoring] only stops polling; it never closes the socket.
 * - Blocking socket I/O runs exclusively on the IO dispatcher; [close]
 *   dispatches internally so callers (e.g. the main thread) stay safe.
 */
@Singleton
class BluetoothObdRepository @Inject constructor(
    private val socketFactory: ObdSocketFactory,
    @ApplicationScope private val repositoryScope: CoroutineScope,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ObdRepository {
    private val TAG = "BluetoothObdRepository"
    private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private var socket: ObdSocket? = null
    private var atzInfo: String = "Not Connected"
    private val socketMutex = Mutex()

    private val _metricsFlow = MutableStateFlow<ObdMetrics?>(null)
    override val metricsFlow: StateFlow<ObdMetrics?> = _metricsFlow

    private var pollingJob: Job? = null
    private var sampleSequence = 0L

    override fun getAtzInfo(): String = atzInfo

    override fun isConnected(): Boolean = socket?.isConnected == true

    override suspend fun connect(device: BluetoothDevice): Result<String> = withContext(ioDispatcher) {
        try {
            Log.d(TAG, "connect() called")
            close()

            val newSocket = socketFactory.create(device, sppUuid)
            // Register before connect so the failure path can clean up the socket.
            socket = newSocket
            newSocket.connect()
            Log.i(TAG, "Bluetooth socket connected.")

            socketMutex.withLock {
                atzInfo = sendCommandLocked("ATZ")
                sendCommandLocked("ATE0")
                sendCommandLocked("ATL0")
                sendCommandLocked("ATS0")
                sendCommandLocked("ATH0")
                sendCommandLocked("ATSP0")
            }

            Result.success(atzInfo)
        } catch (e: Exception) {
            Log.e(TAG, "Connection failed")
            close()
            Result.failure(e)
        }
    }

    override fun startMonitoring(intervalMs: Long) {
        if (pollingJob?.isActive == true) return

        pollingJob = repositoryScope.launch {
            try {
                while (isActive) {
                    val metrics = pollMetricsOnce()
                    _metricsFlow.value = metrics
                    if (!isConnected()) break
                    delay(intervalMs)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Log.e(TAG, "Error in monitoring loop")
                _metricsFlow.value = null
                repositoryScope.launch { close() }
            }
        }
    }

    override fun stopMonitoring() {
        pollingJob?.cancel()
        pollingJob = null
    }

    /** Reads one full metrics snapshot; individual field failures become nulls. */
    private suspend fun pollMetricsOnce(): ObdMetrics = withContext(ioDispatcher) {
        val startTime = System.currentTimeMillis()
        val metrics = ObdMetrics(
            speed = getSpeed(),
            rpm = getRPM(),
            fuelLevel = getFuelLevel(),
            coolantTemperature = getCoolantTemperature(),
            fuelRate = getFuelRate()
        )
        metrics.copy(
            communicationDelayMs = System.currentTimeMillis() - startTime,
            sampleSequence = ++sampleSequence
        )
    }

    private suspend fun getSpeed(): Int? = runCommand {
        ObdParser.parseSpeedValue(sendCommandLocked("010D"))
    }

    private suspend fun getRPM(): Int? = runCommand {
        ObdParser.parseRpmValue(sendCommandLocked("010C"))
    }

    private suspend fun getFuelLevel(): Float? = runCommand {
        ObdParser.parseFuelLevelValue(sendCommandLocked("012F"))
    }

    private suspend fun getCoolantTemperature(): Int? = runCommand {
        ObdParser.parseCoolantTemperatureValue(sendCommandLocked("0105"))
    }

    private suspend fun getFuelRate(): Double? = runCommand {
        ObdParser.parseFuelRateValue(sendCommandLocked("015E"))
    }

    private suspend fun <T> runCommand(block: suspend () -> T?): T? = withContext(ioDispatcher) {
        if (!isConnected()) return@withContext null
        socketMutex.withLock {
            block()
        }
    }

    /**
     * Blocking ELM327 command/response exchange. Must be invoked while holding
     * [socketMutex] and from the IO dispatcher only.
     */
    private fun sendCommandLocked(command: String): String {
        val activeSocket = socket ?: return ""
        activeSocket.write((command + "\r").toByteArray())
        return readResponse(activeSocket)
    }

    /**
     * Reads bytes until the ELM327 prompt ('>') or a timeout elapses.
     * The available()/sleep polling loop implements the read timeout on the
     * IO dispatcher thread, where blocking is acceptable.
     */
    private fun readResponse(activeSocket: ObdSocket): String {
        val startTime = System.currentTimeMillis()
        val response = StringBuilder()
        var promptSeen = false

        try {
            while (System.currentTimeMillis() - startTime < READ_TIMEOUT_MS) {
                if (activeSocket.available() > 0) {
                    val byte = activeSocket.read()
                    if (byte == -1) break
                    val c = byte.toChar()
                    if (c == '>') {
                        promptSeen = true
                        break
                    }
                    if (response.length >= MAX_RESPONSE_LENGTH) return ""
                    response.append(c)
                } else {
                    Thread.sleep(POLL_INTERVAL_MS)
                }
            }
            if (!promptSeen) {
                throw IOException("OBD response prompt missing")
            }
            return response.toString().trim()
        } catch (e: IOException) {
            throw e
        }
    }

    override suspend fun close() {
        pollingJob?.cancel()
        pollingJob = null
        withContext(ioDispatcher) {
            try {
                socket?.close()
            } catch (e: IOException) {
                Log.w(TAG, "Error closing socket")
            } finally {
                socket = null
                atzInfo = "Disconnected"
                _metricsFlow.value = null
            }
        }
    }

    private companion object {
        const val READ_TIMEOUT_MS = 2000L
        const val POLL_INTERVAL_MS = 10L
        const val MAX_RESPONSE_LENGTH = 4096
    }
}
