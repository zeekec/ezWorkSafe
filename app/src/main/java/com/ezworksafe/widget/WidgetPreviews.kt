// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import kotlinx.coroutines.CancellationException
import kotlin.reflect.KClass

private const val TAG = "WidgetPreviews"

/** Publishes generated widget previews on Android 15+ when they are missing. */
suspend fun updateWidgetPreviews(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
    updateWidgetPreview(context, SensorWidgetReceiver::class)
    updateWidgetPreview(context, CompactWidgetReceiver::class)
}

@RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
private suspend fun <T : GlanceAppWidgetReceiver> updateWidgetPreview(
    context: Context,
    receiver: KClass<T>
) {
    try {
        val appWidgetManager = context.getSystemService(AppWidgetManager::class.java)
        val component = ComponentName(context, receiver.java)
        val info = appWidgetManager.installedProviders.firstOrNull { it.provider == component } ?: return
        if (!needsPreview(info.generatedPreviewCategories)) return

        val result = GlanceAppWidgetManager(context).setWidgetPreviews(receiver, previewCategories())
        if (isRateLimited(result)) {
            Log.w(TAG, "Widget preview update rate-limited for ${receiver.java.simpleName}")
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Widget preview update failed for ${receiver.java.simpleName}", e)
    }
}
