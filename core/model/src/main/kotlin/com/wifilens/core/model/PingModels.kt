package com.wifilens.core.model

import kotlinx.serialization.Serializable

/** Resultado de um unico eco ICMP (RF-06). */
@Serializable
data class PingSample(
    val clock: EventClock,
    val host: String,
    val ipv6: Boolean,
    val latencyMs: Double?,
) {
    val success: Boolean get() = latencyMs != null
}

/** Estatistica acumulada de uma das pilhas, para comparacao lado a lado (RF-06). */
@Serializable
data class PingStats(
    val host: String,
    val ipv6: Boolean,
    val sent: Int = 0,
    val received: Int = 0,
    val lastMs: Double? = null,
    val minMs: Double? = null,
    val maxMs: Double? = null,
    val avgMs: Double? = null,
) {
    val lossPercent: Double get() = if (sent == 0) 0.0 else (sent - received) * 100.0 / sent

    fun accumulate(sample: PingSample): PingStats {
        val latency = sample.latencyMs
        if (latency == null) return copy(sent = sent + 1, lastMs = null)
        val newReceived = received + 1
        val newAvg = ((avgMs ?: 0.0) * received + latency) / newReceived
        return copy(
            sent = sent + 1,
            received = newReceived,
            lastMs = latency,
            minMs = minOf(minMs ?: latency, latency),
            maxMs = maxOf(maxMs ?: latency, latency),
            avgMs = newAvg,
        )
    }
}

/** Comparacao IPv4 vs. IPv6 exibida lado a lado, incluindo resolucao DNS A/AAAA (RF-06). */
@Serializable
data class ParallelPingReport(
    val v4: PingStats,
    val v6: PingStats,
    val dnsResolveAMs: Long? = null,
    val dnsResolveAaaaMs: Long? = null,
    val running: Boolean = false,
)
