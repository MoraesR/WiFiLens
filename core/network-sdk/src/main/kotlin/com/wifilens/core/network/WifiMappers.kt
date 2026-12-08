package com.wifilens.core.network

import android.net.wifi.ScanResult
import android.net.wifi.WifiInfo
import com.wifilens.core.model.SecurityType
import com.wifilens.core.model.WifiStandard

/** Conversoes entre os tipos do framework e o modelo de dominio. */
internal object WifiMappers {

    fun standardOf(raw: Int): WifiStandard = when (raw) {
        ScanResult.WIFI_STANDARD_LEGACY -> WifiStandard.LEGACY
        ScanResult.WIFI_STANDARD_11N -> WifiStandard.N
        ScanResult.WIFI_STANDARD_11AC -> WifiStandard.AC
        ScanResult.WIFI_STANDARD_11AX -> WifiStandard.AX
        ScanResult.WIFI_STANDARD_11AD -> WifiStandard.AD
        ScanResult.WIFI_STANDARD_11BE -> WifiStandard.BE
        else -> WifiStandard.UNKNOWN
    }

    fun channelWidthMhz(raw: Int): Int? = when (raw) {
        ScanResult.CHANNEL_WIDTH_20MHZ -> 20
        ScanResult.CHANNEL_WIDTH_40MHZ -> 40
        ScanResult.CHANNEL_WIDTH_80MHZ -> 80
        ScanResult.CHANNEL_WIDTH_80MHZ_PLUS_MHZ -> 160
        ScanResult.CHANNEL_WIDTH_160MHZ -> 160
        ScanResult.CHANNEL_WIDTH_320MHZ -> 320
        else -> null
    }

    /** Tipo de seguranca do link ativo — disponivel a partir do Android 12 (RF-02). */
    fun securityOf(raw: Int): SecurityType = when (raw) {
        WifiInfo.SECURITY_TYPE_OPEN -> SecurityType.OPEN
        WifiInfo.SECURITY_TYPE_OWE -> SecurityType.OWE
        WifiInfo.SECURITY_TYPE_WEP -> SecurityType.WEP
        WifiInfo.SECURITY_TYPE_PSK -> SecurityType.WPA2_PSK
        WifiInfo.SECURITY_TYPE_SAE -> SecurityType.WPA3_SAE
        WifiInfo.SECURITY_TYPE_EAP -> SecurityType.WPA2_ENTERPRISE
        WifiInfo.SECURITY_TYPE_EAP_WPA3_ENTERPRISE,
        WifiInfo.SECURITY_TYPE_EAP_WPA3_ENTERPRISE_192_BIT,
        -> SecurityType.WPA3_ENTERPRISE
        else -> SecurityType.UNKNOWN
    }

    /**
     * Fallback para Android 11, onde `getCurrentSecurityType()` ainda nao existe:
     * le a string `capabilities` do `ScanResult` (RF-02).
     */
    fun securityOfCapabilities(capabilities: String?): SecurityType {
        val caps = capabilities ?: return SecurityType.UNKNOWN
        return when {
            caps.contains("SAE") && caps.contains("EAP") -> SecurityType.WPA3_ENTERPRISE
            caps.contains("SAE") -> SecurityType.WPA3_SAE
            caps.contains("EAP_WPA3") || caps.contains("SUITE_B") -> SecurityType.WPA3_ENTERPRISE
            caps.contains("EAP") -> SecurityType.WPA2_ENTERPRISE
            caps.contains("OWE") -> SecurityType.OWE
            caps.contains("PSK") -> SecurityType.WPA2_PSK
            caps.contains("WEP") -> SecurityType.WEP
            else -> SecurityType.OPEN
        }
    }

    /** O framework devolve o SSID entre aspas; a UI nao deve exibi-las. */
    fun unquote(ssid: String?): String? = ssid
        ?.removeSurrounding("\"")
        ?.takeUnless { it.isBlank() || it == WifiManagerUnknownSsid }

    private const val WifiManagerUnknownSsid = "<unknown ssid>"

    /** RSSI invalido e sinalizado como -127 pelo framework. */
    fun rssiOrNull(rssi: Int): Int? = rssi.takeIf { it != INVALID_RSSI && it < 0 }

    /** Link speed desconhecido vem como -1. */
    fun speedOrNull(mbps: Int): Int? = mbps.takeIf { it > 0 }

    const val INVALID_RSSI = -127
}
