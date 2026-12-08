package com.wifilens.core.network

import com.wifilens.core.model.ScanEntry
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Ultimo scan visto, indexado por BSSID.
 *
 * Serve a um problema concreto: a largura de canal e os flags 802.11k/v/r nao estao
 * disponiveis no `WifiInfo` do link ativo, so no `ScanResult`. O coletor de link
 * consulta este cache para completar o snapshot sem acoplar-se ao scanner.
 */
@Singleton
class ScanCache @Inject constructor() {

    private val entries = ConcurrentHashMap<String, ScanEntry>()

    fun update(results: List<ScanEntry>) {
        results.forEach { entries[it.bssid.lowercase()] = it }
    }

    fun find(bssid: String?): ScanEntry? = bssid?.let { entries[it.lowercase()] }

    fun clear() = entries.clear()
}
