package com.jefflabonte.versa_hud

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import android.bluetooth.BluetoothDevice

// Fake implementations to test ViewModel behavior without Android framework
class TestObdManager : ObdManager() {
  private var connected = false
  private var atz = ""
  override suspend fun connect(device: BluetoothDevice): Result<String> {
    connected = true
    atz = "TEST_ATZ"
    return Result.success(atz)
  }
  override fun isConnected(): Boolean = connected
  override fun close() { connected = false }
  override fun getAtzInfo(): String = atz
}

open class TestSettingsRepository : SettingsRepository(object : android.content.Context() {}) {
  override val lastDeviceAddress = kotlinx.coroutines.flow.flowOf<String?>(null)
  override suspend fun saveLastDeviceAddress(address: String) {}
}

class VersahudViewModelUnitTest {
  @Test
  fun connectAndDisconnect_updatesState() = runBlocking {
    val obd = TestObdManager()
    val settings = TestSettingsRepository()
    val vm = VersahudViewModel(obd, settings, null, startLoop = false)

    // initial
    assertFalse(vm.uiState.value.isConnected)

    // simulate connect
    val fakeDevice = object : BluetoothDevice() {}
    vm.connectToDevice(fakeDevice)

    // after connect (connectToDevice launches coroutine; wait briefly)
    Thread.sleep(200)
    assertTrue(vm.uiState.value.isConnected)
    assertEquals("TEST_ATZ", vm.uiState.value.atzInfo)
    assertEquals(AppDestinations.SPEED, vm.uiState.value.currentDestination)
    assertNotNull(vm.uiState.value.connectedDeviceName)

    // disconnect
    vm.disconnect()
    assertFalse(vm.uiState.value.isConnected)
    assertNull(vm.uiState.value.connectedDeviceName)
    assertEquals(AppDestinations.CONNECT, vm.uiState.value.currentDestination)
  }

  @Test
  fun navControls_setToggleHide() {
    val obd = TestObdManager()
    val settings = TestSettingsRepository()
    val vm = VersahudViewModel(obd, settings, null, startLoop = false)

    vm.setDestination(AppDestinations.FUEL)
    assertEquals(AppDestinations.FUEL, vm.uiState.value.currentDestination)

    vm.toggleNav()
    assertFalse(vm.uiState.value.showNav)
    vm.hideNav()
    assertFalse(vm.uiState.value.showNav)
  }
}
