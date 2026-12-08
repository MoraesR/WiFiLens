package com.wifilens.core.model

import kotlinx.serialization.Serializable

/**
 * Par de carimbos de tempo usado em todo evento do WiFiLens (decisao D6).
 *
 * [utcMs] sincroniza a timeline com `adb logcat -v epoch` e com o Wireshark;
 * [elapsedNanos] e monotonico e e o unico confiavel para medir gaps (roaming, CSA),
 * porque nao sofre com ajuste de relogio no meio da sessao.
 */
@Serializable
data class EventClock(
    val utcMs: Long,
    val elapsedNanos: Long,
) {
    /** Gap monotonico, em ms, entre este carimbo e um anterior. */
    fun gapMsSince(previous: EventClock): Double =
        (elapsedNanos - previous.elapsedNanos) / 1_000_000.0
}
