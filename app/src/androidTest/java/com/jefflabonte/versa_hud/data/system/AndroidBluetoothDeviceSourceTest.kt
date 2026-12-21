package com.jefflabonte.versa_hud.data.system

import android.Manifest
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class AndroidBluetoothDeviceSourceTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val source = AndroidBluetoothDeviceSource(context)

    @Test
    fun revokedConnectPermissionHidesAdapterStateAndDevices() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        var connectPermissionGranted = true
        val permissionContext = object : ContextWrapper(context) {
            override fun checkSelfPermission(permission: String): Int {
                if (
                    permission == Manifest.permission.BLUETOOTH_CONNECT &&
                    !connectPermissionGranted
                ) {
                    return PackageManager.PERMISSION_DENIED
                }
                return super.checkSelfPermission(permission)
            }
        }
        val permissionSource = AndroidBluetoothDeviceSource(permissionContext)

        connectPermissionGranted = false

        check(!permissionSource.isEnabled())
        check(permissionSource.pairedDevices().isEmpty())
    }

    @Test
    fun disabledAdapterIsReportedAndCanRecover() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        ensureConnectPermission()
        assumeTrue(source.isEnabled())

        try {
            executeShellCommand("svc bluetooth disable")
            waitForAdapterState(enabled = false)
            check(!source.isEnabled())
        } finally {
            executeShellCommand("svc bluetooth enable")
            waitForAdapterState(enabled = true)
        }
    }

    private fun ensureConnectPermission() {
        instrumentation.uiAutomation.grantRuntimePermission(
            context.packageName,
            Manifest.permission.BLUETOOTH_CONNECT
        )
        check(
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    private fun waitForAdapterState(enabled: Boolean) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        while (System.nanoTime() < deadline) {
            if (source.isEnabled() == enabled) return
            Thread.sleep(100)
        }
        check(source.isEnabled() == enabled)
    }

    private fun executeShellCommand(command: String) {
        instrumentation.uiAutomation.executeShellCommand(command)
    }
}
