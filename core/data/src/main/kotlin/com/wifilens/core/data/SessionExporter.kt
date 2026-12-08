package com.wifilens.core.data

import com.wifilens.core.data.db.SnapshotEntity
import com.wifilens.core.data.db.TimelineEventEntity
import com.wifilens.core.data.db.WifiLensDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.io.Writer
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Exportacao de sessao em CSV e JSON (RF-32).
 *
 * Ambos os formatos sao escritos em streaming, pagina a pagina: uma sessao longa pode
 * ter dezenas de milhares de linhas, e montar a arvore inteira em memoria antes de
 * serializar e exatamente o caminho para o OOM que a decisao D4 quer evitar.
 */
@Singleton
class SessionExporter @Inject constructor(
    private val database: WifiLensDatabase,
) {

    suspend fun exportCsv(sessionId: String, output: OutputStream): Int = withContext(Dispatchers.IO) {
        var written = 0
        output.bufferedWriter().use { writer ->
            writer.appendLine(CSV_HEADER)
            forEachSnapshotPage(sessionId) { page ->
                page.forEach { snapshot ->
                    writer.appendLine(snapshot.toCsvRow())
                    written++
                }
            }
        }
        written
    }

    suspend fun exportJson(sessionId: String, output: OutputStream): Int = withContext(Dispatchers.IO) {
        var written = 0
        output.bufferedWriter().use { writer ->
            val session = database.sessionDao().find(sessionId)
            writer.append("{\"session\":")
            writer.append(session?.let { exportJson.encodeToString(it.toModel()) } ?: "null")

            writer.append(",\"snapshots\":[")
            var first = true
            forEachSnapshotPage(sessionId) { page ->
                page.forEach { snapshot ->
                    if (!first) writer.append(',')
                    writer.append(exportJson.encodeToString(snapshot.toExportModel()))
                    first = false
                    written++
                }
            }
            writer.append("]")

            writer.append(",\"events\":[")
            var firstEvent = true
            forEachEventPage(sessionId) { page ->
                page.forEach { event ->
                    if (!firstEvent) writer.append(',')
                    writer.append(exportJson.encodeToString(event.toModel()))
                    firstEvent = false
                }
            }
            writer.append("]}")
            writer.flushSafely()
        }
        written
    }

    private suspend fun forEachSnapshotPage(
        sessionId: String,
        block: (List<SnapshotEntity>) -> Unit,
    ) {
        var offset = 0
        while (true) {
            val page = database.snapshotDao().page(sessionId, PAGE_SIZE, offset)
            if (page.isEmpty()) return
            block(page)
            if (page.size < PAGE_SIZE) return
            offset += PAGE_SIZE
        }
    }

    private suspend fun forEachEventPage(
        sessionId: String,
        block: (List<TimelineEventEntity>) -> Unit,
    ) {
        var offset = 0
        while (true) {
            val page = database.timelineEventDao().page(sessionId, PAGE_SIZE, offset)
            if (page.isEmpty()) return
            block(page)
            if (page.size < PAGE_SIZE) return
            offset += PAGE_SIZE
        }
    }

    private fun Writer.flushSafely() = runCatching { flush() }

    private companion object {
        const val PAGE_SIZE = 500

        val CSV_HEADER = listOf(
            "utc_ms", "iso_utc", "elapsed_nanos", "connected", "ssid", "bssid", "rssi_dbm",
            "frequency_mhz", "channel", "channel_width_mhz", "standard", "tx_mbps", "rx_mbps",
            "security", "supplicant_state", "passpoint_fqdn", "ap_mld_mac", "mlo_links",
            "ip_stack", "ipv4", "ipv6_global", "gateway", "dns", "nat64_prefix", "clat_iface",
            "latency_v4_ms", "latency_v6_ms",
        ).joinToString(",")
    }
}

/** Projecao plana usada no JSON — espelha as colunas do CSV para os dois baterem. */
@kotlinx.serialization.Serializable
data class SnapshotExport(
    val utcMs: Long,
    val elapsedNanos: Long,
    val connected: Boolean,
    val ssid: String? = null,
    val bssid: String? = null,
    val rssiDbm: Int? = null,
    val frequencyMhz: Int? = null,
    val channel: Int? = null,
    val channelWidthMhz: Int? = null,
    val standard: String,
    val txLinkSpeedMbps: Int? = null,
    val rxLinkSpeedMbps: Int? = null,
    val security: String,
    val supplicantState: String? = null,
    val passpointFqdn: String? = null,
    val apMldMacAddress: String? = null,
    val mloLinks: List<com.wifilens.core.model.MloLink> = emptyList(),
    val ipStack: String? = null,
    val ipv4: String? = null,
    val ipv6Global: List<String> = emptyList(),
    val gateway: String? = null,
    val dnsServers: List<String> = emptyList(),
    val nat64Prefix: String? = null,
    val clatInterface: String? = null,
    val latencyV4Ms: Double? = null,
    val latencyV6Ms: Double? = null,
)

internal fun SnapshotEntity.toExportModel() = SnapshotExport(
    utcMs = utcMs,
    elapsedNanos = elapsedNanos,
    connected = connected,
    ssid = ssid,
    bssid = bssid,
    rssiDbm = rssiDbm,
    frequencyMhz = frequencyMhz,
    channel = channel,
    channelWidthMhz = channelWidthMhz,
    standard = standard,
    txLinkSpeedMbps = txLinkSpeedMbps,
    rxLinkSpeedMbps = rxLinkSpeedMbps,
    security = security,
    supplicantState = supplicantState,
    passpointFqdn = passpointFqdn,
    apMldMacAddress = apMldMacAddress,
    mloLinks = decodeMloLinks(),
    ipStack = ipStack,
    ipv4 = ipv4,
    ipv6Global = ipv6Global?.split(' ')?.filter { it.isNotBlank() } ?: emptyList(),
    gateway = gateway,
    dnsServers = dnsServers?.split(' ')?.filter { it.isNotBlank() } ?: emptyList(),
    nat64Prefix = nat64Prefix,
    clatInterface = clatInterface,
    latencyV4Ms = latencyV4Ms,
    latencyV6Ms = latencyV6Ms,
)

internal fun SnapshotEntity.toCsvRow(): String = listOf(
    utcMs.toString(),
    IsoTime.format(utcMs),
    elapsedNanos.toString(),
    connected.toString(),
    ssid.orEmpty(),
    bssid.orEmpty(),
    rssiDbm?.toString().orEmpty(),
    frequencyMhz?.toString().orEmpty(),
    channel?.toString().orEmpty(),
    channelWidthMhz?.toString().orEmpty(),
    standard,
    txLinkSpeedMbps?.toString().orEmpty(),
    rxLinkSpeedMbps?.toString().orEmpty(),
    security,
    supplicantState.orEmpty(),
    passpointFqdn.orEmpty(),
    apMldMacAddress.orEmpty(),
    mloLinkCount.toString(),
    ipStack.orEmpty(),
    ipv4.orEmpty(),
    ipv6Global.orEmpty(),
    gateway.orEmpty(),
    dnsServers.orEmpty(),
    nat64Prefix.orEmpty(),
    clatInterface.orEmpty(),
    latencyV4Ms?.toString().orEmpty(),
    latencyV6Ms?.toString().orEmpty(),
).joinToString(",") { it.csvEscaped() }

/** Campos com virgula, aspas ou quebra de linha precisam de aspas duplas no CSV. */
private fun String.csvEscaped(): String =
    if (any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
        "\"" + replace("\"", "\"\"") + "\""
    } else {
        this
    }
