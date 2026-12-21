package com.jefflabonte.versa_hud.data.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import java.io.IOException
import java.util.UUID
import javax.inject.Inject

/**
 * Seam over [BluetoothSocket] so the OBD repository can be unit tested
 * without real Bluetooth hardware.
 */
interface ObdSocket {
    val isConnected: Boolean
    fun connect()
    fun close()

    /** Writes [data] and flushes the stream. */
    fun write(data: ByteArray)

    /** Number of bytes immediately available for reading. */
    fun available(): Int

    /** Blocking read of a single byte; returns -1 on end of stream. */
    fun read(): Int
}

/** Creates [ObdSocket] instances for a given remote device. */
interface ObdSocketFactory {
    fun create(device: BluetoothDevice, serviceRecord: UUID): ObdSocket
}

class BluetoothObdSocketFactory @Inject constructor() : ObdSocketFactory {

    @SuppressLint("MissingPermission")
    override fun create(device: BluetoothDevice, serviceRecord: UUID): ObdSocket =
        BluetoothObdSocket(device.createRfcommSocketToServiceRecord(serviceRecord))
}

private class BluetoothObdSocket(private val socket: BluetoothSocket) : ObdSocket {
    override val isConnected: Boolean get() = socket.isConnected

    override fun connect() {
        try {
            socket.connect()
        } catch (e: SecurityException) {
            throw IOException("Bluetooth permission denied", e)
        }
    }

    override fun close() {
        socket.close()
    }

    override fun write(data: ByteArray) {
        val output = socket.outputStream
        output.write(data)
        output.flush()
    }

    override fun available(): Int = socket.inputStream.available()

    override fun read(): Int = socket.inputStream.read()
}
