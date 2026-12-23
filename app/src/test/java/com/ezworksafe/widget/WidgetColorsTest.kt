// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.widget

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class WidgetColorsTest {

    @Test
    fun `palette resolves the widget color resources`() {
        val colors = WidgetColors.from(RuntimeEnvironment.getApplication())

        assertEquals(0xFF1A1A2E.toInt(), colors.bgDark)
        assertEquals(0xFF1E1E35.toInt(), colors.bgRight)
        assertEquals(0xFF333355.toInt(), colors.border)
        assertEquals(0xFF5555AA.toInt(), colors.accent)
        assertEquals(0xFFAAAAAA.toInt(), colors.labelText)
        assertEquals(Color(0xFF1A1A2E.toInt()), colors.bgDarkColor)
        assertEquals(Color(0xFF333355.toInt()), colors.borderColor)
        assertEquals(Color(0xFF5555AA.toInt()), colors.accentColor)
        assertEquals(Color(0xFFAAAAAA.toInt()), colors.labelTextColor)
    }
}
