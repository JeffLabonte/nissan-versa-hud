package com.jefflabonte.versa_hud

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID

open class ObdManager {
    private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private var socket: BluetoothSocket? = null
    private var atzInfo: String = "Not Connected"

    open fun getAtzInfo(): String = atzInfo

    open fun isConnected(): Boolean {
        return socket?.isConnected == true
    }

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
        parseSpeedFromResponse(sendCommand("010D"))
    }

    open suspend fun getRPM(): Int? = withContext(Dispatchers.IO) {
        parseRpmFromResponse(sendCommand("010C"))
    }

    open suspend fun getFuelLevel(): Float? = withContext(Dispatchers.IO) {
        parseFuelLevelFromResponse(sendCommand("012F"))
    }

    open suspend fun getCoolantTemperature(): String? = withContext(Dispatchers.IO) {
        parseCoolantTemperatureFromResponse(sendCommand("0114"))
    }

    open suspend fun getFuelRate(): String = withContext(Dispatchers.IO) {
        val response = sendCommand("015E")
        if (response.contains("415E")) {
            try {
                val clean = response.replace(" ", "").replace("\r", "").replace("\n", "")
                val index = clean.indexOf("415E")
                val a = clean.substring(index + 4, index + 6).toInt(16)
                val b = clean.substring(index + 6, index + 8).toInt(16)
                val rate = (256 * a + b) / 20.0
                java.util.Locale.US.let { String.format(it, "%.1f L/h", rate) }
            } catch (_: Exception) {
                "Parse Error"
            }
        } else {
            "Not Supported"
        }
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
            for (i in 1..50) {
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

    open fun close() {
        try {
            socket?.close()
            socket = null
        } catch (e: IOException) {
            Log.w("ObdManager", "Error while closing socket", e)
        }
    }
}
