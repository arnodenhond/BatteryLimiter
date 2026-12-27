package com.arnodenhond.batterylimiter.shared

import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import java.util.UUID

class BatteryMonitoringService : Service() {
    private val app get() = application as LimiterApplication
    internal val token = UUID.randomUUID().toString()
    private var registered = false
    private var active = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (!active) return
            if (!app.notifications.allowed()) {
                stopMonitoring()
                return
            }
            if (intent.action != Intent.ACTION_BATTERY_CHANGED) return
            val reading = intent.reading()
            app.work {
                app.coordinator.battery(reading) { active }
                if (active && !app.notifications.allowed()) stopMonitoring()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!app.notifications.allowed()) {
            stopMonitoring()
            return START_NOT_STICKY
        }
        if (active) return START_STICKY
        try {
            val notice = app.notifications.monitoring(token)
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(MONITOR_ID, notice, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(MONITOR_ID, notice)
            }
        } catch (e: RuntimeException) {
            app.fail(e)
            stopMonitoring()
            return START_NOT_STICKY
        }
        active = true
        app.service = this
        app.work {
            val permitted = app.coordinator.canMonitor(app.boot)
            if (!active) return@work
            if (!permitted) {
                stopMonitoring()
                return@work
            }
            val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED).apply {
                addAction(NotificationManager.ACTION_APP_BLOCK_STATE_CHANGED)
                addAction(NotificationManager.ACTION_NOTIFICATION_CHANNEL_BLOCK_STATE_CHANGED)
            }
            // Only the receiver callback handles the sticky intent. Ignore the return value.
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(receiver, filter, RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(receiver, filter)
            }
            registered = true
        }
        return START_STICKY
    }

    internal fun stopMonitoring() {
        detach()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun detach() {
        active = false
        if (app.service === this) app.service = null
        if (registered) {
            unregisterReceiver(receiver)
            registered = false
        }
    }

    override fun onDestroy() {
        detach()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?) = null
}
