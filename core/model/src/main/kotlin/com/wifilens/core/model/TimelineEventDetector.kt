package com.wifilens.core.model

/**
 * Deriva eventos criticos comparando dois snapshots consecutivos (RF-09, RF-12, RF-13).
 *
 * E uma funcao pura de proposito: assim a classificacao de roaming e de CSA pode ser
 * testada em JVM com fixtures, sem emulador e sem AP de verdade — que e exatamente o
 * ponto fraco apontado no risco R2.
 */
object TimelineEventDetector {

    fun detect(previous: WifiSnapshot?, current: WifiSnapshot): List<TimelineEvent> {
        if (previous == null) return emptyList()
        val events = mutableListOf<TimelineEvent>()

        // --- Conexao / desconexao (RF-03) ---
        if (previous.connected && !current.connected) {
            events += event(current, TimelineEventType.L2_STATE, EventSeverity.CRITICAL, "Desconectado", previous.ssid)
            return events
        }
        if (!previous.connected && current.connected) {
            events += event(
                current, TimelineEventType.L2_STATE, EventSeverity.INFO, "Conectado",
                buildString {
                    append(current.ssid ?: "?")
                    current.bssid?.let { append(" · ").append(it) }
                },
            )
            return events
        }
        if (!current.connected) return events

        // --- Roaming: mesmo SSID, BSSID diferente (RF-09, RF-10) ---
        val sameSsid = previous.ssid != null && previous.ssid == current.ssid
        val bssidChanged = previous.bssid != null && current.bssid != null && previous.bssid != current.bssid
        if (sameSsid && bssidChanged) {
            val gap = current.clock.gapMsSince(previous.clock)
            events += event(
                current, TimelineEventType.ROAMING, EventSeverity.WARNING,
                "Roaming: ${previous.bssid} → ${current.bssid}",
                "RSSI ${previous.rssiDbm ?: "?"} → ${current.rssiDbm ?: "?"} dBm · " +
                    "canal ${previous.channel ?: "?"} → ${current.channel ?: "?"} · " +
                    "janela de deteccao ${"%.0f".format(gap)} ms",
            )
        }

        // --- CSA: mesmo BSSID, frequencia diferente, sem desconexao (RF-12, RF-13) ---
        val sameBssid = previous.bssid != null && previous.bssid == current.bssid
        val freqChanged = previous.frequencyMhz != null &&
            current.frequencyMhz != null &&
            previous.frequencyMhz != current.frequencyMhz
        if (sameBssid && freqChanged) {
            val toDfs = current.isDfsChannel
            events += event(
                current,
                if (toDfs) TimelineEventType.DFS else TimelineEventType.CSA,
                EventSeverity.CRITICAL,
                "CSA: canal ${previous.channel ?: "?"} → ${current.channel ?: "?"}",
                buildString {
                    append(previous.frequencyMhz).append(" → ").append(current.frequencyMhz).append(" MHz")
                    if (toDfs) append(" · canal DFS")
                    if (previous.isDfsChannel && !toDfs) append(" · saiu de canal DFS")
                },
            )
        }

        // --- Mudanca de estado do supplicant (RF-03) ---
        if (previous.supplicantState != current.supplicantState && current.supplicantState != null) {
            events += event(
                current, TimelineEventType.L2_STATE, EventSeverity.INFO,
                "Supplicant: ${current.supplicantState}", previous.supplicantState,
            )
        }

        // --- Entrou ou saiu de MLO (RF-08) ---
        if (previous.mloLinks.size != current.mloLinks.size) {
            events += event(
                current, TimelineEventType.L2_STATE, EventSeverity.WARNING,
                "MLO: ${previous.mloLinks.size} → ${current.mloLinks.size} links",
                current.mloLinks.joinToString { "link ${it.linkId} @ ${it.band.label}" }.ifEmpty { null },
            )
        }

        return events
    }

    private fun event(
        snapshot: WifiSnapshot,
        type: TimelineEventType,
        severity: EventSeverity,
        title: String,
        detail: String?,
    ) = TimelineEvent(
        id = "${type.name}-${snapshot.clock.utcMs}-${title.hashCode()}",
        clock = snapshot.clock,
        type = type,
        severity = severity,
        title = title,
        detail = detail,
    )
}
