// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.widget

import androidx.annotation.VisibleForTesting
import com.ezworksafe.data.model.SensorStatus
import com.ezworksafe.data.model.SensorType

/** Immutable widget state shared between the monitoring service and Glance widgets. */
data class WidgetSnapshot(
    val statuses: Map<SensorType, SensorStatus>,
    val lastRefreshTime: Long
)

/**
 * Shared state between [com.ezworksafe.service.MonitoringService] (writer) and
 * [SensorWidget] / [CompactWidget] (readers, Glance thread).
 *
 * The whole snapshot is stored in one `@Volatile` reference, so readers never observe
 * a status map and timestamp from different updates. [lastRefreshTime] changes only
 * when the service pushes a changed status snapshot.
 */
internal fun defaultWidgetSnapshot(): WidgetSnapshot = WidgetSnapshot(
    statuses = SensorType.entries.associateWith { SensorStatus.Unavailable },
    lastRefreshTime = 0L
)

object WidgetState {

    @Volatile
    private var current = defaultWidgetSnapshot()

    /** Coherent read-only view of the latest statuses and timestamp. */
    val snapshot: WidgetSnapshot
        get() = current

    /** Replaces statuses and timestamp atomically; [statuses] is defensively copied. */
    internal fun update(statuses: Map<SensorType, SensorStatus>, lastRefreshTime: Long) {
        current = WidgetSnapshot(statuses.toMap(), lastRefreshTime)
    }

    /** Restores the initial state. Intended for tests and process initialization. */
    @VisibleForTesting
    internal fun reset() {
        current = defaultWidgetSnapshot()
    }
}
