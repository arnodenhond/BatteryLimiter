package com.arnodenhond.batterylimiter.shared

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

abstract class SettingsActivity : ComponentActivity() {
    private val app get() = application as LimiterApplication
    protected val thresholds by lazy {
        app.store.data.map { it.thresholds }.distinctUntilChanged().catch {
            if (it is IOException) app.fail(it, R.string.storage_error) else throw it
        }
    }
    protected val blocked = MutableStateFlow(false)
    protected val error get() = app.error
    private var resumed = false
    private var entering = false
    private var leaving = false
    private var requesting = false
    private var grantedOnReturn = false

    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        requesting = false
        grantedOnReturn = app.notifications.allowed()
        refreshAccess()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requesting = savedInstanceState?.getBoolean("requesting") ?: false
        // A task restored from Recents after process loss skips onRestart. A rotation
        // while visible has no user-leave hint and must preserve a manual Stop.
        leaving = savedInstanceState?.getBoolean("leaving") ?: false
        entering = savedInstanceState == null || savedInstanceState.getBoolean("entering") || leaving
        grantedOnReturn = savedInstanceState?.getBoolean("resume") ?: false
        refreshAccess()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("requesting", requesting)
        outState.putBoolean("entering", entering)
        outState.putBoolean("leaving", leaving)
        outState.putBoolean("resume", grantedOnReturn)
        super.onSaveInstanceState(outState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN) entering = true
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!requesting) leaving = true
    }

    override fun onRestart() {
        super.onRestart()
        if (leaving && !requesting) entering = true
    }

    private fun refreshAccess() {
        blocked.value = !app.notifications.allowed()
        if (blocked.value) app.service?.stopMonitoring()
    }

    override fun onPause() {
        resumed = false
        super.onPause()
    }

    override fun onPostResume() {
        super.onPostResume()
        resumed = true
        leaving = false
        val wasBlocked = blocked.value
        refreshAccess()
        if (requesting || !(entering || grantedOnReturn || (wasBlocked && !blocked.value))) return
        entering = false
        grantedOnReturn = false
        app.error.value = null
        app.work {
            val saved = app.coordinator.enter(app.boot)
            if (!resumed) {
                entering = true
                return@work
            }
            refreshAccess()
            if (!blocked.value) {
                app.startIfAllowed()
            } else if (Build.VERSION.SDK_INT >= 33 && !saved.asked &&
                app.notifications.permissionMissing() &&
                !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
            ) {
                app.coordinator.recordPrompt()
                if (resumed) {
                    requesting = true
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    protected fun setMinimum(value: Int) {
        app.work { app.coordinator.changeThreshold { it.copy(minimum = value) } }
    }

    protected fun setMaximum(value: Int) {
        app.work { app.coordinator.changeThreshold { it.copy(maximum = value) } }
    }

    protected fun openNotificationSettings() {
        val options = listOf(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()),
        )
        for (intent in options) {
            try {
                startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
                // Some watches expose only the application details screen.
            } catch (_: SecurityException) {
                // Try the next public Settings destination.
            }
        }
        Toast.makeText(this, R.string.settings_unavailable, Toast.LENGTH_LONG).show()
    }
}
