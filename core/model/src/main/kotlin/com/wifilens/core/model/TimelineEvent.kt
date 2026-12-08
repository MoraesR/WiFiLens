package com.wifilens.core.model

import kotlinx.serialization.Serializable

/**
 * Evento plotado como marcador vertical na Timeline Unificada (RF-30).
 *
 * Todo coletor — SDK ou ponte ADB — produz este mesmo tipo, o que permite ao
 * ForegroundService fundir as fontes com `merge()` sem conhecer a origem.
 */
@Serializable
data class TimelineEvent(
    val id: String,
    val clock: EventClock,
    val type: TimelineEventType,
    val severity: EventSeverity,
    val title: String,
    val detail: String? = null,
)

/** Marcacao manual disparada pelo operador durante o teste (RF-31). */
@Serializable
data class ManualTag(
    val label: String,
    val clock: EventClock,
)

/** Cenario SAR ativo (RF-24, RF-25) — preenchido apenas no Modo Engenharia. */
@Serializable
data class SarState(
    val clock: EventClock,
    val scenario: String,
    val proximitySensorNear: Boolean? = null,
    val txPowerBackoff: Boolean = false,
)

/** Cabecalho da sessao de captura, exportado junto dos dados (RF-32). */
@Serializable
data class SessionMetadata(
    val id: String,
    val startedAtUtcMs: Long,
    val endedAtUtcMs: Long? = null,
    val deviceModel: String,
    val androidRelease: String,
    val sdkInt: Int,
    val engineeringMode: Boolean = false,
    val note: String? = null,
)
