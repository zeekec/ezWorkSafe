// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.ui.view

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.ezworksafe.service.MonitoringService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.ezworksafe.ui.viewmodel.SensorViewModel
import com.ezworksafe.util.PermissionHelper

/**
 * Main activity hosting the [StatusDashboard] Compose UI.
 *
 * **Refresh triggers:**
 * - [Lifecycle.Event.ON_RESUME]: Immediate single refresh — brings Mic/Cam snapshot
 *   statuses up to date after returning to foreground.
 * - Foreground polling loop (2s interval while [Lifecycle.State.STARTED]): Re-queries
 *   only the Mic/Cam snapshot sensors to detect privacy-toggle changes; WiFi/Bluetooth
 *   stay subscribed to their system broadcasts.
 */
class MainActivity : ComponentActivity() {

    companion object {
        private const val TAG = "MainActivity"
    }

    private val viewModel: SensorViewModel by viewModels()
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val denied = result.filterValues { granted -> !granted }.keys
        if (denied.isNotEmpty()) {
            Toast.makeText(
                this,
                PermissionHelper.deniedPermissionsMessage(this, denied),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        lifecycle.addObserver(LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshSensorFlows()
            }
        })

        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    delay(2_000L)
                    try {
                        viewModel.refreshSnapshotSensors()
                    } catch (e: Exception) {
                        Log.w(TAG, "Sensor refresh failed; continuing polling", e)
                    }
                }
            }
        }

        requestRuntimePermissionsIfNeeded()
        startMonitoringService()

        setContent {
            EzWorkSafeTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    StatusDashboard(viewModel = viewModel)
                }
            }
        }
    }

    private fun refreshSensorFlows() {
        viewModel.refresh()
    }

    private fun requestRuntimePermissionsIfNeeded() {
        if (!PermissionHelper.areRuntimePermissionsGranted(this)) {
            requestPermissionLauncher.launch(PermissionHelper.REQUIRED_RUNTIME_PERMISSIONS.toTypedArray())
        }
    }

    /** Starts [MonitoringService] to keep sensor observation alive while backgrounded. */
    private fun startMonitoringService() {
        val intent = Intent(this, MonitoringService::class.java)
        ContextCompat.startForegroundService(this, intent)
    }
}
