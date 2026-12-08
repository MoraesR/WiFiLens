package com.wifilens.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wifilens.core.model.EventSeverity
import com.wifilens.core.model.TelemetryState
import com.wifilens.core.model.TimelineEvent
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Dashboard do Modo Padrao (E2).
 *
 * Deliberadamente sem estado proprio: recebe [TelemetryState] e devolve intencoes.
 * Isso mantem o modulo de feature livre do ForegroundService e permite preview sem
 * Wi-Fi nenhum.
 */
@Composable
fun DashboardScreen(
    state: TelemetryState,
    onToggleSession: () -> Unit,
    onManualTag: (String) -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { StatusBadgeBar(state) }
        item { SessionControls(state, onToggleSession, onExportCsv, onExportJson) }
        item { LinkCard(state) }
        if (state.snapshot?.isMlo == true) {
            item { MloCard(state) }
        }
        item { IpStackCard(state) }
        item { PingCard(state) }
        item { ManualTagRow(onManualTag) }
        item { TimelineChart(state.series) }
        item { ScanCard(state) }
        item {
            Text(
                text = "Timeline de eventos",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        items(state.events, key = { it.id }) { event ->
            TimelineRow(event)
        }
        if (state.events.isEmpty()) {
            item { EmptyHint() }
        }
    }
}

@Composable
private fun SessionControls(
    state: TelemetryState,
    onToggleSession: () -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(onClick = onToggleSession) {
            Text(if (state.running) "Encerrar sessão" else "Iniciar sessão")
        }
        OutlinedButton(onClick = onExportCsv, enabled = state.sessionId != null) { Text("CSV") }
        OutlinedButton(onClick = onExportJson, enabled = state.sessionId != null) { Text("JSON") }
    }
}

@Composable
private fun LinkCard(state: TelemetryState) {
    val snapshot = state.snapshot
    InfoCard(title = "Link L2") {
        if (snapshot == null || !snapshot.connected) {
            Text("Sem conexão Wi-Fi", style = MaterialTheme.typography.bodyMedium)
            return@InfoCard
        }
        Field("SSID", snapshot.ssid ?: "—")
        Field("BSSID", snapshot.bssid ?: "—", monospace = true)
        Field("RSSI", snapshot.rssiDbm?.let { "$it dBm" } ?: "—")
        Field(
            "Canal",
            buildString {
                append(snapshot.channel?.toString() ?: "—")
                snapshot.frequencyMhz?.let { append(" (").append(it).append(" MHz)") }
                append(" · ").append(snapshot.band.label)
                if (snapshot.isDfsChannel) append(" · DFS")
            },
        )
        Field("Largura", snapshot.channelWidthMhz?.let { "$it MHz" } ?: "—")
        Field("Padrão", snapshot.standard.label)
        Field(
            "Link speed",
            "Tx ${snapshot.txLinkSpeedMbps ?: "—"} / Rx ${snapshot.rxLinkSpeedMbps ?: "—"} Mbps",
        )
        Field("Segurança", snapshot.security.label)
        snapshot.passpointFqdn?.let { Field("Passpoint", it) }
        snapshot.supplicantState?.let { Field("Supplicant", it) }
    }
}

@Composable
private fun MloCard(state: TelemetryState) {
    val snapshot = state.snapshot ?: return
    InfoCard(title = "Multi-Link Operation") {
        Field("MAC MLD do AP", snapshot.apMldMacAddress ?: "—", monospace = true)
        snapshot.mloLinks.forEach { link ->
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Field(
                "Link ${link.linkId}",
                buildString {
                    append(link.band.label)
                    link.channel?.let { append(" · canal ").append(it) }
                    append(" · ").append(link.rssiDbm?.let { "$it dBm" } ?: "—")
                    append(" · Tx ").append(link.txSpeedMbps ?: "—")
                    append("/Rx ").append(link.rxSpeedMbps ?: "—").append(" Mbps")
                    append(" · ").append(link.state)
                },
            )
        }
    }
}

@Composable
private fun IpStackCard(state: TelemetryState) {
    val l3 = state.l3
    InfoCard(title = "Camada IP") {
        if (l3 == null) {
            Text("Sem dados L3", style = MaterialTheme.typography.bodyMedium)
            return@InfoCard
        }
        Field("Pilha", l3.stackLabel)
        Field("Interface", l3.interfaceName ?: "—")
        Field("IPv4", l3.ipv4 ?: "—", monospace = true)
        Field("IPv6 global", l3.ipv6Global.firstOrNull() ?: "—", monospace = true)
        Field("IPv6 link-local", l3.ipv6LinkLocal ?: "—", monospace = true)
        Field("Gateway", l3.gateway ?: "—", monospace = true)
        Field("DNS", l3.dnsServers.joinToString(", ").ifEmpty { "—" }, monospace = true)
        l3.nat64Prefix?.let { Field("NAT64", it, monospace = true) }
        l3.clatInterface?.let { Field("CLAT", it, monospace = true) }
        Field("Validada", if (l3.isValidated) "sim" else "não")
    }
}

@Composable
private fun PingCard(state: TelemetryState) {
    val ping = state.ping
    InfoCard(title = "IPv4 vs. IPv6") {
        if (ping == null) {
            Text("Inicie a sessão para medir", style = MaterialTheme.typography.bodyMedium)
            return@InfoCard
        }
        Field(
            "IPv4 (${ping.v4.host})",
            "últ. ${ping.v4.lastMs?.fmt() ?: "—"} ms · méd. ${ping.v4.avgMs?.fmt() ?: "—"} ms · " +
                "perda ${ping.v4.lossPercent.fmt()}%",
        )
        Field(
            "IPv6 (${ping.v6.host})",
            "últ. ${ping.v6.lastMs?.fmt() ?: "—"} ms · méd. ${ping.v6.avgMs?.fmt() ?: "—"} ms · " +
                "perda ${ping.v6.lossPercent.fmt()}%",
        )
        Field("DNS A", ping.dnsResolveAMs?.let { "$it ms" } ?: "—")
        Field("DNS AAAA", ping.dnsResolveAaaaMs?.let { "$it ms" } ?: "—")
    }
}

/**
 * Scanner de espectro (RF-02).
 *
 * A coluna "k/v/r" vem do parsing dos Information Elements do beacon — e o dado que
 * diz, antes do teste, se aquele AP sequer anuncia roaming assistido.
 */
@Composable
private fun ScanCard(state: TelemetryState) {
    InfoCard(title = "Vizinhança (${state.scans.size} redes)") {
        if (state.scans.isEmpty()) {
            Text(
                text = "Nenhum scan ainda. O Android limita a 4 scans por 2 minutos; " +
                    "o app respeita esse teto e também aproveita scans de outros apps.",
                style = MaterialTheme.typography.bodySmall,
            )
            return@InfoCard
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Rede", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.38f))
            Text("Canal", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.2f))
            Text("RSSI", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.18f))
            Text("k/v/r", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.24f))
        }
        state.scans.take(MAX_SCAN_ROWS).forEach { entry ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = entry.ssid,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    modifier = Modifier.weight(0.38f),
                )
                Text(
                    text = buildString {
                        append(entry.channel ?: "?")
                        entry.channelWidthMhz?.let { append("/").append(it) }
                        if (entry.isDfs) append(" DFS")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(0.2f),
                )
                Text(
                    text = "${entry.rssiDbm}",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(0.18f),
                )
                Text(
                    text = entry.mobilityLabel,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(0.24f),
                )
            }
        }
    }
}

@Composable
private fun ManualTagRow(onManualTag: (String) -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text("Marcação rápida", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QUICK_TAGS.forEach { tag ->
                OutlinedButton(onClick = { onManualTag(tag) }) {
                    Text(tag, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun TimelineRow(event: TimelineEvent) {
    val color = when (event.severity) {
        EventSeverity.CRITICAL -> MaterialTheme.colorScheme.error
        EventSeverity.WARNING -> MaterialTheme.colorScheme.tertiary
        EventSeverity.INFO -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = TIME_FORMAT.format(Instant.ofEpochMilli(event.clock.utcMs)),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                text = event.type.label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(event.title, style = MaterialTheme.typography.bodyMedium)
        event.detail?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EmptyHint() {
    Text(
        text = "Nenhum evento ainda. Eventos de roaming, CSA e queda L3 aparecem aqui assim " +
            "que a sessão detectar a primeira mudança.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

@Composable
internal fun InfoCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            content()
        }
    }
}

@Composable
internal fun Field(label: String, value: String, monospace: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.4f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
            modifier = Modifier.weight(0.6f),
        )
    }
}

internal fun Double.fmt(): String = String.format("%.1f", this)

private val QUICK_TAGS = listOf("Caixa RF", "Interferência", "Início do teste")

private const val MAX_SCAN_ROWS = 12

private val TIME_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm:ss.SSS").withZone(ZoneId.systemDefault())
