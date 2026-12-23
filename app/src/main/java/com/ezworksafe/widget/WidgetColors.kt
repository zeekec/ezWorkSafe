// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.ezworksafe.R

/**
 * Widget palette resolved from `res/values/colors.xml`.
 *
 * The XML file is the single source of truth because the RemoteViews layouts reference
 * the same colors directly.
 */
data class WidgetColors(
    val bgDark: Int,
    val bgRight: Int,
    val border: Int,
    val accent: Int,
    val labelText: Int
) {
    val bgDarkColor: Color get() = Color(bgDark)
    val borderColor: Color get() = Color(border)
    val accentColor: Color get() = Color(accent)
    val labelTextColor: Color get() = Color(labelText)

    companion object {
        fun from(context: Context): WidgetColors = WidgetColors(
            bgDark = context.getColor(R.color.widget_bg_dark),
            bgRight = context.getColor(R.color.widget_bg_right),
            border = context.getColor(R.color.widget_border),
            accent = context.getColor(R.color.widget_accent),
            labelText = context.getColor(R.color.widget_label)
        )
    }
}
