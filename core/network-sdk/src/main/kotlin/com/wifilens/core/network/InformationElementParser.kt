package com.wifilens.core.network

import android.net.wifi.ScanResult
import android.os.Build
import androidx.annotation.RequiresApi

/**
 * Le os Information Elements do beacon para descobrir o suporte real a 802.11k/v/r (RF-02).
 *
 * Isso importa porque o anuncio de mobilidade nao aparece em nenhum campo pronto do
 * `ScanResult`: sem ler os IEs, a unica alternativa seria adivinhar pelo nome da rede.
 */
internal object InformationElementParser {

    private const val EID_MOBILITY_DOMAIN = 54 // 802.11r — Mobility Domain
    private const val EID_RM_ENABLED_CAPABILITIES = 70 // 802.11k — Radio Measurement
    private const val EID_EXTENDED_CAPABILITIES = 127 // 802.11v vive aqui, no bit 19

    data class MobilitySupport(
        val supports80211k: Boolean = false,
        val supports80211v: Boolean = false,
        val supports80211r: Boolean = false,
    )

    @RequiresApi(Build.VERSION_CODES.R)
    fun parse(scanResult: ScanResult): MobilitySupport {
        val elements = runCatching { scanResult.informationElements }.getOrNull() ?: return MobilitySupport()
        var k = false
        var v = false
        var r = false

        for (element in elements) {
            when (element.id) {
                EID_MOBILITY_DOMAIN -> r = true
                EID_RM_ENABLED_CAPABILITIES -> k = true
                EID_EXTENDED_CAPABILITIES -> v = supportsBssTransition(element)
            }
        }
        return MobilitySupport(supports80211k = k, supports80211v = v, supports80211r = r)
    }

    /**
     * BSS Transition Management e o bit 19 das Extended Capabilities — ou seja,
     * bit 3 do terceiro octeto.
     */
    @RequiresApi(Build.VERSION_CODES.R)
    private fun supportsBssTransition(element: ScanResult.InformationElement): Boolean {
        val buffer = runCatching { element.bytes }.getOrNull() ?: return false
        val bytes = ByteArray(buffer.remaining())
        buffer.duplicate().get(bytes)
        if (bytes.size < 3) return false
        return (bytes[2].toInt() and 0x08) != 0
    }
}
