// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 Erik Zeek

package com.ezworksafe.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.ezworksafe.R
import com.ezworksafe.EzWorkSafeApp
import com.ezworksafe.data.model.SensorStatus
import com.ezworksafe.data.model.SensorType
import com.ezworksafe.data.repository.SensorRepository
import com.ezworksafe.ui.labelRes
import com.ezworksafe.ui.view.MainActivity
import com.ezworksafe.widget.CompactWidgetReceiver
import com.ezworksafe.widget.SensorWidgetReceiver
import com.ezworksafe.widget.WidgetState
import com.ezworksafe.widget.buildWidgetRemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Persistent foreground service that keeps sensor monitoring alive while backgrounded.
 *
 * **Widget dual-path architecture:**
 * 1. Glance [androidx.glance.appwidget.GlanceAppWidget] provides the initial widget
 *    render (via WorkManager, ~45s delay).
 * 2. This service pushes real-time updates directly via [RemoteViews] — bypassing Glance
 *    entirely. See [pushWidgetUpdate].
 *
 * **Notification "Refresh" action:** Tapping opens [MainActivity], whose `ON_RESUME`
 * handler calls [SensorRepository.refresh], triggering re-emission of all sensor flows
 * via [kotlinx.coroutines.flow.flatMapLatest] in [SystemSensorRepository].
 */
class MonitoringService : Service() {

    companion object {
        const val CHANNEL_ID = "ezworksafe_monitoring"
        const val NOTIFICATION_ID = 1
        private const val TAG = "MonitoringService"
        // Widget IDs are non-negative, so negative codes namespace these service PendingIntents.
        private const val REQUEST_CODE_WIDGET = -1
        private const val REQUEST_CODE_REFRESH = -2
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private data class SensorSnapshot(
        val wifi: SensorStatus,
        val bt: SensorStatus,
        val mic: SensorStatus,
        val cam: SensorStatus
    )

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForegroundNotification(createNotification(getString(R.string.notification_starting)))
        observeSensors()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_REDELIVER_INTENT
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    /** Combines all four sensor flows and pushes updates to widget + notification. */
    private fun observeSensors() {
        val repository: SensorRepository = (application as? EzWorkSafeApp)?.sensorRepository
            ?: run {
                Log.w(TAG, "Application is not EzWorkSafeApp; sensor monitoring disabled")
                return
            }
        serviceScope.launch {
            combine(
                repository.observeSensor(SensorType.WIFI).catch { emit(SensorStatus.Unavailable) },
                repository.observeSensor(SensorType.BLUETOOTH).catch { emit(SensorStatus.Unavailable) },
                repository.observeSensor(SensorType.MICROPHONE).catch { emit(SensorStatus.Unavailable) },
                repository.observeSensor(SensorType.CAMERA).catch { emit(SensorStatus.Unavailable) }
            ) { wifi, bt, mic, cam -> SensorSnapshot(wifi, bt, mic, cam) }
                .distinctUntilChanged()
                .collect { snapshot ->
                    WidgetState.update(
                        mapOf(
                            SensorType.WIFI to snapshot.wifi,
                            SensorType.BLUETOOTH to snapshot.bt,
                            SensorType.MICROPHONE to snapshot.mic,
                            SensorType.CAMERA to snapshot.cam
                        ),
                        System.currentTimeMillis()
                    )
                    pushWidgetUpdate(snapshot.wifi, snapshot.bt, snapshot.mic, snapshot.cam)
                    startForegroundNotification(
                        createNotification(
                            getString(
                                R.string.notification_status_summary,
                                getString(snapshot.wifi.labelRes()),
                                getString(snapshot.bt.labelRes()),
                                getString(snapshot.mic.labelRes()),
                                getString(snapshot.cam.labelRes())
                            )
                        )
                    )
                }
        }
    }

    /**
     * Pushes [RemoteViews] widget updates for both SensorWidget and CompactWidget.
     *
     * This is the real-time update path that bypasses Glance. Called on every sensor
     * status change and on initial subscription.
     */
    internal fun pushWidgetUpdate(
        wifi: SensorStatus, bt: SensorStatus,
        mic: SensorStatus, cam: SensorStatus
    ) {
        val appWidgetManager = AppWidgetManager.getInstance(this)
        Log.d(TAG, "pushWidgetUpdate: wifi=$wifi, bt=$bt, mic=$mic, cam=$cam")

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppIntent = PendingIntent.getActivity(
            this, REQUEST_CODE_WIDGET, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val sensorIds = appWidgetManager.getAppWidgetIds(
            ComponentName(this, SensorWidgetReceiver::class.java)
        )
        if (sensorIds.isNotEmpty()) {
            val views = buildWidgetRemoteViews(
                this, wifi, bt, mic, cam,
                WidgetState.snapshot.lastRefreshTime, android.text.format.DateFormat.getTimeFormat(this),
                openAppIntent = openAppIntent
            )
            for (widgetId in sensorIds) {
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }

        val compactIds = appWidgetManager.getAppWidgetIds(
            ComponentName(this, CompactWidgetReceiver::class.java)
        )
        if (compactIds.isNotEmpty()) {
            val compactViews = RemoteViews(packageName, R.layout.widget_compact_initial)
            compactViews.setInt(R.id.dot_wifi, "setBackgroundColor", wifi.color)
            compactViews.setInt(R.id.dot_bt, "setBackgroundColor", bt.color)
            compactViews.setInt(R.id.dot_mic, "setBackgroundColor", mic.color)
            compactViews.setInt(R.id.dot_cam, "setBackgroundColor", cam.color)
            compactViews.setOnClickPendingIntent(R.id.widget_root, openAppIntent)
            for (widgetId in compactIds) {
                appWidgetManager.updateAppWidget(widgetId, compactViews)
            }
        }
    }

    /**
     * Builds the persistent foreground notification with a "Refresh" action.
     *
     * The Refresh action opens [MainActivity], which triggers [SensorRepository.refresh]
     * on `ON_RESUME`, bringing Mic/Cam snapshot statuses up to date.
     */
    internal fun createNotification(text: String): Notification {
        val refreshIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val refreshPendingIntent = PendingIntent.getActivity(
            this, REQUEST_CODE_REFRESH, refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            // Status-at-a-glance is intentional; PRIVATE hides the content on secure lock screens.
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setOngoing(true)
            .setContentIntent(refreshPendingIntent)
            .addAction(0, getString(R.string.notification_refresh), refreshPendingIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_description)
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun startForegroundNotification(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            @Suppress("DEPRECATION")
            startForeground(NOTIFICATION_ID, notification)
        }
    }
}
