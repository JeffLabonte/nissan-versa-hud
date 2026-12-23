package com.jefflabonte.versa_hud

import android.Manifest
import android.os.Build
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Test

class MainActivityTest {

    @Test
    fun `Android 12 and newer requires only Bluetooth connect`() {
        assertArrayEquals(
            arrayOf(Manifest.permission.BLUETOOTH_CONNECT),
            requiredPermissions(Build.VERSION_CODES.S)
        )
        assertArrayEquals(
            arrayOf(Manifest.permission.BLUETOOTH_CONNECT),
            requiredPermissions(Build.VERSION_CODES.TIRAMISU)
        )
    }

    @Test
    fun `pre Android 12 requires no runtime permissions`() {
        assertArrayEquals(emptyArray(), requiredPermissions(Build.VERSION_CODES.R))
        assertArrayEquals(emptyArray(), requiredPermissions(Build.VERSION_CODES.Q))
    }
}
