// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.widget

import com.ezworksafe.data.model.SensorStatus
import com.ezworksafe.data.model.SensorType
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class WidgetStateTest {

    @Before
    fun setUp() {
        WidgetState.reset()
    }

    @Test
    fun `default snapshot is Unavailable for all sensors with zero timestamp`() {
        val snapshot = defaultWidgetSnapshot()
        assertEquals(4, snapshot.statuses.size)
        SensorType.entries.forEach { type ->
            assertEquals(SensorStatus.Unavailable, snapshot.statuses[type])
        }
        assertEquals(0L, snapshot.lastRefreshTime)
    }

    @Test
    fun `update replaces statuses and timestamp together`() {
        val expected = mapOf(
            SensorType.WIFI to SensorStatus.Active,
            SensorType.BLUETOOTH to SensorStatus.Blocked,
            SensorType.MICROPHONE to SensorStatus.Denied,
            SensorType.CAMERA to SensorStatus.Unknown
        )
        WidgetState.update(expected, 123L)

        assertEquals(expected, WidgetState.snapshot.statuses)
        assertEquals(123L, WidgetState.snapshot.lastRefreshTime)
    }

    @Test
    fun `update defensively copies the status map`() {
        val mutable = mutableMapOf<SensorType, SensorStatus>(SensorType.WIFI to SensorStatus.Active)
        WidgetState.update(mutable, 1L)

        mutable[SensorType.WIFI] = SensorStatus.Blocked

        assertEquals(SensorStatus.Active, WidgetState.snapshot.statuses[SensorType.WIFI])
    }

    @Test
    fun `reset restores the default snapshot`() {
        WidgetState.update(mapOf(SensorType.CAMERA to SensorStatus.Denied), 99L)
        WidgetState.reset()

        assertEquals(SensorStatus.Unavailable, WidgetState.snapshot.statuses[SensorType.CAMERA])
        assertEquals(0L, WidgetState.snapshot.lastRefreshTime)
    }
}
