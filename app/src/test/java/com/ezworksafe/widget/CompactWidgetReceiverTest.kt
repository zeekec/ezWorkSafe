// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.widget.RemoteViews
import androidx.test.core.app.ApplicationProvider
import com.ezworksafe.R
import com.ezworksafe.testutil.hasClickHandler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.kotlin.KArgumentCaptor
import org.mockito.kotlin.argumentCaptor
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.O_MR1])
class CompactWidgetReceiverTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `onUpdate calls updateAppWidget with RemoteViews`() {
        val appWidgetManager = mock(AppWidgetManager::class.java)
        val receiver = CompactWidgetReceiver()
        val appWidgetIds = intArrayOf(42)

        receiver.onUpdate(ctx, appWidgetManager, appWidgetIds)

        val captor: KArgumentCaptor<RemoteViews> = argumentCaptor()
        verify(appWidgetManager).updateAppWidget(org.mockito.Mockito.eq(42), captor.capture())
        val views = captor.firstValue
        assertNotNull("RemoteViews should not be null", views)
        assertEquals("RemoteViews layout should be widget_compact_initial",
            R.layout.widget_compact_initial, views.layoutId)

        assertTrue("Widget root should have a click handler", views.hasClickHandler(ctx, R.id.widget_root))
    }

    @Test
    fun `onUpdate handles multiple widget ids`() {
        val appWidgetManager = mock(AppWidgetManager::class.java)
        val receiver = CompactWidgetReceiver()
        val appWidgetIds = intArrayOf(1, 2, 3)

        receiver.onUpdate(ctx, appWidgetManager, appWidgetIds)

        val captor: KArgumentCaptor<RemoteViews> = argumentCaptor()
        verify(appWidgetManager, times(3)).updateAppWidget(org.mockito.Mockito.anyInt(), captor.capture())
        assertEquals("RemoteViews layout should be widget_compact_initial",
            R.layout.widget_compact_initial, captor.firstValue.layoutId)
        captor.allValues.forEach { views ->
            assertTrue("Widget root should have a click handler", views.hasClickHandler(ctx, R.id.widget_root))
        }
    }
}
