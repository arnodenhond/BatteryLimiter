package com.arnodenhond.batterylimiter.shared

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import java.util.UUID

internal const val MONITOR_ID = 1
internal const val ALERT_ID = 2
internal const val MONITOR_CHANNEL = "monitoring"
internal const val ALERT_CHANNEL = "battery_alerts"
internal const val STOP = "com.arnodenhond.batterylimiter.STOP"
internal const val SILENCE = "com.arnodenhond.batterylimiter.SILENCE"
internal const val TOKEN = "notificationToken"

internal class NotificationController(private val context: Context) : Alerts {
    private val manager = context.getSystemService(NotificationManager::class.java)

    fun createChannels() {
        val monitoring = NotificationChannel(
            MONITOR_CHANNEL, context.getString(R.string.monitor_channel), NotificationManager.IMPORTANCE_LOW,
        ).apply {
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        val alerts = NotificationChannel(
            ALERT_CHANNEL, context.getString(R.string.alert_channel), NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            setSound(Settings.System.DEFAULT_NOTIFICATION_URI, AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION).build())
            enableVibration(true)
        }
        manager.createNotificationChannels(listOf(monitoring, alerts))
    }

    fun permissionMissing() = Build.VERSION.SDK_INT >= 33 &&
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    override fun allowed() = !permissionMissing() && manager.areNotificationsEnabled() &&
        manager.getNotificationChannel(ALERT_CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE

    private fun action(id: Int, name: String, title: Int, token: String): Notification.Action {
        val intent = Intent(context, NotificationActionReceiver::class.java)
            .setAction(name).setIdentifier(token).putExtra(TOKEN, token)
        val receiver = PendingIntent.getBroadcast(context, id, intent, PendingIntent.FLAG_IMMUTABLE)
        return Notification.Action.Builder(null, context.getString(title), receiver).build()
    }

    private fun base(channel: String, token: String) = Notification.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_status)
        .setLocalOnly(true)
        .setAllowSystemGeneratedContextualActions(false)
        .setShowWhen(false)
        .addExtras(Bundle().apply { putString(TOKEN, token) })

    fun monitoring(token: String): Notification = base(MONITOR_CHANNEL, token)
        .setContentTitle(context.getString(R.string.monitoring))
        .setOngoing(true)
        .addAction(action(MONITOR_ID, STOP, R.string.stop_monitoring, token))
        .apply {
            if (Build.VERSION.SDK_INT >= 31) {
                setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            }
        }.build()

    // The identity lives on the notification, so a cold action receiver can validate
    // Silence even after the service and process have both gone away.
    private var knownToken: String? = null
    private var initialized = false

    private fun currentToken(): String? {
        if (!initialized) {
            knownToken = manager.activeNotifications.firstOrNull { it.id == ALERT_ID }
                ?.notification?.extras?.getString(TOKEN)
            initialized = true
        }
        return knownToken
    }

    override fun matches(token: String) = currentToken() == token

    override fun dismiss() {
        initialized = true
        knownToken = null
        manager.cancel(ALERT_ID)
    }

    fun chargeAlert(alert: Alert, token: String): Notification {
        val title = if (alert.action == Action.CONNECT) R.string.connect else R.string.disconnect
        return base(ALERT_CHANNEL, token)
            .setContentTitle(context.getString(title))
            .setContentText(context.getString(R.string.battery_percent, alert.percent))
            .setOngoing(false)
            .setOnlyAlertOnce(false)
            .addAction(action(ALERT_ID, SILENCE, R.string.silence, token))
            .build()
    }

    @SuppressLint("MissingPermission") // allowed() checks permission, app and channel on every post.
    override fun show(alert: Alert) {
        if (!allowed()) return
        val token = currentToken() ?: UUID.randomUUID().toString()
        manager.notify(ALERT_ID, chargeAlert(alert, token))
        knownToken = token
    }
}
