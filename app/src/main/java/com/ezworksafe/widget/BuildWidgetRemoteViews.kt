// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.widget

import android.app.PendingIntent
import android.content.Context
import android.widget.RemoteViews
import com.ezworksafe.R
import com.ezworksafe.data.model.SensorStatus
import com.ezworksafe.data.model.SensorType
import com.ezworksafe.ui.color
import com.ezworksafe.ui.labelRes
import java.text.DateFormat
import java.util.Date

/**
 * Builds [RemoteViews] for the full-size SensorWidget.
 *
 * This is the real-time update path (bypasses Glance). Layout is defined in
 * `res/layout/widget_sensor_status.xml`. The widget is split into a left section
 * (WiFi, BT) and a right section (Mic, Cam + timestamp), visually separated by
 * a divider.
 */
internal fun buildWidgetRemoteViews(
    context: Context,
    wifi: SensorStatus, bt: SensorStatus,
    mic: SensorStatus, cam: SensorStatus,
    lastRefreshTime: Long,
    timeFormat: DateFormat,
    openAppIntent: PendingIntent? = null
): RemoteViews {
    val statuses = mapOf(SensorType.WIFI to wifi, SensorType.BLUETOOTH to bt,
        SensorType.MICROPHONE to mic, SensorType.CAMERA to cam)
    val cellMap = mapOf(
        SensorType.WIFI to Pair(R.id.dot_wifi, R.id.status_wifi),
        SensorType.BLUETOOTH to Pair(R.id.dot_bt, R.id.status_bt),
        SensorType.MICROPHONE to Pair(R.id.dot_mic, R.id.status_mic),
        SensorType.CAMERA to Pair(R.id.dot_cam, R.id.status_cam),
    )

    val colors = WidgetColors.from(context)
    val views = RemoteViews(context.packageName, R.layout.widget_sensor_status)
    views.setInt(R.id.widget_root, "setBackgroundColor", colors.bgDark)
    views.setInt(R.id.left_section, "setBackgroundColor", colors.bgDark)
    views.setInt(R.id.right_section, "setBackgroundColor", colors.bgRight)
    statuses.forEach { (type, status) ->
        val (dotId, statusId) = cellMap[type] ?: return@forEach
        views.setInt(dotId, "setBackgroundColor", status.color)
        views.setTextColor(statusId, status.color)
        views.setTextViewText(statusId, context.getString(status.labelRes()))
    }
    views.setTextColor(R.id.label_wifi, colors.labelText)
    views.setTextColor(R.id.label_bt, colors.labelText)
    views.setTextColor(R.id.label_mic, colors.labelText)
    views.setTextColor(R.id.label_cam, colors.labelText)
    views.setTextViewText(
        R.id.last_updated,
        if (lastRefreshTime == 0L) {
            ""
        } else {
            context.getString(
                R.string.widget_last_updated,
                timeFormat.format(Date(lastRefreshTime))
            )
        }
    )
    views.setTextColor(R.id.last_updated, colors.labelText)
    if (openAppIntent != null) {
        views.setOnClickPendingIntent(R.id.widget_root, openAppIntent)
    }
    return views
}
