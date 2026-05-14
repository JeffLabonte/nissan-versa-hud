package com.jefflabonte.versa_hud

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale
import java.util.UUID

open class ObdManager {
    private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private var socket: BluetoothSocket? = null
    private var atzInfo: String = "Not Connected"

    open fun getAtzInfo(): String = atzInfo

    @SuppressLint("MissingPermission")
    open suspend fun connect(device: BluetoothDevice): Result<String> = withContext(Dispatchers.IO) {
        try {
            socket = device.createRfcommSocketToServiceRecord(sppUuid)
            socket?.connect()
            
            // Send ATZ to reset the device and get info
            atzInfo = sendCommand("ATZ")
            // Echo off to simplify parsing
            sendCommand("ATE0")
            
            Log.d("ObdManager", "Init Response (ATZ): $atzInfo")
            
            Result.success(atzInfo)
        } catch (e: Exception) {
            Log.e("ObdManager", "Connection failed", e)
            close()
            Result.failure(e)
        }
    }

    open suspend fun getSpeed(): Int? = withContext(Dispatchers.IO) {
        val response = sendCommand("010D")
        parseSpeedResponse(response)
    }

    open suspend fun getRPM(): Int? = withContext(Dispatchers.IO) {
        val response = sendCommand("010C")
        parseRPMResponse(response)
    }

    open suspend fun getFuelLevel(): Float? = withContext(Dispatchers.IO) {
        val response = sendCommand("012F")
        parseFuelLevelResponse(response)
    }

    open suspend fun getFuelRate(): String = withContext(Dispatchers.IO) {
        // 01 5E is Fuel Rate (L/h)
        val response = sendCommand("015E")
        if (response.contains("415E")) {
            try {
                val clean = response.replace(" ", "").replace("\r", "").replace("\n", "")
                val index = clean.indexOf("415E")
                // Expected format: 41 5E A B -> rate = (256*A + B) / 20
                val a = clean.substring(index + 4, index + 6).toInt(16)
                val b = clean.substring(index + 6, index + 8).toInt(16)
                val rate = (256 * a + b) / 20.0
                String.format(Locale.US, "%.1f L/h", rate)
            } catch (_: Exception) {
                "Parse Error"
            }
        } else {
            "Not Supported"
        }
    }

    private fun parseSpeedResponse(response: String): Int? {
        val clean = response.replace(" ", "").replace("\r", "").replace("\n", "")
        return if (clean.contains("410D")) {
            try {
                val index = clean.indexOf("410D")
                val hexValue = clean.substring(index + 4, index + 6)
                hexValue.toInt(16)
            } catch (e: Exception) {
                Log.e("ObdManager", "Failed to parse speed: $response", e)
                null
            }
        } else {
            Log.w("ObdManager", "Unexpected speed response: $response")
            null
        }
    }

    private fun parseRPMResponse(response: String): Int? {
        val clean = response.replace(" ", "").replace("\r", "").replace("\n", "")
        return if (clean.contains("410C")) {
            try {
                val index = clean.indexOf("410C")
                val a = clean.substring(index + 4, index + 6).toInt(16)
                val b = clean.substring(index + 6, index + 8).toInt(16)
                (a * 256 + b) / 4
            } catch (_: Exception) {
                null
            }
        } else null
    }

    private fun parseFuelLevelResponse(response: String): Float? {
        val clean = response.replace(" ", "").replace("\r", "").replace("\n", "")
        return if (clean.contains("412F")) {
            try {
                val index = clean.indexOf("412F")
                val a = clean.substring(index + 4, index + 6).toInt(16)
                a * 100f / 255f
            } catch (_: Exception) {
                null
            }
        } else null
    }

    private fun sendCommand(command: String): String {
        return try {
            val outputStream = socket?.outputStream
            outputStream?.write((command + "\r").toByteArray())
            outputStream?.flush()
            
            readResponse()
        } catch (e: IOException) {
            Log.e("ObdManager", "Error sending command: $command", e)
            ""
        }
    }

    private fun readResponse(): String {
        val inputStream = socket?.inputStream ?: return ""
        val res = StringBuilder()
        var b: Int
        try {
            while (true) {
                b = inputStream.read()
                if (b == -1 || b.toChar() == '>') {
                    break
                }
                res.append(b.toChar())
            }
        } catch (e: IOException) {
            Log.e("ObdManager", "Error reading response", e)
        }
        return res.toString().trim()
    }

    open fun isConnected(): Boolean = socket?.isConnected ?: false

    open fun close() {
        try {
            socket?.close()
            socket = null
        } catch (e: IOException) {
            Log.e("ObdManager", "Error closing socket", e)
        }
    }
}
