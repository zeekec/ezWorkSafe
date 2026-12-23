// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.ui.view

import android.Manifest
import android.os.Build
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import org.junit.Assume
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runners.model.Statement

class PermissionRefreshE2eTest {

    /**
     * Skips before [permissionRule] / [composeRule] evaluate.
     *
     * `pm revoke` kills the app process by design, so the instrumentation would die
     * before assertions. A runtime assumption keeps this out of the JUnit XML as a
     * `null` failure, unlike class-level `@Ignore` on Android 17.
     */
    private val skipRule = TestRule { base, _ ->
        object : Statement() {
            override fun evaluate() {
                Assume.assumeTrue(
                    "pm revoke kills the app process by design; cannot run under instrumentation",
                    false
                )
                base.evaluate()
            }
        }
    }

    private val permissionRule = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        GrantPermissionRule.grant(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.BLUETOOTH_CONNECT
        )
    } else {
        GrantPermissionRule.grant(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        )
    }

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(skipRule)
        .around(permissionRule)
        .around(composeRule)

    @Test
    fun revokingCamera_showsDenied_afterResume() {
        composeRule.waitForIdle()

        InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(
            "pm revoke com.ezworksafe android.permission.CAMERA"
        ).use { }

        composeRule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)

        composeRule.waitUntil(10_000) {
            try {
                composeRule.onNodeWithText("Denied").assertExists()
                true
            } catch (_: AssertionError) {
                false
            }
        }
    }
}
