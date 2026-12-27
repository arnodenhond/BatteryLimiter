package com.arnodenhond.batterylimiter.shared

import android.app.Application
import android.content.Intent
import android.provider.Settings
import android.util.Log
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class LimiterApplication : Application() {
    internal val notifications by lazy { NotificationController(this).also { it.createChannels() } }
    internal val store by lazy { SettingsStore(preferences) }
    internal val coordinator by lazy { MonitoringCoordinator(store, notifications) }
    internal val boot get() = Settings.Global.getInt(contentResolver, Settings.Global.BOOT_COUNT)
    internal val error = MutableStateFlow<Int?>(null)
    internal var service: BatteryMonitoringService? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    internal fun work(finish: () -> Unit = {}, task: suspend () -> Unit) = scope.launch {
        try {
            task()
        } catch (e: IOException) {
            fail(e, R.string.storage_error)
        } catch (e: Settings.SettingNotFoundException) {
            fail(e)
        } catch (e: SecurityException) {
            fail(e)
        } finally {
            finish()
        }
    }

    internal fun fail(cause: Exception, message: Int = R.string.monitor_failed) {
        Log.w("BatteryLimiter", "Monitoring unavailable", cause)
        error.value = message
        service?.stopMonitoring()
    }

    internal fun startIfAllowed() {
        if (!notifications.allowed()) {
            service?.stopMonitoring()
            return
        }
        if (service != null) return
        try {
            startForegroundService(Intent(this, BatteryMonitoringService::class.java))
        } catch (e: IllegalStateException) {
            // Includes ForegroundServiceStartNotAllowedException on Android 12 and later.
            fail(e)
        } catch (e: SecurityException) {
            fail(e)
        }
    }
}
