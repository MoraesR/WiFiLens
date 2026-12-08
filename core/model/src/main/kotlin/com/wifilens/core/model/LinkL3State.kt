package com.wifilens.core.model

import kotlinx.serialization.Serializable

/**
 * Estado da camada de rede (RF-04, RF-05).
 *
 * O CLAT aparece como interface propria (`v4-wlan0`) quando a rede e IPv6-only e o
 * Android sintetiza IPv4 — e justamente o caso que costuma passar despercebido em QA.
 */
@Serializable
data class LinkL3State(
    val clock: EventClock,
    val interfaceName: String? = null,
    val ipv4: String? = null,
    val ipv6Global: List<String> = emptyList(),
    val ipv6LinkLocal: String? = null,
    val gateway: String? = null,
    val dnsServers: List<String> = emptyList(),
    val nat64Prefix: String? = null,
    val clatInterface: String? = null,
    val hasInternet: Boolean = false,
    val isValidated: Boolean = false,
) {
    val hasClat: Boolean get() = clatInterface != null

    val stack: IpStack
        get() {
            val v4 = ipv4 != null
            val v6 = ipv6Global.isNotEmpty()
            return when {
                v4 && v6 -> IpStack.DUAL_STACK
                v4 -> IpStack.IPV4_ONLY
                v6 -> IpStack.IPV6_ONLY
                else -> IpStack.NONE
            }
        }

    /** Rotulo do badge da barra fixa (RF-29): distingue IPv6-only puro de IPv6-only com NAT64. */
    val stackLabel: String
        get() = when {
            stack == IpStack.IPV6_ONLY && (nat64Prefix != null || hasClat) -> "IPv6-only / NAT64"
            else -> stack.label
        }

    companion object {
        fun empty(clock: EventClock) = LinkL3State(clock = clock)
    }
}
