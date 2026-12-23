// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.testutil

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView

/**
 * Helpers for inspecting [RemoteViews].
 *
 * Robolectric 4.18.1 does not provide a `ShadowRemoteViews`. Prefer applying the
 * RemoteViews and asserting on the rendered views; [actionCount] is the remaining
 * private-field fallback for coarse structural checks.
 */

fun RemoteViews.actionCount(): Int = actions().size

fun RemoteViews.render(context: Context): View = apply(context, FrameLayout(context))

fun RemoteViews.textFor(context: Context, viewId: Int): CharSequence? =
    render(context).findViewById<TextView>(viewId)?.text

fun RemoteViews.hasClickHandler(context: Context, viewId: Int): Boolean =
    render(context).findViewById<View>(viewId)?.hasOnClickListeners() == true

private fun RemoteViews.actions(): List<Any> {
    val field = RemoteViews::class.java.getDeclaredField("mActions").apply { isAccessible = true }
    @Suppress("UNCHECKED_CAST")
    return field.get(this) as? List<Any> ?: emptyList()
}
