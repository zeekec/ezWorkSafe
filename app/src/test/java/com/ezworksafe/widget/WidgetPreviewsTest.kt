// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.ezworksafe.data.model.SensorStatus
import com.ezworksafe.data.model.SensorType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class WidgetPreviewsTest {

    @Test
    fun `preview statuses are neutral`() {
        assertEquals(SensorType.entries.toSet(), previewStatuses.keys)
        assertTrue(previewStatuses.values.all { it == SensorStatus.Unknown })
    }

    @Test
    fun `needs preview only when home screen category is missing`() {
        assertTrue(needsPreview(0))
        assertFalse(needsPreview(AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN))
        assertTrue(needsPreview(AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD))
        assertFalse(
            needsPreview(
                AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN or
                    AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD
            )
        )
    }

    @Test
    fun `preview categories target home screen only`() {
        val categories = previewCategories()
        assertTrue(categories.contains(AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN))
        assertFalse(categories.contains(AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD))
    }

    @Test
    fun `rate limit result is recognized`() {
        assertTrue(isRateLimited(GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_RATE_LIMITED))
        assertFalse(isRateLimited(GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS))
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.TIRAMISU])
    fun `does nothing below Android 15`() = runTest {
        val context = mock<Context>()

        updateWidgetPreviews(context)

        verifyNoInteractions(context)
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.BAKLAVA])
    fun `returns when no widget providers are installed`() = runTest {
        val context = mock<Context>()
        val appWidgetManager = mock<AppWidgetManager>()
        whenever(context.getSystemService(AppWidgetManager::class.java)).doReturn(appWidgetManager)
        whenever(context.packageName).doReturn("com.ezworksafe")
        whenever(appWidgetManager.installedProviders).doReturn(emptyList())

        updateWidgetPreviews(context)
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.BAKLAVA])
    fun `skips receivers that already have a home screen preview`() = runTest {
        val context = mock<Context>()
        val appWidgetManager = mock<AppWidgetManager>()
        whenever(context.getSystemService(AppWidgetManager::class.java)).doReturn(appWidgetManager)
        whenever(context.packageName).doReturn("com.ezworksafe")

        val sensorInfo = AppWidgetProviderInfo().apply {
            provider = ComponentName(context, SensorWidgetReceiver::class.java)
            generatedPreviewCategories = AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN
        }
        val compactInfo = AppWidgetProviderInfo().apply {
            provider = ComponentName(context, CompactWidgetReceiver::class.java)
            generatedPreviewCategories = AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN
        }
        whenever(appWidgetManager.installedProviders).doReturn(listOf(sensorInfo, compactInfo))

        updateWidgetPreviews(context)
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.BAKLAVA])
    fun `does not crash when widget services are unavailable`() = runTest {
        updateWidgetPreviews(mock())
    }
}
