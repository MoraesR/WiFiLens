package com.wifilens.core.model

import kotlinx.serialization.Serializable

/**
 * Rede vizinha vista no scan de espectro (RF-02).
 *
 * Os tres flags de mobilidade vem do parsing dos Information Elements do beacon,
 * nao de heuristica sobre o nome da rede.
 */
@Serializable
data class ScanEntry(
    val ssid: String,
    val bssid: String,
    val rssiDbm: Int,
    val frequencyMhz: Int,
    val channelWidthMhz: Int?,
    val security: SecurityType,
    val standard: WifiStandard = WifiStandard.UNKNOWN,
    val supports80211k: Boolean = false,
    val supports80211v: Boolean = false,
    val supports80211r: Boolean = false,
    val isPasspoint: Boolean = false,
    val timestampUtcMs: Long,
) {
    val channel: Int? get() = WifiChannels.channelOf(frequencyMhz)
    val band: WifiBand get() = WifiChannels.bandOf(frequencyMhz)
    val isDfs: Boolean get() = WifiChannels.isDfs(frequencyMhz)

    /** Rotulo compacto dos padroes de mobilidade, para a lista de vizinhos. */
    val mobilityLabel: String
        get() = buildList {
            if (supports80211k) add("k")
            if (supports80211v) add("v")
            if (supports80211r) add("r")
        }.joinToString("/").ifEmpty { "—" }
}
