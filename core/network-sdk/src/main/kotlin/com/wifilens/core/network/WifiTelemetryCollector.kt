package com.wifilens.core.network

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.ScanResult
import android.net.wifi.SupplicantState
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.annotation.RequiresApi
import com.wifilens.core.model.MloLink
import com.wifilens.core.model.SecurityType
import com.wifilens.core.model.WifiBand
import com.wifilens.core.model.WifiChannels
import com.wifilens.core.model.WifiSnapshot
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import android.net.wifi.MloLink as FrameworkMloLink

/**
 * Coletor do link L2 ativo (RF-01, RF-07, RF-08, RF-16).
 *
 * Combina duas fontes porque nenhuma basta sozinha: o NetworkCallback avisa de
 * conexao e perda na hora, mas nao reemite a cada variacao de RSSI; a leitura
 * periodica do WifiInfo cobre essa lacuna com custo baixo (RNF-04).
 */
@Singleton
class WifiTelemetryCollector @Inject constructor(
    @ApplicationContext private val context: Context,
    private val scanCache: ScanCache,
    private val capabilities: DeviceCapabilities,
) {
    private val wifiManager: WifiManager = context.getSystemService(WifiManager::class.java)
    private val connectivityManager: ConnectivityManager =
        context.getSystemService(ConnectivityManager::class.java)

    fun snapshots(pollIntervalMs: Long = DEFAULT_POLL_MS): Flow<WifiSnapshot> = callbackFlow {
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(readSnapshot())
            }

            override fun onLost(network: Network) {
                trySend(WifiSnapshot.disconnected(Clocks.now()))
            }
        }

        runCatching { connectivityManager.registerNetworkCallback(request, callback) }

        val ticker = launch {
            while (isActive) {
                trySend(readSnapshot())
                delay(pollIntervalMs)
            }
        }

        awaitClose {
            ticker.cancel()
            runCatching { connectivityManager.unregisterNetworkCallback(callback) }
        }
    }

    /**
     * getConnectionInfo() esta deprecado desde o Android 12 em favor do
     * NetworkCapabilities.getTransportInfo(), mas continua sendo a unica forma de ler
     * o link fora do callback — que so dispara em mudanca significativa.
     */
    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    fun readSnapshot(): WifiSnapshot {
        val clock = Clocks.now()
        val info = runCatching { wifiManager.connectionInfo }.getOrNull()
            ?: return WifiSnapshot.disconnected(clock)

        if (info.supplicantState != SupplicantState.COMPLETED) {
            return WifiSnapshot.disconnected(clock).copy(supplicantState = info.supplicantState?.name)
        }

        val bssid = info.bssid?.takeUnless { it == INVALID_BSSID }
        val cached = scanCache.find(bssid)

        return WifiSnapshot(
            clock = clock,
            connected = true,
            ssid = WifiMappers.unquote(info.ssid),
            bssid = bssid,
            rssiDbm = WifiMappers.rssiOrNull(info.rssi),
            frequencyMhz = info.frequency.takeIf { it > 0 },
            // A largura de canal nao existe no WifiInfo: vem do scan do mesmo BSSID.
            channelWidthMhz = cached?.channelWidthMhz,
            standard = WifiMappers.standardOf(info.wifiStandard),
            txLinkSpeedMbps = WifiMappers.speedOrNull(info.txLinkSpeedMbps),
            rxLinkSpeedMbps = WifiMappers.speedOrNull(info.rxLinkSpeedMbps),
            security = securityOf(info, cached?.security),
            supplicantState = info.supplicantState?.name,
            isPasspoint = info.passpointFqdn != null,
            passpointFqdn = info.passpointFqdn,
            passpointFriendlyName = info.passpointProviderFriendlyName,
            apMldMacAddress = if (capabilities.supportsMlo) readApMldMac(info) else null,
            mloLinks = if (capabilities.supportsMlo) readMloLinks(info) else emptyList(),
        )
    }

    private fun securityOf(info: WifiInfo, fallback: SecurityType?): SecurityType {
        if (capabilities.supportsSecurityType) {
            val mapped = WifiMappers.securityOf(info.currentSecurityType)
            if (mapped != SecurityType.UNKNOWN) return mapped
        }
        return fallback ?: SecurityType.UNKNOWN
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun readApMldMac(info: WifiInfo): String? =
        runCatching { info.apMldMacAddress?.toString() }.getOrNull()

    /**
     * Links do Multi-Link Operation (RF-08).
     *
     * Preferimos os links associados — os que de fato carregam trafego — e so caimos
     * para a lista de afiliados quando aquela vem vazia.
     */
    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun readMloLinks(info: WifiInfo): List<MloLink> {
        val links = runCatching { info.associatedMloLinks }.getOrNull()
            ?.takeIf { it.isNotEmpty() }
            ?: runCatching { info.affiliatedMloLinks }.getOrNull()
            ?: return emptyList()

        return links.map { link ->
            val frequency = frequencyOf(link)
            MloLink(
                linkId = link.linkId,
                frequencyMhz = frequency ?: 0,
                channel = frequency?.let { WifiChannels.channelOf(it) } ?: link.channel.takeIf { it > 0 },
                band = frequency?.let { WifiChannels.bandOf(it) } ?: WifiBand.UNKNOWN,
                rssiDbm = WifiMappers.rssiOrNull(link.rssi),
                txSpeedMbps = WifiMappers.speedOrNull(link.txLinkSpeedMbps),
                rxSpeedMbps = WifiMappers.speedOrNull(link.rxLinkSpeedMbps),
                state = stateLabel(link.state),
            )
        }.sortedBy { it.linkId }
    }

    /** O MloLink expoe banda + canal; a frequencia central vem da conversao do framework. */
    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun frequencyOf(link: FrameworkMloLink): Int? = runCatching {
        ScanResult.convertChannelToFrequencyMhzIfSupported(link.channel, link.band).takeIf { it > 0 }
    }.getOrNull()

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun stateLabel(state: Int): String = when (state) {
        FrameworkMloLink.MLO_LINK_STATE_ACTIVE -> "ativo"
        FrameworkMloLink.MLO_LINK_STATE_IDLE -> "ocioso"
        FrameworkMloLink.MLO_LINK_STATE_UNASSOCIATED -> "nao associado"
        else -> "desconhecido"
    }

    private companion object {
        const val DEFAULT_POLL_MS = 1_000L

        /** O framework devolve este MAC quando falta permissao de localizacao. */
        const val INVALID_BSSID = "02:00:00:00:00:00"
    }
}
