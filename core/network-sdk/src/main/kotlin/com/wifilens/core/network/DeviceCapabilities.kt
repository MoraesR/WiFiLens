package com.wifilens.core.network

import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Centraliza os guards de versao e de hardware (RNF-01 / E0.3).
 *
 * A UI consulta estas flags para esconder — em vez de quebrar — as features que o
 * aparelho ou a versao de Android nao suportam. Nenhum outro ponto do codigo deve
 * comparar `Build.VERSION.SDK_INT` diretamente.
 */
@Singleton
class DeviceCapabilities @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val wifiManager: WifiManager = context.getSystemService(WifiManager::class.java)
    private val packageManager: PackageManager = context.packageManager

    /** `WifiInfo.getCurrentSecurityType()` e a lista de IEs do scan chegaram no Android 12. */
    val supportsSecurityType: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    /** `NEARBY_WIFI_DEVICES` substitui a exigencia de localizacao para scan no Android 13. */
    val usesNearbyWifiPermission: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    /** MLO e MAC MLD so existem a partir do Android 14 (RF-08). */
    val supportsMlo: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE

    val supports6GHz: Boolean = runCatching { wifiManager.is6GHzBandSupported }.getOrDefault(false)

    val supportsWifi7: Boolean = runCatching {
        wifiManager.isWifiStandardSupported(ScanResult.WIFI_STANDARD_11BE)
    }.getOrDefault(false)

    val supportsTdls: Boolean = runCatching { wifiManager.isTdlsSupported }.getOrDefault(false)

    val supportsWifiAware: Boolean =
        packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_AWARE)

    val supportsRtt: Boolean =
        packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_RTT)

    val supportsWifiDirect: Boolean =
        packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT)

    /** Resumo legivel, exibido na tela de diagnostico e anexado ao export da sessao. */
    fun describe(): Map<String, Boolean> = mapOf(
        "MLO (Android 14+)" to supportsMlo,
        "Wi-Fi 7 (802.11be)" to supportsWifi7,
        "Banda 6 GHz" to supports6GHz,
        "TDLS" to supportsTdls,
        "Wi-Fi Aware (NAN)" to supportsWifiAware,
        "Wi-Fi RTT" to supportsRtt,
        "Wi-Fi Direct" to supportsWifiDirect,
    )
}
