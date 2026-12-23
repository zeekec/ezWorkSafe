// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.ezworksafe.data.model.SensorStatus
import com.ezworksafe.data.model.SensorType
import com.ezworksafe.ui.color
import com.ezworksafe.ui.shortNameRes
import com.ezworksafe.ui.view.MainActivity

/**
 * Compact Glance widget (2x2 grid of colored dots).
 *
 * Shows all four sensors as colored dots in a 2x2 layout with short labels.
 * Real-time updates pushed from [MonitoringService.pushWidgetUpdate].
 */
class CompactWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val statuses = WidgetState.snapshot.statuses
        provideContent {
            CompactContent(statuses = statuses)
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        provideContent {
            CompactContent(statuses = previewStatuses)
        }
    }
}

@Composable
private fun CompactContent(statuses: Map<SensorType, SensorStatus>) {
    val colors = WidgetColors.from(LocalContext.current)
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(4.dp)
            .background(ColorProvider(colors.bgDarkColor))
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            CompactCell(
                nameRes = SensorType.WIFI.shortNameRes(),
                status = statuses[SensorType.WIFI] ?: SensorStatus.Unavailable,
                modifier = GlanceModifier.defaultWeight(),
                labelColor = colors.labelTextColor
            )
            CompactCell(
                nameRes = SensorType.BLUETOOTH.shortNameRes(),
                status = statuses[SensorType.BLUETOOTH] ?: SensorStatus.Unavailable,
                modifier = GlanceModifier.defaultWeight(),
                labelColor = colors.labelTextColor
            )
        }
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(2.dp)
                .background(ColorProvider(colors.accentColor))
        ) { }
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            CompactCell(
                nameRes = SensorType.MICROPHONE.shortNameRes(),
                status = statuses[SensorType.MICROPHONE] ?: SensorStatus.Unavailable,
                modifier = GlanceModifier.defaultWeight(),
                labelColor = colors.labelTextColor
            )
            CompactCell(
                nameRes = SensorType.CAMERA.shortNameRes(),
                status = statuses[SensorType.CAMERA] ?: SensorStatus.Unavailable,
                modifier = GlanceModifier.defaultWeight(),
                labelColor = colors.labelTextColor
            )
        }
    }
}

@Composable
private fun CompactCell(
    nameRes: Int,
    status: SensorStatus,
    modifier: GlanceModifier,
    labelColor: ComposeColor
) {
    val context = LocalContext.current
    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = GlanceModifier
                .padding(bottom = 2.dp)
                .size(8.dp)
                .background(ColorProvider(ComposeColor(status.color)))
        ) { }
        Text(
            text = context.getString(nameRes),
            style = TextStyle(
                color = ColorProvider(labelColor),
                fontSize = 9.sp
            )
        )
    }
}
