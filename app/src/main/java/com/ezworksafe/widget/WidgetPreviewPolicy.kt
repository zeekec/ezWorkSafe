// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.widget

import android.appwidget.AppWidgetProviderInfo
import androidx.collection.IntSet
import androidx.collection.intSetOf
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.ezworksafe.data.model.SensorStatus
import com.ezworksafe.data.model.SensorType

/** Neutral statuses so picker previews do not imply live sensor access. */
internal val previewStatuses: Map<SensorType, SensorStatus> =
    SensorType.entries.associateWith { SensorStatus.Unknown }

internal fun needsPreview(generatedCategories: Int): Boolean =
    generatedCategories and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN == 0

internal fun previewCategories(): IntSet =
    intSetOf(AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN)

internal fun isRateLimited(result: Int): Boolean =
    result == GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_RATE_LIMITED
