// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SensorStatusTest {

    @Test
    fun `active displays green label`() {
        assertEquals("Active", SensorStatus.Active.label)
        assertEquals(0xFF4CAF50.toInt(), SensorStatus.Active.color)
    }


    @Test
    fun `denied displays red label`() {
        assertEquals("Denied", SensorStatus.Denied.label)
        assertEquals(0xFFF44336.toInt(), SensorStatus.Denied.color)
    }

    @Test
    fun `blocked displays orange label`() {
        assertEquals("Blocked", SensorStatus.Blocked.label)
        assertEquals(0xFFFF9800.toInt(), SensorStatus.Blocked.color)
    }

    @Test
    fun `unavailable displays dark gray label`() {
        assertEquals("Unavailable", SensorStatus.Unavailable.label)
        assertEquals(0xFF616161.toInt(), SensorStatus.Unavailable.color)
    }

    @Test
    fun `unknown displays neutral label`() {
        assertEquals("Unknown", SensorStatus.Unknown.label)
        assertEquals(0xFF78909C.toInt(), SensorStatus.Unknown.color)
    }

    @Test
    fun `sensor type enum has four values with display and short names`() {
        val values = SensorType.values()
        assertEquals(4, values.size)
        assertEquals("WiFi", SensorType.WIFI.displayName)
        assertEquals("Bluetooth", SensorType.BLUETOOTH.displayName)
        assertEquals("Microphone", SensorType.MICROPHONE.displayName)
        assertEquals("Camera", SensorType.CAMERA.displayName)
        assertEquals("WiFi", SensorType.WIFI.shortName)
        assertEquals("BT", SensorType.BLUETOOTH.shortName)
        assertEquals("Mic", SensorType.MICROPHONE.shortName)
        assertEquals("Cam", SensorType.CAMERA.shortName)
    }
}
