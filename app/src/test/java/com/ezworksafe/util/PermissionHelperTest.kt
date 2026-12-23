// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.util

import android.Manifest
import android.os.Build
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.S])
class PermissionHelperTest {

    @Test
    fun `required runtime permissions include BLUETOOTH_CONNECT on API 31+`() {
        val result = PermissionHelper.getRequiredRuntimePermissions(Build.VERSION_CODES.S)
        assertEquals(
            listOf(
                Manifest.permission.CAMERA,
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.BLUETOOTH_CONNECT
            ),
            result
        )
    }

    @Test
    fun `required runtime permissions are CAMERA and RECORD_AUDIO pre-31`() {
        assertEquals(
            listOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO),
            PermissionHelper.getRequiredRuntimePermissions(Build.VERSION_CODES.R)
        )
    }

    @Test
    fun `required runtime permissions cannot be modified`() {
        assertThrows(UnsupportedOperationException::class.java) {
            @Suppress("UNCHECKED_CAST")
            (PermissionHelper.REQUIRED_RUNTIME_PERMISSIONS as MutableList<String>)
                .add("android.permission.ADDED")
        }
    }

    @Test
    fun `areRuntimePermissionsGranted returns true when all permissions granted`() {
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app).grantPermissions(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.BLUETOOTH_CONNECT
        )
        assertTrue(PermissionHelper.areRuntimePermissionsGranted(app))
    }

    @Test
    fun `areRuntimePermissionsGranted returns false when camera denied`() {
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app).grantPermissions(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.BLUETOOTH_CONNECT
        )
        assertFalse(PermissionHelper.areRuntimePermissionsGranted(app))
    }

    @Test
    fun `areRuntimePermissionsGranted returns false when audio denied`() {
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app).grantPermissions(
            Manifest.permission.CAMERA,
            Manifest.permission.BLUETOOTH_CONNECT
        )
        assertFalse(PermissionHelper.areRuntimePermissionsGranted(app))
    }

    @Test
    fun `areRuntimePermissionsGranted respects sdk parameter`() {
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app).grantPermissions(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        )
        assertTrue(PermissionHelper.areRuntimePermissionsGranted(app, Build.VERSION_CODES.R))
        assertFalse(PermissionHelper.areRuntimePermissionsGranted(app, Build.VERSION_CODES.S))
    }

    @Test
    fun `deniedPermissionsMessage names a single denied permission`() {
        val app = RuntimeEnvironment.getApplication()
        assertEquals(
            "Permission denied: Camera. Sensor status may be unavailable.",
            PermissionHelper.deniedPermissionsMessage(app, setOf(Manifest.permission.CAMERA))
        )
    }

    @Test
    fun `deniedPermissionsMessage names multiple denied permissions`() {
        val app = RuntimeEnvironment.getApplication()
        val previousLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.US)
            assertEquals(
                "Permissions denied: Bluetooth, Camera, and Microphone. Sensor status may be unavailable.",
                PermissionHelper.deniedPermissionsMessage(
                    app,
                    setOf(
                        Manifest.permission.CAMERA,
                        Manifest.permission.RECORD_AUDIO,
                        Manifest.permission.BLUETOOTH_CONNECT
                    )
                )
            )
        } finally {
            Locale.setDefault(previousLocale)
        }
    }

    @Test
    fun `deniedPermissionsMessage is empty when nothing was denied`() {
        val app = RuntimeEnvironment.getApplication()
        assertEquals("", PermissionHelper.deniedPermissionsMessage(app, emptySet()))
    }

    @Test
    fun `deniedPermissionsMessage falls back to the permission suffix`() {
        val app = RuntimeEnvironment.getApplication()
        assertEquals(
            "Permission denied: CUSTOM_PERMISSION. Sensor status may be unavailable.",
            PermissionHelper.deniedPermissionsMessage(
                app,
                setOf("android.permission.CUSTOM_PERMISSION")
            )
        )
    }
}
