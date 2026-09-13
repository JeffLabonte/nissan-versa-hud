package com.jefflabonte.versa_hud.domain.usecase

import android.bluetooth.BluetoothDevice
import com.jefflabonte.versa_hud.domain.repository.ObdRepository
import com.jefflabonte.versa_hud.domain.repository.SettingsRepository
import com.jefflabonte.versa_hud.domain.system.BluetoothDeviceSource
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ManageConnectionUseCaseTest {

    private val obdRepository: ObdRepository = mockk(relaxed = true)
    private val settingsRepository: SettingsRepository = mockk(relaxed = true)
    private val deviceSource: BluetoothDeviceSource = mockk(relaxed = true)
    private val useCase = ManageConnectionUseCase(obdRepository, settingsRepository, deviceSource)

    private val device: BluetoothDevice = mockk {
        every { address } returns "AA:BB:CC:DD:EE:FF"
    }

    @Test
    fun `successful connect is persisted as last device`() = runTest {
        coEvery { obdRepository.connect(device) } returns Result.success("ATZ OK")

        val result = useCase.connect(device)

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { settingsRepository.saveLastDeviceAddress("AA:BB:CC:DD:EE:FF") }
    }

    @Test
    fun `failed connect does not overwrite last device`() = runTest {
        coEvery { obdRepository.connect(device) } returns Result.failure(Exception("nope"))

        val result = useCase.connect(device)

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { settingsRepository.saveLastDeviceAddress(any()) }
    }

    @Test
    fun `getSavedDevice resolves stored address`() = runTest {
        every { settingsRepository.lastDeviceAddress } returns MutableStateFlow("AA:BB:CC:DD:EE:FF")
        every { deviceSource.getRemoteDevice("AA:BB:CC:DD:EE:FF") } returns device

        assertEquals(device, useCase.getSavedDevice())
    }

    @Test
    fun `getSavedDevice returns null when nothing stored`() = runTest {
        every { settingsRepository.lastDeviceAddress } returns MutableStateFlow(null)

        assertNull(useCase.getSavedDevice())
    }

    @Test
    fun `getSavedDevice returns null for unknown address`() = runTest {
        every { settingsRepository.lastDeviceAddress } returns MutableStateFlow("XX:XX")
        every { deviceSource.getRemoteDevice("XX:XX") } returns null

        assertNull(useCase.getSavedDevice())
    }

    @Test
    fun `delegates passthrough calls`() = runTest {
        every { obdRepository.isConnected() } returns true
        every { obdRepository.getAtzInfo() } returns "ATZ OK"

        assertTrue(useCase.isConnected())
        assertEquals("ATZ OK", useCase.getAtzInfo())

        useCase.close()
        coVerify(exactly = 1) { obdRepository.close() }
    }
}
