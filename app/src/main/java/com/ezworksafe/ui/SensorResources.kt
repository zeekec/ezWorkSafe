// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.ui

import com.ezworksafe.R
import com.ezworksafe.data.model.SensorStatus
import com.ezworksafe.data.model.SensorType

private val ACTIVE_COLOR = 0xFF4CAF50.toInt()
private val DENIED_COLOR = 0xFFF44336.toInt()
private val BLOCKED_COLOR = 0xFFFF9800.toInt()
private val UNKNOWN_COLOR = 0xFF78909C.toInt()
private val UNAVAILABLE_COLOR = 0xFF616161.toInt()

/** ARGB color used by Compose and RemoteViews for this status. */
val SensorStatus.color: Int
    get() = when (this) {
        SensorStatus.Active -> ACTIVE_COLOR
        SensorStatus.Denied -> DENIED_COLOR
        SensorStatus.Blocked -> BLOCKED_COLOR
        SensorStatus.Unknown -> UNKNOWN_COLOR
        SensorStatus.Unavailable -> UNAVAILABLE_COLOR
    }

/** Maps a sensor status to its user-facing label resource. */
fun SensorStatus.labelRes(): Int = when (this) {
    SensorStatus.Active -> R.string.status_active
    SensorStatus.Denied -> R.string.status_denied
    SensorStatus.Blocked -> R.string.status_blocked
    SensorStatus.Unknown -> R.string.status_unknown
    SensorStatus.Unavailable -> R.string.status_unavailable
}

/** Maps a sensor type to its full user-facing name resource. */
fun SensorType.displayNameRes(): Int = when (this) {
    SensorType.WIFI -> R.string.sensor_wifi
    SensorType.BLUETOOTH -> R.string.sensor_bluetooth
    SensorType.MICROPHONE -> R.string.sensor_microphone
    SensorType.CAMERA -> R.string.sensor_camera
}

/** Maps a sensor type to its compact user-facing name resource. */
fun SensorType.shortNameRes(): Int = when (this) {
    SensorType.WIFI -> R.string.sensor_wifi_short
    SensorType.BLUETOOTH -> R.string.sensor_bluetooth_short
    SensorType.MICROPHONE -> R.string.sensor_microphone_short
    SensorType.CAMERA -> R.string.sensor_camera_short
}
