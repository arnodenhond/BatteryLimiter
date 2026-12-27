package com.arnodenhond.batterylimiter.shared

import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.os.BatteryManager
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test

class AndroidAdaptersTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun statusAndPlugSourceDoNotAffectChargingDecision() {
        val battery = Intent(Intent.ACTION_BATTERY_CHANGED)
            .putExtra(BatteryManager.EXTRA_LEVEL, 75)
            .putExtra(BatteryManager.EXTRA_SCALE, 100)
        assertEquals(Decision(Power()), decide(Power(), Thresholds(), battery.reading()))
        for (source in listOf(1, 2, 4, 8)) {
            for (status in listOf(1, 2, 3, 4, 5)) {
                battery.putExtra(BatteryManager.EXTRA_PLUGGED, source)
                battery.putExtra(BatteryManager.EXTRA_STATUS, status)
                val result = decide(Power(true), Thresholds(), battery.reading())
                assertEquals(Decision(Power(true), false, Alert(Action.DISCONNECT, 75)), result)
            }
        }
    }

    @Test fun requestsAreLocalAndOnlyMonitoringIsOngoing() {
        val controller = NotificationController(context)
        controller.createChannels()
        val monitor = controller.monitoring("monitor")
        val alert = controller.chargeAlert(Alert(Action.DISCONNECT, 91), "charge")
        assertEquals(MONITOR_CHANNEL, monitor.channelId)
        assertEquals(ALERT_CHANNEL, alert.channelId)
        assertTrue(monitor.flags and Notification.FLAG_ONGOING_EVENT != 0)
        assertEquals(0, alert.flags and (Notification.FLAG_ONGOING_EVENT or Notification.FLAG_ONLY_ALERT_ONCE))
        for (n in listOf(monitor, alert)) {
            assertTrue(n.flags and Notification.FLAG_LOCAL_ONLY != 0)
            assertEquals(1, n.actions.size)
        }
        assertNotEquals(monitor.actions.single().actionIntent, alert.actions.single().actionIntent)
        assertEquals("Stop monitoring", monitor.actions.single().title.toString())
        assertEquals("Silence", alert.actions.single().title.toString())
        assertEquals("Battery at 91%", alert.extras.getString(Notification.EXTRA_TEXT))
        assertEquals("Disconnect charger", alert.extras.getString(Notification.EXTRA_TITLE))
        val manager = context.getSystemService(NotificationManager::class.java)
        val low = manager.getNotificationChannel(MONITOR_CHANNEL)
        assertEquals(NotificationManager.IMPORTANCE_LOW, low.importance)
        assertFalse(low.shouldVibrate())
        assertFalse(low.canShowBadge())
        assertNull(low.sound)
        val high = manager.getNotificationChannel(ALERT_CHANNEL)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, high.importance)
        assertTrue(high.shouldVibrate())
        assertNotNull(high.sound)
    }
}
