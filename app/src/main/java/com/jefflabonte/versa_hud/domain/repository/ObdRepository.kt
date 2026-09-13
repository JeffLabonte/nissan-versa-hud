package com.jefflabonte.versa_hud.domain.repository

import android.bluetooth.BluetoothDevice
import com.jefflabonte.versa_hud.domain.model.ObdMetrics
import kotlinx.coroutines.flow.StateFlow

interface ObdRepository {
    val metricsFlow: StateFlow<ObdMetrics?>
    suspend fun connect(device: BluetoothDevice): Result<String>
    fun startMonitoring(intervalMs: Long = 2000)
    fun stopMonitoring()
    fun isConnected(): Boolean
    fun getAtzInfo(): String

    /**
     * Cancels polling and closes the socket. Suspend-safe: blocking close
     * is dispatched to the IO dispatcher internally.
     */
    suspend fun close()
}
