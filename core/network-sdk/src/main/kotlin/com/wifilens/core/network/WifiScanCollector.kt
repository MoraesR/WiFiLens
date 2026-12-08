package com.wifilens.core.network

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.WifiManager
import android.os.Build
import com.wifilens.core.model.ScanEntry
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Scanner de espectro (RF-02).
 *
 * Risco R1 na pratica: o Android limita `startScan()` a 4 chamadas por 2 minutos para
 * apps em foreground. Por isso o fluxo escuta o broadcast de resultados (que tambem
 * chega quando outro app ou o proprio sistema dispara o scan) e so pede scan novo
 * respeitando [minScanIntervalMs].
 */
@Singleton
class WifiScanCollector @Inject constructor(
    @ApplicationContext private val context: Context,
    private val scanCache: ScanCache,
) {
    private val wifiManager: WifiManager = context.getSystemService(WifiManager::class.java)

    @SuppressLint("MissingPermission")
    fun scans(minScanIntervalMs: Long = DEFAULT_SCAN_INTERVAL_MS): Flow<List<ScanEntry>> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                trySend(readResults())
            }
        }
        ContextCompat.registerReceiverNotExported(context, receiver, IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION))

        // Resultados que ja estiverem em cache no sistema aparecem de imediato.
        trySend(readResults())

        val ticker = launch {
            while (isActive) {
                runCatching { wifiManager.startScan() }
                delay(minScanIntervalMs)
            }
        }

        awaitClose {
            ticker.cancel()
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun readResults(): List<ScanEntry> {
        val results = runCatching { wifiManager.scanResults }.getOrDefault(emptyList())
        val nowMs = System.currentTimeMillis()
        val entries = results.mapNotNull { result ->
            val bssid = result.BSSID ?: return@mapNotNull null
            val mobility = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                InformationElementParser.parse(result)
            } else {
                InformationElementParser.MobilitySupport()
            }
            ScanEntry(
                ssid = WifiMappers.unquote(result.SSID) ?: "(oculta)",
                bssid = bssid,
                rssiDbm = result.level,
                frequencyMhz = result.frequency,
                channelWidthMhz = WifiMappers.channelWidthMhz(result.channelWidth),
                security = WifiMappers.securityOfCapabilities(result.capabilities),
                standard = WifiMappers.standardOf(result.wifiStandard),
                supports80211k = mobility.supports80211k,
                supports80211v = mobility.supports80211v,
                supports80211r = mobility.supports80211r,
                isPasspoint = result.capabilities?.contains("PASSPOINT") == true,
                timestampUtcMs = nowMs,
            )
        }.sortedByDescending { it.rssiDbm }

        scanCache.update(entries)
        return entries
    }

    private object ContextCompat {
        fun registerReceiverNotExported(context: Context, receiver: BroadcastReceiver, filter: IntentFilter) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(receiver, filter)
            }
        }
    }

    private companion object {
        /** Abaixo disso o sistema simplesmente ignora o pedido (risco R1). */
        const val DEFAULT_SCAN_INTERVAL_MS = 35_000L
    }
}
