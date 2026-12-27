package com.arnodenhond.batterylimiter.shared

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal interface Alerts {
    fun allowed(): Boolean
    fun dismiss()
    fun show(alert: Alert)
    fun matches(token: String): Boolean
}

// All entry points run on Main. Stop also invalidates the current service synchronously,
// so a callback suspended in a disk write can't post after the user taps Stop.
internal class MonitoringCoordinator(private val store: Store, private val alerts: Alerts) {
    private val mutex = Mutex()

    suspend fun changeThreshold(change: (Thresholds) -> Thresholds) = mutex.withLock {
        store.update { it.copy(thresholds = change(it.thresholds)) }
    }

    suspend fun enter(boot: Int): Saved = mutex.withLock {
        store.update { it.onBoot(boot).copy(stoppedAt = null) }
    }

    suspend fun recordPrompt() = mutex.withLock {
        store.update { it.copy(asked = true) }
    }

    // A recorded boot doubles as the first-use marker. An entry that beat BOOT_COMPLETED
    // has already reconciled that boot, even if the user has since stopped the service.
    suspend fun bootCompleted(boot: Int): Boolean = mutex.withLock {
        val previous = store.data.first().boot
        if (previous == null || previous == boot) return@withLock false
        store.update { it.onBoot(boot) }
        alerts.allowed()
    }

    suspend fun canMonitor(boot: Int): Boolean = mutex.withLock {
        val state = store.update { it.onBoot(boot) }
        state.stoppedAt != boot && alerts.allowed()
    }

    suspend fun stop(boot: Int) = mutex.withLock {
        store.update { it.copy(stoppedAt = boot) }
    }

    suspend fun battery(reading: Reading, active: () -> Boolean) = mutex.withLock {
        if (!active() || !alerts.allowed()) return@withLock
        val current = store.data.first()
        if (!active()) return@withLock
        val next = decide(current.power, current.thresholds, reading)
        if (next.power != current.power) store.update { it.copy(power = next.power) }
        if (!active() || !alerts.allowed()) return@withLock
        if (next.dismiss) alerts.dismiss()
        next.alert?.let(alerts::show)
    }

    suspend fun silence(boot: Int, token: String) = mutex.withLock {
        val current = store.data.first()
        if (current.boot != boot || !alerts.matches(token)) return@withLock
        store.update { it.copy(power = it.power.copy(suppressed = true)) }
        alerts.dismiss()
    }
}
