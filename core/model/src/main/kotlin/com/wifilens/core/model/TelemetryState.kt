package com.wifilens.core.model

/**
 * Estado agregado que o ForegroundService entrega a UI ja com throttling (RNF-04).
 *
 * Deliberadamente imutavel e sem tipos do Android: a mesma estrutura serve ao
 * dashboard, ao exportador e (no futuro) aos testes de instrumentacao.
 */
data class TelemetryState(
    val sessionId: String? = null,
    val running: Boolean = false,
    val snapshot: WifiSnapshot? = null,
    val l3: LinkL3State? = null,
    val events: List<TimelineEvent> = emptyList(),
    val series: List<TimelinePoint> = emptyList(),
    val ping: ParallelPingReport? = null,
    val scans: List<ScanEntry> = emptyList(),
    val sar: SarState? = null,
    val engineeringBridgeConnected: Boolean = false,
) {
    /** Badges da barra de status fixa (RF-29), na ordem em que aparecem. */
    val badges: List<String>
        get() = buildList {
            snapshot?.let { snap ->
                if (snap.isWifi7) add("Wi-Fi 7") else if (snap.standard != WifiStandard.UNKNOWN) add(snap.standard.label)
                if (snap.isMlo) add("MLO x${snap.mloLinks.size}")
                if (snap.isDfsChannel) add("DFS")
                if (snap.isPasspoint) add("Passpoint")
            }
            l3?.let { add(it.stackLabel) }
            sar?.let { add("SAR: ${it.scenario}") }
            if (engineeringBridgeConnected) add("ADB Bridge")
        }
}

/** Ponto da serie temporal plotada no grafico (RF-30). */
data class TimelinePoint(
    val clock: EventClock,
    val rssiDbm: Int?,
    val latencyMs: Double?,
)
