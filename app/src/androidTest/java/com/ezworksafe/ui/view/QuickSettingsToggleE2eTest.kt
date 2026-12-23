// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.ui.view

import android.Manifest
import android.os.Build
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import com.ezworksafe.R
import com.ezworksafe.util.PermissionHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QuickSettingsToggleE2eTest {

    private val permissionRule = GrantPermissionRule.grant(
        *PermissionHelper.REQUIRED_RUNTIME_PERMISSIONS.toTypedArray()
    )

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(permissionRule)
        .around(composeRule)

    @After
    fun restorePrivacyToggles() {
        executeShell("cmd sensor_privacy disable 0 microphone")
        executeShell("cmd sensor_privacy disable 0 camera")
    }

    @Test
    fun micShowsUnknownWhenQuickSettingsToggleIsEnabled() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA)

        ensureMicActive()
        ensureMicUnknown()
    }

    @Test
    fun micRestoresToActiveWhenQuickSettingsToggleIsDisabled() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA)

        ensureMicUnknown()
        ensureMicActive()
    }

    @Test
    fun camShowsUnknownWhenQuickSettingsToggleIsEnabled() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA)

        ensureCamActive()
        ensureCamUnknown()
    }

    @Test
    fun camRestoresToActiveWhenQuickSettingsToggleIsDisabled() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA)

        ensureCamUnknown()
        ensureCamActive()
    }

    @Test
    fun micShowsUnknownViaPollingWhenQSToggled() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA)

        ensureMicActive()
        executeShell("cmd sensor_privacy enable 0 microphone")
        waitForStatus(R.string.sensor_microphone, R.string.status_unknown)
    }

    @Test
    fun micRestoresToActiveViaPollingWhenQSToggled() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA)

        ensureMicUnknown()
        executeShell("cmd sensor_privacy disable 0 microphone")
        waitForStatus(R.string.sensor_microphone, R.string.status_active)
    }

    @Test
    fun camShowsUnknownViaPollingWhenQSToggled() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA)

        ensureCamActive()
        executeShell("cmd sensor_privacy enable 0 camera")
        waitForStatus(R.string.sensor_camera, R.string.status_unknown)
    }

    @Test
    fun camRestoresToActiveViaPollingWhenQSToggled() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA)

        ensureCamUnknown()
        executeShell("cmd sensor_privacy disable 0 camera")
        waitForStatus(R.string.sensor_camera, R.string.status_active)
    }

    private fun ensureMicActive() {
        executeShell("cmd sensor_privacy disable 0 microphone")
        cycleActivityLifecycle()
        waitForStatus(R.string.sensor_microphone, R.string.status_active, 5_000)
    }

    private fun ensureMicUnknown() {
        executeShell("cmd sensor_privacy enable 0 microphone")
        cycleActivityLifecycle()
        waitForStatus(R.string.sensor_microphone, R.string.status_unknown, 5_000)
    }

    private fun ensureCamActive() {
        executeShell("cmd sensor_privacy disable 0 camera")
        cycleActivityLifecycle()
        waitForStatus(R.string.sensor_camera, R.string.status_active, 5_000)
    }

    private fun ensureCamUnknown() {
        executeShell("cmd sensor_privacy enable 0 camera")
        cycleActivityLifecycle()
        waitForStatus(R.string.sensor_camera, R.string.status_unknown, 5_000)
    }

    private fun waitForStatus(sensorRes: Int, statusRes: Int, timeoutMs: Long = 6_000) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sensor = context.getString(sensorRes)
        val status = context.getString(statusRes)
        composeRule.waitUntil(timeoutMs) {
            composeRule.onAllNodes(
                hasText(status) and hasAnySibling(hasText(sensor))
            ).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun cycleActivityLifecycle() {
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
    }

    private fun executeShell(command: String) {
        InstrumentationRegistry.getInstrumentation()
            .uiAutomation
            .executeShellCommand(command)
            .use { }
    }
}
