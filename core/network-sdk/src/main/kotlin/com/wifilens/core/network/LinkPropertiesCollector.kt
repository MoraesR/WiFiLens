package com.wifilens.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.wifilens.core.model.LinkL3State
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.NetworkInterface
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Estado da camada 3 do link Wi-Fi (RF-04, RF-05).
 *
 * O ponto delicado aqui e o CLAT: numa rede IPv6-only o Android sintetiza IPv4 numa
 * interface separada (v4-wlan0), e um QA que olhe so o "tem IP v4?" conclui errado que
 * a rede e dual-stack. Por isso a interface e o prefixo NAT64 entram no modelo.
 */
@Singleton
class LinkPropertiesCollector @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val connectivityManager: ConnectivityManager =
        context.getSystemService(ConnectivityManager::class.java)

    fun states(): Flow<LinkL3State> = callbackFlow {
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()

        var lastProperties: LinkProperties? = null
        var hasInternet = false
        var validated = false

        fun emit() {
            trySend(toState(lastProperties, hasInternet, validated))
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
                lastProperties = linkProperties
                emit()
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                emit()
            }

            override fun onLost(network: Network) {
                lastProperties = null
                hasInternet = false
                validated = false
                emit()
            }
        }

        runCatching { connectivityManager.registerNetworkCallback(request, callback) }
        emit()

        awaitClose {
            runCatching { connectivityManager.unregisterNetworkCallback(callback) }
        }
    }

    private fun toState(
        properties: LinkProperties?,
        hasInternet: Boolean,
        validated: Boolean,
    ): LinkL3State {
        val clock = Clocks.now()
        if (properties == null) return LinkL3State.empty(clock)

        var ipv4: String? = null
        val ipv6Global = mutableListOf<String>()
        var ipv6LinkLocal: String? = null

        for (linkAddress in properties.linkAddresses) {
            when (val address = linkAddress.address) {
                is Inet4Address -> if (ipv4 == null) ipv4 = address.hostAddress
                is Inet6Address -> {
                    val text = address.hostAddress?.substringBefore('%')
                    if (address.isLinkLocalAddress) {
                        if (ipv6LinkLocal == null) ipv6LinkLocal = text
                    } else if (text != null) {
                        ipv6Global += text
                    }
                }
            }
        }

        val gateway = properties.routes
            .firstOrNull { it.isDefaultRoute }
            ?.gateway
            ?.hostAddress
            ?.substringBefore('%')

        // getStackedLinks() e @SystemApi, entao o CLAT e descoberto enumerando as
        // interfaces do proprio processo: o Android nomeia a sintetizada de v4-<iface>.
        val clatInterface = findClatInterface(properties.interfaceName)

        return LinkL3State(
            clock = clock,
            interfaceName = properties.interfaceName,
            ipv4 = ipv4,
            ipv6Global = ipv6Global,
            ipv6LinkLocal = ipv6LinkLocal,
            gateway = gateway,
            dnsServers = properties.dnsServers.mapNotNull { it.hostAddress?.substringBefore('%') },
            nat64Prefix = properties.nat64Prefix?.toString(),
            clatInterface = clatInterface,
            hasInternet = hasInternet,
            isValidated = validated,
        )
    }

    /**
     * Procura a interface CLAT correspondente (v4-wlan0 para wlan0). Enumerar interfaces
     * e barato e, ao contrario do prefixo NAT64, funciona mesmo quando a rede usa 464XLAT
     * sem anunciar o prefixo via RA.
     */
    private fun findClatInterface(baseInterface: String?): String? {
        val expected = baseInterface?.let { "v4-$it" }
        return runCatching {
            NetworkInterface.getNetworkInterfaces()
                ?.toList()
                ?.map { it.name }
                ?.firstOrNull { name ->
                    if (expected != null) name == expected else name.startsWith("v4-")
                }
        }.getOrNull()
    }
}
