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
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.ezworksafe.data.model.SensorStatus
import com.ezworksafe.data.model.SensorType
import com.ezworksafe.ui.color
import com.ezworksafe.ui.labelRes
import com.ezworksafe.ui.shortNameRes
import com.ezworksafe.ui.view.MainActivity

/**
 * Full-size Glance widget with left/right section layout.
 *
 * Left section: WiFi + BT (real-time updates via broadcasts).
 * Right section: Mic + Cam (state from last foreground refresh).
 *
 * **Note:** Glance provides the initial render. Real-time updates bypass Glance
 * via [MonitoringService.pushWidgetUpdate] using [RemoteViews].
 */
private val wifiBtSensors = setOf(SensorType.WIFI, SensorType.BLUETOOTH)
private val micCamSensors = setOf(SensorType.MICROPHONE, SensorType.CAMERA)

class SensorWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val statuses = WidgetState.snapshot.statuses
        provideContent {
            WidgetContent(statuses = statuses)
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        provideContent {
            WidgetContent(statuses = previewStatuses)
        }
    }
}

@Composable
private fun WidgetContent(statuses: Map<SensorType, SensorStatus>) {
    val colors = WidgetColors.from(LocalContext.current)
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(8.dp)
            .background(ColorProvider(colors.bgDarkColor))
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            Row(
                modifier = GlanceModifier.defaultWeight(),
                verticalAlignment = Alignment.Vertical.CenterVertically,
                horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
            ) {
                val wifiBtList = statuses.filterKeys { it in wifiBtSensors }.entries.toList()
                wifiBtList.forEachIndexed { index, (type, status) ->
                    SensorCell(
                        nameRes = type.shortNameRes(),
                        status = status,
                        modifier = GlanceModifier.defaultWeight(),
                        labelColor = colors.labelTextColor
                    )
                    if (index < wifiBtList.lastIndex) {
                        Box(
                            modifier = GlanceModifier
                                .size(1.dp, 30.dp)
                                .background(ColorProvider(colors.borderColor))
                        ) { }
                    }
                }
            }

            Box(
                modifier = GlanceModifier
                    .size(2.dp, 40.dp)
                    .background(ColorProvider(colors.accentColor))
            ) { }

            Box(
                modifier = GlanceModifier.defaultWeight(),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                    horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
                ) {
                    val micCamList = statuses.filterKeys { it in micCamSensors }.entries.toList()
                    micCamList.forEachIndexed { index, (type, status) ->
                        SensorCell(
                            nameRes = type.shortNameRes(),
                            status = status,
                            modifier = GlanceModifier.defaultWeight(),
                            labelColor = colors.labelTextColor
                        )
                        if (index < micCamList.lastIndex) {
                            Box(
                                modifier = GlanceModifier
                                    .size(1.dp, 30.dp)
                                    .background(ColorProvider(colors.borderColor))
                            ) { }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SensorCell(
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
                .padding(bottom = 4.dp)
                .size(10.dp)
                .background(ColorProvider(ComposeColor(status.color)))
        ) {
        }
        Text(
            text = context.getString(nameRes),
            style = TextStyle(
                color = ColorProvider(labelColor),
                fontSize = 9.sp
            )
        )
        Text(
            text = context.getString(status.labelRes()),
            style = TextStyle(
                color = ColorProvider(ComposeColor(status.color)),
                fontSize = 10.sp
            )
        )
    }
}
