package com.jefflabonte.versa_hud.data.repository

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.util.Log
import com.jefflabonte.versa_hud.data.local.ObdParser
import com.jefflabonte.versa_hud.domain.model.ObdMetrics
import com.jefflabonte.versa_hud.domain.repository.ObdRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BluetoothObdRepository @Inject constructor() : ObdRepository {
    private val TAG = "BluetoothObdRepository"
    private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private var socket: BluetoothSocket? = null
    private var atzInfo: String = "Not Connected"
    private val socketMutex = Mutex()

    private val _metricsFlow = MutableStateFlow<ObdMetrics?>(null)
    override val metricsFlow: StateFlow<ObdMetrics?> = _metricsFlow

    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollingJob: Job? = null

    override fun getAtzInfo(): String = atzInfo

    override fun isConnected(): Boolean {
        return socket?.isConnected == true
    }

    @SuppressLint("MissingPermission")
    override suspend fun connect(device: BluetoothDevice): Result<String> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "connect() called for device: ${device.address}")
            close()

            socket = device.createRfcommSocketToServiceRecord(sppUuid)
            socket?.connect()
            Log.i(TAG, "Bluetooth socket connected.")

            socketMutex.withLock {
                delay(10)
                atzInfo = sendCommandLocked("ATZ")
                sendCommandLocked("ATE0")
                sendCommandLocked("ATL0")
                sendCommandLocked("ATS0")
                sendCommandLocked("ATH0")
                sendCommandLocked("ATSP0")
            }

            Result.success(atzInfo)
        } catch (e: Exception) {
            Log.e(TAG, "Connection failed: ${e.message}", e)
            close()
            Result.failure(e)
        }
    }

    override fun startMonitoring(intervalMs: Long) {
        if (pollingJob?.isActive == true) return

        pollingJob?.cancel()
        pollingJob = repositoryScope.launch {
            try {
                while (isActive) {
                    val pair = pollAllMetricsWithDelay()
                    if (pair != null) {
                        val (metrics, delayMs) = pair
                        _metricsFlow.value = metrics?.copy(communicationDelayMs = delayMs)
                    } else {
                        _metricsFlow.value = ObdMetrics()
                        if (!isConnected()) break
                    }
                    delay(intervalMs)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error in monitoring loop", e)
            } finally {
                if (!isActive) close()
            }
        }
    }

    override fun stopMonitoring() {
        pollingJob?.cancel()
    }

    private suspend fun pollAllMetricsWithDelay(): Pair<ObdMetrics?, Long?>? = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        try {
            val speed = getSpeed()
            val rpm = getRPM()
            val fuelLevel = getFuelLevel()
            val coolantTemp = getCoolantTemperature()
            val fuelRate = getFuelRate()

            val metrics = ObdMetrics(
                speed = speed,
                rpm = rpm,
                fuelLevel = fuelLevel,
                coolantTemperature = coolantTemp,
                fuelRate = fuelRate
            )
            val delay = System.currentTimeMillis() - startTime
            Pair(metrics, delay)
        } catch (e: Exception) {
            null
        }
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

    private suspend fun <T> runCommand(block: suspend () -> T?): T? = withContext(Dispatchers.IO) {
        if (!isConnected()) return@withContext null
        socketMutex.withLock {
            try {
                block()
            } catch (e: Exception) {
                null
            }
        }
    }

    private fun sendCommandLocked(command: String): String {
        return try {
            val outputStream = socket?.outputStream ?: return ""
            outputStream.write((command + "\r").toByteArray())
            outputStream.flush()
            readResponse()
        } catch (e: IOException) {
            ""
        }
    }

    private fun readResponse(): String {
        val inputStream = socket?.inputStream ?: return ""
        val res = StringBuilder()
        val startTime = System.currentTimeMillis()
        val timeout = 2000L

        try {
            while (System.currentTimeMillis() - startTime < timeout) {
                if (inputStream.available() > 0) {
                    val b = inputStream.read()
                    if (b == -1) break
                    val c = b.toChar()
                    if (c == '>') break
                    res.append(c)
                } else {
                    Thread.sleep(10)
                }
            }
            return res.toString().trim()
        } catch (e: Exception) {
            return ""
        }
    }

    override fun close() {
        pollingJob?.cancel()
        try {
            socket?.close()
        } catch (e: IOException) {
            // ignored
        } finally {
            socket = null
            atzInfo = "Disconnected"
            _metricsFlow.value = null
        }
    }
}
