// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe

import android.app.Application
import com.ezworksafe.data.repository.SensorRepository
import com.ezworksafe.data.repository.SystemSensorRepository
import com.ezworksafe.widget.updateWidgetPreviews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Application entry point. Initializes the shared [SensorRepository] singleton. */
class EzWorkSafeApp : Application() {

    /** Shared repository instance. Accessible from ViewModels and [com.ezworksafe.service.MonitoringService]. */
    lateinit var sensorRepository: SensorRepository

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        sensorRepository = SystemSensorRepository(this)
        appScope.launch { updateWidgetPreviews(this@EzWorkSafeApp) }
    }
}
