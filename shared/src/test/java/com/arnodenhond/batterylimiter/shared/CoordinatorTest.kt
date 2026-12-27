package com.arnodenhond.batterylimiter.shared

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CoordinatorTest {
    @get:Rule val folder = TemporaryFolder()

    private class Memory : Store {
        override val data = MutableStateFlow(Saved())
        var beforeWrite: suspend () -> Unit = {}
        override suspend fun update(change: (Saved) -> Saved): Saved {
            beforeWrite()
            return change(data.value).also { data.value = it }
        }
    }

    private val memory = Memory()
    private val requests = mutableListOf<String>()
    private var allowed = true
    private var visible: String? = null
    private val alerts = object : Alerts {
        override fun allowed() = allowed
        override fun matches(token: String) = token == visible
        override fun dismiss() {
            requests += "dismiss"
            visible = null
        }
        override fun show(alert: Alert) {
            requests += alert.action.name
            if (visible == null) visible = requests.size.toString()
        }
    }
    private val engine = MonitoringCoordinator(memory, alerts)
    private val high = Reading(1, 80, 100)
    private val low = Reading(0, 10, 100)

    @Test fun dataStorePersistsAcrossCoordinatorRecreationAndReboot() = runTest {
        val file = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.root.resolve("settings.preferences_pb")
        }
        val store = SettingsStore(file)
        val first = MonitoringCoordinator(store, alerts)
        assertEquals(Saved(), store.data.first())
        assertFalse(first.bootCompleted(10))
        first.enter(10)
        first.recordPrompt()
        first.changeThreshold { it.copy(maximum = 75) }
        first.battery(high) { true }
        first.silence(10, visible!!)
        val second = MonitoringCoordinator(SettingsStore(file), alerts)
        assertFalse(second.bootCompleted(10))
        assertTrue(second.canMonitor(10))
        assertEquals(Power(true, true), store.data.first().power)
        assertTrue(second.bootCompleted(11))
        assertEquals(Saved(Thresholds(33, 75), Power(), 11, true), store.data.first())
        assertFalse(second.bootCompleted(11))
    }

    @Test fun stopRetainsAlertAndSilenceWorksWhileStopped() = runTest {
        engine.enter(15)
        engine.battery(high) { true }
        engine.stop(15)
        assertFalse(engine.bootCompleted(15))
        assertFalse(engine.canMonitor(15))
        assertEquals(listOf("DISCONNECT"), requests)
        engine.silence(15, visible!!)
        assertTrue(memory.data.value.power.suppressed)
        assertNull(visible)
        assertFalse(engine.canMonitor(15))
        engine.enter(15)
        assertTrue(engine.canMonitor(15))
        engine.battery(high) { true }
        assertNull(visible)
        engine.battery(low) { true }
        assertFalse(memory.data.value.power.suppressed)
        assertEquals(listOf("dismiss", "CONNECT"), requests.takeLast(2))
    }

    @Test fun repeatedBroadcastsSwipeEditsAndStaleActions() = runTest {
        engine.enter(3)
        engine.battery(high) { true }
        val old = visible!!
        visible = null // system swipe has no application action
        engine.battery(high) { true }
        engine.battery(high) { true }
        assertEquals(List(3) { "DISCONNECT" }, requests)
        engine.changeThreshold { it.copy(maximum = 90) }
        assertEquals(3, requests.size)
        engine.battery(high) { true }
        assertNull(visible)
        engine.battery(low) { true }
        engine.silence(3, old)
        assertNotNull(visible)
        assertFalse(memory.data.value.power.suppressed)
        engine.silence(4, visible!!)
        assertFalse(memory.data.value.power.suppressed)
    }

    @Test fun deniedOrRevokedNeverDelivers() = runTest {
        allowed = false
        engine.enter(1)
        assertFalse(engine.canMonitor(1))
        assertFalse(engine.bootCompleted(2))
        engine.battery(high) { true }
        assertTrue(requests.isEmpty())
        allowed = true
        memory.beforeWrite = { allowed = false }
        engine.battery(high) { true }
        assertTrue(requests.isEmpty())
    }

    @Test fun teardownInvalidatesInFlightAndWaitingEvents() = runTest {
        engine.enter(1)
        val writing = CompletableDeferred<Unit>()
        val resume = CompletableDeferred<Unit>()
        memory.beforeWrite = { writing.complete(Unit); resume.await() }
        var active = true
        launch { engine.battery(high) { active } }
        writing.await()
        val second = launch { engine.battery(low) { active } }
        active = false
        resume.complete(Unit)
        second.join()
        assertTrue(requests.isEmpty())
    }

    @Test fun silenceWaitsForCommit() = runTest {
        engine.enter(1)
        engine.battery(low) { true }
        memory.beforeWrite = { assertNotNull(visible) }
        engine.silence(1, visible!!)
        assertTrue(memory.data.value.power.suppressed)
        assertNull(visible)
    }
}
