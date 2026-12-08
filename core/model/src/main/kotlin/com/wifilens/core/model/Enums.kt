package com.wifilens.core.model

import kotlinx.serialization.Serializable

/** Padrao Wi-Fi negociado no link ativo (RF-01). */
@Serializable
enum class WifiStandard(val label: String) {
    UNKNOWN("?"),
    LEGACY("802.11a/b/g"),
    N("Wi-Fi 4 (n)"),
    AC("Wi-Fi 5 (ac)"),
    AX("Wi-Fi 6 (ax)"),
    AD("802.11ad"),
    BE("Wi-Fi 7 (be)"),
}

/** Modo de operacao da pilha IP (RF-04). */
@Serializable
enum class IpStack(val label: String) {
    NONE("Sem IP"),
    IPV4_ONLY("IPv4-only"),
    IPV6_ONLY("IPv6-only"),
    DUAL_STACK("Dual-Stack"),
}

/** Seguranca anunciada pelo AP (RF-02). */
@Serializable
enum class SecurityType(val label: String) {
    UNKNOWN("?"),
    OPEN("Aberta"),
    OWE("OWE"),
    WEP("WEP"),
    WPA2_PSK("WPA2-PSK"),
    WPA3_SAE("WPA3-SAE"),
    WPA2_ENTERPRISE("WPA2-Enterprise"),
    WPA3_ENTERPRISE("WPA3-Enterprise"),
}

/** Banda de operacao derivada da frequencia. */
@Serializable
enum class WifiBand(val label: String) {
    UNKNOWN("?"),
    BAND_2_4("2.4 GHz"),
    BAND_5("5 GHz"),
    BAND_6("6 GHz"),
    BAND_60("60 GHz"),
}

/** Tipos de marcador vertical da Timeline Unificada (RF-30). */
@Serializable
enum class TimelineEventType(val label: String) {
    SESSION("Sessao"),
    L2_STATE("Estado L2"),
    ROAMING("Roaming"),
    CSA("CSA"),
    DFS("DFS"),
    L3_DROP("Queda L3"),
    SAR("SAR"),
    BRIDGE("Ponte ADB"),
    MANUAL_TAG("Marcacao"),
    TEST("Teste ativo"),
}

@Serializable
enum class EventSeverity { INFO, WARNING, CRITICAL }
