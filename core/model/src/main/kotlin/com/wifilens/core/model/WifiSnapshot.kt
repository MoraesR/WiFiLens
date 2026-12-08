package com.wifilens.core.model

import kotlinx.serialization.Serializable

/** Um link afiliado do Multi-Link Operation (RF-08). */
@Serializable
data class MloLink(
    val linkId: Int,
    val frequencyMhz: Int,
    val channel: Int?,
    val band: WifiBand,
    val rssiDbm: Int?,
    val txSpeedMbps: Int?,
    val rxSpeedMbps: Int?,
    val state: String,
)

/**
 * Fotografia do link Wi-Fi em um instante (RF-01, RF-07, RF-08, RF-16).
 *
 * Campos nulos significam "nao disponivel nesta versao de Android ou neste OEM" —
 * a UI degrada graciosamente em vez de inventar valor (RNF-01).
 */
@Serializable
data class WifiSnapshot(
    val clock: EventClock,
    val connected: Boolean,
    val ssid: String? = null,
    val bssid: String? = null,
    val rssiDbm: Int? = null,
    val frequencyMhz: Int? = null,
    val channelWidthMhz: Int? = null,
    val standard: WifiStandard = WifiStandard.UNKNOWN,
    val txLinkSpeedMbps: Int? = null,
    val rxLinkSpeedMbps: Int? = null,
    val security: SecurityType = SecurityType.UNKNOWN,
    val supplicantState: String? = null,
    val isPasspoint: Boolean = false,
    val passpointFqdn: String? = null,
    val passpointFriendlyName: String? = null,
    val apMldMacAddress: String? = null,
    val mloLinks: List<MloLink> = emptyList(),
) {
    val channel: Int? get() = frequencyMhz?.let { WifiChannels.channelOf(it) }
    val band: WifiBand get() = frequencyMhz?.let { WifiChannels.bandOf(it) } ?: WifiBand.UNKNOWN
    val isDfsChannel: Boolean get() = frequencyMhz?.let { WifiChannels.isDfs(it) } == true
    val isWifi7: Boolean get() = standard == WifiStandard.BE
    val isMlo: Boolean get() = mloLinks.isNotEmpty()

    companion object {
        fun disconnected(clock: EventClock) = WifiSnapshot(clock = clock, connected = false)
    }
}
