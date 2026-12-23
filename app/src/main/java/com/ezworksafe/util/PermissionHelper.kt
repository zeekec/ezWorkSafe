// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.icu.text.ListFormatter
import android.os.Build
import androidx.core.content.ContextCompat
import com.ezworksafe.R
import java.util.Collections

/** Determines which runtime permissions this app requires and whether they're granted. */
object PermissionHelper {

    /** Lazily computed read-only list of permissions to request at runtime. */
    val REQUIRED_RUNTIME_PERMISSIONS: List<String> by lazy {
        Collections.unmodifiableList(getRequiredRuntimePermissions())
    }

    /**
     * Returns the set of runtime permissions for the given SDK level.
     *
     * - [CAMERA] and [RECORD_AUDIO] are always required (for Mic/Cam access checks).
     * - [BLUETOOTH_CONNECT] is added on API 31+ for Bluetooth status queries.
     */
    fun getRequiredRuntimePermissions(sdk: Int = Build.VERSION.SDK_INT): List<String> {
        val permissions = mutableListOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        )
        if (sdk >= Build.VERSION_CODES.S) {
            permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
        }
        return permissions
    }

    /** Returns `true` when all runtime permissions are currently granted. */
    fun areRuntimePermissionsGranted(context: Context): Boolean =
        areRuntimePermissionsGranted(context, Build.VERSION.SDK_INT)

    /** Returns `true` when all runtime permissions for [sdk] are currently granted. */
    fun areRuntimePermissionsGranted(context: Context, sdk: Int): Boolean {
        return getRequiredRuntimePermissions(sdk).all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    /** Builds a user-facing message naming the runtime permissions in [denied]. */
    fun deniedPermissionsMessage(context: Context, denied: Set<String>): String {
        if (denied.isEmpty()) return ""
        val names = denied.map { permissionName(context, it) }.sorted()
        return if (names.size == 1) {
            context.getString(R.string.permission_denied_single, names.first())
        } else {
            context.getString(
                R.string.permission_denied_multiple,
                ListFormatter.getInstance().format(names)
            )
        }
    }

    private fun permissionName(context: Context, permission: String): String = when (permission) {
        Manifest.permission.CAMERA -> context.getString(R.string.sensor_camera)
        Manifest.permission.RECORD_AUDIO -> context.getString(R.string.sensor_microphone)
        Manifest.permission.BLUETOOTH_CONNECT -> context.getString(R.string.sensor_bluetooth)
        else -> permission.substringAfterLast('.')
    }
}
