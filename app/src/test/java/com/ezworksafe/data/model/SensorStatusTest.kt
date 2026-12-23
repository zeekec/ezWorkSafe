// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.data.model

import com.ezworksafe.R
import com.ezworksafe.ui.color
import com.ezworksafe.ui.displayNameRes
import com.ezworksafe.ui.labelRes
import com.ezworksafe.ui.shortNameRes
import org.junit.Assert.assertEquals
import org.junit.Test

class SensorStatusTest {

    @Test
    fun `active maps to green label resource`() {
        assertEquals(R.string.status_active, SensorStatus.Active.labelRes())
        assertEquals(0xFF4CAF50.toInt(), SensorStatus.Active.color)
    }

    @Test
    fun `denied maps to red label resource`() {
        assertEquals(R.string.status_denied, SensorStatus.Denied.labelRes())
        assertEquals(0xFFF44336.toInt(), SensorStatus.Denied.color)
    }

    @Test
    fun `blocked maps to orange label resource`() {
        assertEquals(R.string.status_blocked, SensorStatus.Blocked.labelRes())
        assertEquals(0xFFFF9800.toInt(), SensorStatus.Blocked.color)
    }

    @Test
    fun `unknown maps to neutral label resource`() {
        assertEquals(R.string.status_unknown, SensorStatus.Unknown.labelRes())
        assertEquals(0xFF78909C.toInt(), SensorStatus.Unknown.color)
    }

    @Test
    fun `unavailable maps to dark gray label resource`() {
        assertEquals(R.string.status_unavailable, SensorStatus.Unavailable.labelRes())
        assertEquals(0xFF616161.toInt(), SensorStatus.Unavailable.color)
    }

    @Test
    fun `sensor type enum has four values with display and short name resources`() {
        val values = SensorType.entries
        assertEquals(4, values.size)
        assertEquals(R.string.sensor_wifi, SensorType.WIFI.displayNameRes())
        assertEquals(R.string.sensor_bluetooth, SensorType.BLUETOOTH.displayNameRes())
        assertEquals(R.string.sensor_microphone, SensorType.MICROPHONE.displayNameRes())
        assertEquals(R.string.sensor_camera, SensorType.CAMERA.displayNameRes())
        assertEquals(R.string.sensor_wifi_short, SensorType.WIFI.shortNameRes())
        assertEquals(R.string.sensor_bluetooth_short, SensorType.BLUETOOTH.shortNameRes())
        assertEquals(R.string.sensor_microphone_short, SensorType.MICROPHONE.shortNameRes())
        assertEquals(R.string.sensor_camera_short, SensorType.CAMERA.shortNameRes())
    }
}
