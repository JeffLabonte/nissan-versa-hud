package com.jefflabonte.versa_hud

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VersahudViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private class MockObdManager : ObdManager() {
        var connected = false
        var mockAtz = "MOCK_ATZ"
        var mockSpeed: Int? = 60
        var mockRpm: Int? = 2000
        var mockCoolant: String? = "90.0 °C"
        var mockFuelRate: String = "5.0 L/h"

        override fun isConnected() = connected
        override fun getAtzInfo() = mockAtz
        override suspend fun getSpeed() = mockSpeed
        override suspend fun getRPM() = mockRpm
        override suspend fun getCoolantTemperature() = mockCoolant
        override suspend fun getFuelRate() = mockFuelRate
        override suspend fun connect(device: android.bluetooth.BluetoothDevice) = Result.success(mockAtz)
        override fun close() { connected = false }
    }

    private class MockSettingsRepository : SettingsRepository {
        override val lastDeviceAddress: Flow<String?> = emptyFlow()
        var savedAddress: String? = null
        override suspend fun saveLastDeviceAddress(address: String) {
            savedAddress = address
        }
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialState() = runTest {
        val vm = VersahudViewModel(MockObdManager(), MockSettingsRepository(), null, startLoop = false)
        val state = vm.uiState.value
        assertEquals(AppDestinations.CONNECT, state.currentDestination)
        assertFalse(state.isConnected)
        assertEquals(0.0, state.accumulatedDistanceKm, 0.001)
        assertTrue(state.showNav)
    }

    @Test
    fun testSetDestination() = runTest {
        val vm = VersahudViewModel(MockObdManager(), MockSettingsRepository(), null, startLoop = false)
        vm.setDestination(AppDestinations.DASHBOARD)
        assertEquals(AppDestinations.DASHBOARD, vm.uiState.value.currentDestination)
        assertTrue(vm.uiState.value.showNav) // showNav should be true when destination is set
    }

    @Test
    fun testToggleNav() = runTest {
        val vm = VersahudViewModel(MockObdManager(), MockSettingsRepository(), null, startLoop = false)
        assertTrue(vm.uiState.value.showNav)
        vm.toggleNav()
        assertFalse(vm.uiState.value.showNav)
        vm.toggleNav()
        assertTrue(vm.uiState.value.showNav)
    }

    @Test
    fun testHideNav() = runTest {
        val vm = VersahudViewModel(MockObdManager(), MockSettingsRepository(), null, startLoop = false)
        vm.hideNav()
        assertFalse(vm.uiState.value.showNav)
    }

    @Test
    fun testResetTripMetrics() = runTest {
        val vm = VersahudViewModel(MockObdManager(), MockSettingsRepository(), null, startLoop = false)
        // Note: accumulatedDistanceKm is part of resetTripMetrics
        vm.resetTripMetrics()
        assertEquals(0.0, vm.uiState.value.accumulatedDistanceKm, 0.001)
        assertEquals(0.0, vm.uiState.value.tripData.distanceKm, 0.001)
    }
}
