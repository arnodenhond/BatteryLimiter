package com.arnodenhond.batterylimiter.shared

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.BatteryManager

internal fun Intent.reading() = Reading(
    getIntExtra(BatteryManager.EXTRA_PLUGGED, -1),
    getIntExtra(BatteryManager.EXTRA_LEVEL, -1),
    getIntExtra(BatteryManager.EXTRA_SCALE, -1),
)

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext as LimiterApplication
        val pending = goAsync()
        app.work(pending::finish) {
            if (app.coordinator.bootCompleted(app.boot)) app.startIfAllowed()
        }
    }
}

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as LimiterApplication
        val token = intent.getStringExtra(TOKEN) ?: return
        when (intent.action) {
            STOP -> {
                val service = app.service ?: return
                if (service.token != token) return
                service.stopMonitoring()
                val pending = goAsync()
                app.work(pending::finish) { app.coordinator.stop(app.boot) }
            }
            SILENCE -> {
                val pending = goAsync()
                app.work(pending::finish) { app.coordinator.silence(app.boot, token) }
            }
        }
    }
}
