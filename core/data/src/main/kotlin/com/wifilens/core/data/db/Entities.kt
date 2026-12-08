package com.wifilens.core.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey val id: String,
    val startedAtUtcMs: Long,
    val endedAtUtcMs: Long?,
    val deviceModel: String,
    val androidRelease: String,
    val sdkInt: Int,
    val engineeringMode: Boolean,
    val note: String?,
)

/**
 * Uma linha por amostra de telemetria.
 *
 * Os campos sao deliberadamente planos (sem objetos aninhados) para que o export CSV
 * seja uma projecao direta da tabela e o arquivo possa ser aberto no Excel ou cruzado
 * com o Wireshark pela coluna de UTC (RF-32).
 */
@Entity(
    tableName = "snapshots",
    indices = [Index("sessionId"), Index("utcMs")],
)
data class SnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val utcMs: Long,
    val elapsedNanos: Long,
    val connected: Boolean,
    val ssid: String?,
    val bssid: String?,
    val rssiDbm: Int?,
    val frequencyMhz: Int?,
    val channel: Int?,
    val channelWidthMhz: Int?,
    val standard: String,
    val txLinkSpeedMbps: Int?,
    val rxLinkSpeedMbps: Int?,
    val security: String,
    val supplicantState: String?,
    val isPasspoint: Boolean,
    val passpointFqdn: String?,
    val apMldMacAddress: String?,
    val mloLinkCount: Int,
    val mloLinksJson: String?,
    val ipStack: String?,
    val ipv4: String?,
    val ipv6Global: String?,
    val ipv6LinkLocal: String?,
    val gateway: String?,
    val dnsServers: String?,
    val nat64Prefix: String?,
    val clatInterface: String?,
    val latencyV4Ms: Double?,
    val latencyV6Ms: Double?,
)

@Entity(
    tableName = "events",
    indices = [Index("sessionId"), Index("utcMs")],
)
data class TimelineEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val eventKey: String,
    val utcMs: Long,
    val elapsedNanos: Long,
    val type: String,
    val severity: String,
    val title: String,
    val detail: String?,
)
