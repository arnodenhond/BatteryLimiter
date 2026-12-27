package com.arnodenhond.batterylimiter.shared

data class Thresholds(val minimum: Int = 33, val maximum: Int = 66) {
    init {
        require(minimum in 0..49 && maximum in 51..100)
    }
}

internal data class Reading(val plugged: Int?, val level: Int?, val scale: Int?) {
    // Half up, including odd scales. The largest possible numerator fits comfortably in Long.
    fun percentage(): Int? {
        if (level == null || scale == null || scale <= 0 || level !in 0..scale) return null
        return ((100L * level + scale / 2L) / scale).toInt()
    }
}

internal data class Power(val connected: Boolean? = null, val suppressed: Boolean = false)

internal enum class Action { CONNECT, DISCONNECT }

internal data class Alert(val action: Action, val percent: Int)

internal data class Decision(
    val power: Power,
    val dismiss: Boolean = false,
    val alert: Alert? = null,
)

internal fun decide(previous: Power, thresholds: Thresholds, reading: Reading): Decision {
    val plugged = reading.plugged?.takeIf { it >= 0 } ?: return Decision(previous)
    val connected = plugged > 0
    val changed = previous.connected != null && previous.connected != connected
    val power = Power(connected, previous.suppressed && !changed)
    val percent = reading.percentage() ?: return Decision(power, dismiss = changed)
    val alert = when {
        power.suppressed -> null
        connected && percent > thresholds.maximum -> Alert(Action.DISCONNECT, percent)
        !connected && percent < thresholds.minimum -> Alert(Action.CONNECT, percent)
        else -> null
    }
    return Decision(power, dismiss = changed || alert == null, alert = alert)
}
