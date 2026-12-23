package com.jefflabonte.versa_hud.data.repository

import android.bluetooth.BluetoothDevice
import app.cash.turbine.test
import com.jefflabonte.versa_hud.data.bluetooth.ObdSocket
import com.jefflabonte.versa_hud.data.bluetooth.ObdSocketFactory
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class BluetoothObdRepositoryTest {

    private lateinit var socket: FakeObdSocket
    private val device: BluetoothDevice = mockk {
        every { address } returns "AA:BB:CC:DD:EE:FF"
    }
    private val testDispatcher = StandardTestDispatcher()

    private fun createRepository(scope: CoroutineScope): BluetoothObdRepository {
        socket = FakeObdSocket()
        val factory = object : ObdSocketFactory {
            override fun create(device: BluetoothDevice, serviceRecord: UUID): ObdSocket = socket
        }
        return BluetoothObdRepository(
            socketFactory = factory,
            repositoryScope = scope,
            ioDispatcher = testDispatcher as CoroutineDispatcher
        )
    }

    /**
     * Plain scope tied to the test scheduler: the polling loop runs under
     * bounded [advanceTimeBy] windows instead of the test's backgroundScope,
     * which is only pumped when the test body suspends.
     */
    private fun monitoringScope(): CoroutineScope = CoroutineScope(SupervisorJob() + testDispatcher)

    @Test
    fun `connect sends init sequence and reports ATZ info`() = runTest(testDispatcher) {
        val repository = createRepository(monitoringScope())
        socket.respond("ATZ", "ELM327 v1.5")
        listOf("ATE0", "ATL0", "ATS0", "ATH0", "ATSP0").forEach { socket.respond(it, "OK") }

        val result = repository.connect(device)
        advanceUntilIdle()
        monitoringScope().cancel()

        assertTrue(result.isSuccess)
        assertEquals("ELM327 v1.5", result.getOrNull())
        assertEquals("ELM327 v1.5", repository.getAtzInfo())
        assertTrue(socket.connected)
        assertEquals(
            listOf("ATZ", "ATE0", "ATL0", "ATS0", "ATH0", "ATSP0"),
            socket.writtenCommands
        )
    }

    @Test
    fun `connect failure closes socket and returns failure`() = runTest(testDispatcher) {
        val repository = createRepository(monitoringScope())
        socket.connectFails = true

        val result = repository.connect(device)
        advanceUntilIdle()

        assertTrue(result.isFailure)
        assertEquals(1, socket.closeCount)
        assertFalse(repository.isConnected())
        assertNull(repository.metricsFlow.value)
    }

    @Test
    fun `startMonitoring emits parsed metrics for each poll cycle`() = runTest(testDispatcher) {
        val scope = monitoringScope()
        val repository = createRepository(scope)
        socket.connected = true
        // Establish the connection first so the repository holds a live socket.
        socket.respond("ATZ", "ELM327 v1.5")
        listOf("ATE0", "ATL0", "ATS0", "ATH0", "ATSP0").forEach { socket.respond(it, "OK") }
        repository.connect(device)
        advanceUntilIdle()

        socket.respond("010D", "410D3C") // speed 60
        socket.respond("010C", "410C1AF8") // rpm 1726
        socket.respond("012F", "412FFF") // fuel 100%
        socket.respond("0105", "410582") // coolant 90C
        socket.respond("015E", "415E0100") // fuel rate 12.8 L/h

        repository.startMonitoring(intervalMs = 1000L)
        advanceTimeBy(500L) // one poll cycle, before the next scheduled delay

        repository.metricsFlow.test {
            val metrics = awaitItem()!!
            assertEquals(60, metrics.speed)
            assertEquals(1726, metrics.rpm)
            assertEquals(100f, metrics.fuelLevel!!, 0.1f)
            assertEquals(90, metrics.coolantTemperature)
            assertEquals(12.8, metrics.fuelRate!!, 0.001)
        }

        scope.cancel()
    }

    @Test
    fun `startMonitoring emits repeated equal-valued snapshots`() = runTest(testDispatcher) {
        val scope = monitoringScope()
        val repository = createRepository(scope)
        socket.connected = true
        socket.respond("ATZ", "ELM327 v1.5")
        listOf("ATE0", "ATL0", "ATS0", "ATH0", "ATSP0").forEach { socket.respond(it, "OK") }
        repository.connect(device)
        advanceUntilIdle()

        listOf(
            "010D" to "410D3C",
            "010C" to "410C1AF8",
            "012F" to "412FFF",
            "0105" to "410582",
            "015E" to "415E0100"
        ).forEach { (command, response) -> socket.respond(command, response) }

        repository.startMonitoring(intervalMs = 1000L)
        advanceTimeBy(500L)

        repository.metricsFlow.test {
            val first = awaitItem()!!
            advanceTimeBy(1000L)
            val second = awaitItem()!!

            assertEquals(first.speed, second.speed)
            assertEquals(first.rpm, second.rpm)
            assertTrue(second.sampleSequence > first.sampleSequence)
        }

        scope.cancel()
    }

    @Test
    fun `stopMonitoring stops polling but keeps the socket open`() = runTest(testDispatcher) {
        val scope = monitoringScope()
        val repository = createRepository(scope)
        socket.connected = true
        // Establish the connection first so the repository holds a live socket.
        socket.respond("ATZ", "ELM327 v1.5")
        listOf("ATE0", "ATL0", "ATS0", "ATH0", "ATSP0").forEach { socket.respond(it, "OK") }
        repository.connect(device)
        advanceUntilIdle()

        listOf(
            "010D" to "410D3C",
            "010C" to "410C1AF8",
            "012F" to "412FFF",
            "0105" to "410582",
            "015E" to "415E0100"
        ).forEach { (cmd, resp) -> socket.respond(cmd, resp) }

        repository.startMonitoring(intervalMs = 1000L)
        advanceTimeBy(500L)

        repository.stopMonitoring()
        advanceTimeBy(10_000L)

        // Exactly one full poll cycle happened (6 init + 5 PID commands); socket untouched.
        assertEquals(11, socket.writtenCommands.size)
        assertEquals(0, socket.closeCount)
        assertTrue(repository.isConnected())

        scope.cancel()
    }

    @Test
    fun `polling loop stops when the socket disconnects`() = runTest(testDispatcher) {
        val scope = monitoringScope()
        val repository = createRepository(scope)
        socket.connected = true
        // Establish the connection first so the repository holds a live socket.
        socket.respond("ATZ", "ELM327 v1.5")
        listOf("ATE0", "ATL0", "ATS0", "ATH0", "ATSP0").forEach { socket.respond(it, "OK") }
        repository.connect(device)
        advanceUntilIdle()

        listOf(
            "010D" to "410D3C",
            "010C" to "410C1AF8",
            "012F" to "412FFF",
            "0105" to "410582",
            "015E" to "415E0100"
        ).forEach { (cmd, resp) -> socket.respond(cmd, resp) }

        repository.startMonitoring(intervalMs = 1000L)
        advanceTimeBy(500L)

        // Adapter drops the link mid-session; the next cycle detects it and exits.
        socket.connected = false
        advanceTimeBy(5_000L)

        // Poll #2 sends no commands (link down) — 6 init + 5 PID from poll #1 only.
        assertEquals(11, socket.writtenCommands.size)
        assertEquals(0, socket.closeCount)

        scope.cancel()
    }

    @Test
    fun `close cancels polling, closes socket and clears the metrics flow`() =
        runTest(testDispatcher) {
            val scope = monitoringScope()
            val repository = createRepository(scope)
            socket.connected = true
        // Establish the connection first so the repository holds a live socket.
        socket.respond("ATZ", "ELM327 v1.5")
        listOf("ATE0", "ATL0", "ATS0", "ATH0", "ATSP0").forEach { socket.respond(it, "OK") }
        repository.connect(device)
        advanceUntilIdle()

            socket.respond("010D", "410D3C")
            socket.respond("010C", "410C1AF8")
            socket.respond("012F", "412FFF")
            socket.respond("0105", "410582")
            socket.respond("015E", "415E0100")
            repository.startMonitoring(intervalMs = 1000L)
            advanceTimeBy(500L)

            repository.close()
            advanceUntilIdle()

            assertEquals(1, socket.closeCount)
            assertFalse(repository.isConnected())
            assertEquals("Disconnected", repository.getAtzInfo())
            assertNull(repository.metricsFlow.value)

            scope.cancel()
        }

    @Test
    fun `isConnected is false before any connection`() = runTest(testDispatcher) {
        val repository = createRepository(monitoringScope())
        assertFalse(repository.isConnected())
        assertEquals("Not Connected", repository.getAtzInfo())
    }

    @Test
    fun `oversized response is rejected`() = runTest(testDispatcher) {
        val scope = monitoringScope()
        val repository = createRepository(scope)
        socket.connected = true
        socket.respond("ATZ", "A".repeat(4097))
        listOf("ATE0", "ATL0", "ATS0", "ATH0", "ATSP0").forEach { socket.respond(it, "OK") }

        val result = repository.connect(device)

        assertTrue(result.isSuccess)
        assertEquals("", result.getOrNull())
        scope.cancel()
    }

    @Test
    fun `polling failure clears metrics and closes socket`() = runTest(testDispatcher) {
        val scope = monitoringScope()
        val repository = createRepository(scope)
        socket.connected = true
        socket.respond("ATZ", "ELM327 v1.5")
        listOf("ATE0", "ATL0", "ATS0", "ATH0", "ATSP0").forEach { socket.respond(it, "OK") }
        repository.connect(device)
        advanceUntilIdle()

        socket.throwOnAvailable = true
        repository.startMonitoring(intervalMs = 1000L)
        advanceUntilIdle()

        assertEquals(1, socket.closeCount)
        assertFalse(repository.isConnected())
        assertNull(repository.metricsFlow.value)
        scope.cancel()
    }

    @Test
    fun `partial and command-like adapter responses cannot inject extra commands`() =
        runTest(testDispatcher) {
            val scope = monitoringScope()
            val repository = createRepository(scope)
            socket.connected = true
            socket.respond("ATZ", "ELM327 v1.5")
            listOf("ATE0", "ATL0", "ATS0", "ATH0", "ATSP0").forEach {
                socket.respond(it, "OK")
            }
            repository.connect(device)
            advanceUntilIdle()

            socket.respond("010D", "410D3C\rATZ\r010C")
            socket.respond("010C", "NO DATA")
            socket.respond("012F", "NO DATA")
            socket.respond("0105", "NO DATA")
            socket.respond("015E", "NO DATA")
            repository.startMonitoring(intervalMs = 1000L)
            advanceTimeBy(500L)

            val metrics = repository.metricsFlow.value!!
            assertEquals(60, metrics.speed)
            assertNull(metrics.rpm)
            assertNull(metrics.fuelLevel)
            assertNull(metrics.coolantTemperature)
            assertNull(metrics.fuelRate)
            assertEquals(
                listOf("ATZ", "ATE0", "ATL0", "ATS0", "ATH0", "ATSP0") +
                    listOf("010D", "010C", "012F", "0105", "015E"),
                socket.writtenCommands
            )

            scope.cancel()
        }
}

private class FakeObdSocket : ObdSocket {
    var connected = false
    var connectFails = false
    var closeCount = 0
    val writtenCommands = mutableListOf<String>()

    private val responsesByCommand = mutableMapOf<String, String>()
    private val readBuffer = ArrayDeque<Int>()
    var throwOnAvailable = false

    fun respond(command: String, response: String) {
        responsesByCommand[command] = response
    }

    override val isConnected: Boolean get() = connected

    override fun connect() {
        if (connectFails) throw IOException("connection refused")
        connected = true
    }

    override fun close() {
        closeCount++
        connected = false
    }

    override fun write(data: ByteArray) {
        val command = data.decodeToString().trimEnd('\r')
        writtenCommands += command
        responsesByCommand[command]?.let { response ->
            (response + ">").forEach { readBuffer.add(it.code) }
        }
    }

    override fun available(): Int {
        if (throwOnAvailable) throw IllegalStateException("unexpected socket failure")
        return readBuffer.size
    }

    override fun read(): Int = if (readBuffer.isEmpty()) -1 else readBuffer.removeFirst()
}
