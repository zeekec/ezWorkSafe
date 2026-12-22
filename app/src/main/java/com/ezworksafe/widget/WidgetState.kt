// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.widget

import com.ezworksafe.data.model.SensorStatus
import com.ezworksafe.data.model.SensorType

/**
 * Shared mutable state between [com.ezworksafe.service.MonitoringService] (writer)
 * and [SensorWidget] / [CompactWidget] (reader, Glance thread).
 *
 * Fields are [@Volatile][kotlin.jvm.Volatile] for cross-thread visibility.
 * [lastRefreshTime] is updated by [MonitoringService.observeSensors] only when the
 * combined status snapshot changes, immediately before the widget push. It is
 * **not** updated by [MonitoringService.pushWidgetUpdate] itself.
 */
object WidgetState {
    @Volatile
    var statuses: Map<SensorType, SensorStatus> = SensorType.entries.associateWith {
        SensorStatus.Unavailable
    }
    @Volatile
    var lastRefreshTime: Long = 0L
}
