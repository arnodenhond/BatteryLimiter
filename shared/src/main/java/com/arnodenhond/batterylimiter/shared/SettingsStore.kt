package com.arnodenhond.batterylimiter.shared

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal data class Saved(
    val thresholds: Thresholds = Thresholds(),
    val power: Power = Power(),
    val boot: Int? = null,
    val asked: Boolean = false,
    val stoppedAt: Int? = null,
) {
    fun onBoot(current: Int) = if (boot == current) this else copy(boot = current, power = Power())
}

internal interface Store {
    val data: Flow<Saved>
    suspend fun update(change: (Saved) -> Saved): Saved
}

internal val Context.preferences by preferencesDataStore(name = "limiter")

internal class SettingsStore(private val file: DataStore<Preferences>) : Store {
    private val minimum = intPreferencesKey("minimum")
    private val maximum = intPreferencesKey("maximum")
    private val connected = booleanPreferencesKey("lastConnected")
    private val suppressed = booleanPreferencesKey("suppressed")
    private val boot = intPreferencesKey("bootCount")
    private val asked = booleanPreferencesKey("asked")
    private val stoppedAt = intPreferencesKey("stoppedAt")

    private fun read(p: Preferences) = Saved(
        Thresholds(p[minimum] ?: 33, p[maximum] ?: 66),
        Power(p[connected], p[suppressed] ?: false),
        p[boot], p[asked] ?: false, p[stoppedAt],
    )

    override val data = file.data.map(::read)

    override suspend fun update(change: (Saved) -> Saved): Saved {
        val result = file.edit { p ->
            val old = read(p)
            val next = change(old)
            if (old == next) return@edit
            p[minimum] = next.thresholds.minimum
            p[maximum] = next.thresholds.maximum
            p[suppressed] = next.power.suppressed
            p[asked] = next.asked
            next.power.connected?.let { p[connected] = it } ?: p.remove(connected)
            next.boot?.let { p[boot] = it } ?: p.remove(boot)
            next.stoppedAt?.let { p[stoppedAt] = it } ?: p.remove(stoppedAt)
        }
        return read(result)
    }
}
