// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.ui

import com.ezworksafe.R
import com.ezworksafe.data.model.SensorStatus
import com.ezworksafe.data.model.SensorType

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
