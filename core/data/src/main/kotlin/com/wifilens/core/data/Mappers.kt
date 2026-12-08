package com.wifilens.core.data

import com.wifilens.core.data.db.SessionEntity
import com.wifilens.core.data.db.SnapshotEntity
import com.wifilens.core.data.db.TimelineEventEntity
import com.wifilens.core.model.EventClock
import com.wifilens.core.model.EventSeverity
import com.wifilens.core.model.LinkL3State
import com.wifilens.core.model.MloLink
import com.wifilens.core.model.SessionMetadata
import com.wifilens.core.model.TimelineEvent
import com.wifilens.core.model.TimelineEventType
import com.wifilens.core.model.WifiSnapshot
import kotlinx.serialization.json.Json

internal val exportJson = Json {
    prettyPrint = false
    encodeDefaults = true
    ignoreUnknownKeys = true
}

internal fun SessionMetadata.toEntity() = SessionEntity(
    id = id,
    startedAtUtcMs = startedAtUtcMs,
    endedAtUtcMs = endedAtUtcMs,
    deviceModel = deviceModel,
    androidRelease = androidRelease,
    sdkInt = sdkInt,
    engineeringMode = engineeringMode,
    note = note,
)

internal fun SessionEntity.toModel() = SessionMetadata(
    id = id,
    startedAtUtcMs = startedAtUtcMs,
    endedAtUtcMs = endedAtUtcMs,
    deviceModel = deviceModel,
    androidRelease = androidRelease,
    sdkInt = sdkInt,
    engineeringMode = engineeringMode,
    note = note,
)

/**
 * Funde link L2, estado L3 e a ultima latencia medida numa unica linha.
 *
 * E isso que torna o CSV util: cada linha ja traz RSSI, canal e latencia do mesmo
 * instante, sem o analista precisar casar tres arquivos por timestamp (RF-32).
 */
internal fun WifiSnapshot.toEntity(
    sessionId: String,
    l3: LinkL3State?,
    latencyV4Ms: Double?,
    latencyV6Ms: Double?,
) = SnapshotEntity(
    sessionId = sessionId,
    utcMs = clock.utcMs,
    elapsedNanos = clock.elapsedNanos,
    connected = connected,
    ssid = ssid,
    bssid = bssid,
    rssiDbm = rssiDbm,
    frequencyMhz = frequencyMhz,
    channel = channel,
    channelWidthMhz = channelWidthMhz,
    standard = standard.name,
    txLinkSpeedMbps = txLinkSpeedMbps,
    rxLinkSpeedMbps = rxLinkSpeedMbps,
    security = security.name,
    supplicantState = supplicantState,
    isPasspoint = isPasspoint,
    passpointFqdn = passpointFqdn,
    apMldMacAddress = apMldMacAddress,
    mloLinkCount = mloLinks.size,
    mloLinksJson = mloLinks.takeIf { it.isNotEmpty() }?.let { exportJson.encodeToString(it) },
    ipStack = l3?.stackLabel,
    ipv4 = l3?.ipv4,
    ipv6Global = l3?.ipv6Global?.joinToString(" "),
    ipv6LinkLocal = l3?.ipv6LinkLocal,
    gateway = l3?.gateway,
    dnsServers = l3?.dnsServers?.joinToString(" "),
    nat64Prefix = l3?.nat64Prefix,
    clatInterface = l3?.clatInterface,
    latencyV4Ms = latencyV4Ms,
    latencyV6Ms = latencyV6Ms,
)

internal fun TimelineEvent.toEntity(sessionId: String) = TimelineEventEntity(
    sessionId = sessionId,
    eventKey = id,
    utcMs = clock.utcMs,
    elapsedNanos = clock.elapsedNanos,
    type = type.name,
    severity = severity.name,
    title = title,
    detail = detail,
)

internal fun TimelineEventEntity.toModel() = TimelineEvent(
    id = eventKey,
    clock = EventClock(utcMs, elapsedNanos),
    type = runCatching { TimelineEventType.valueOf(type) }.getOrDefault(TimelineEventType.L2_STATE),
    severity = runCatching { EventSeverity.valueOf(severity) }.getOrDefault(EventSeverity.INFO),
    title = title,
    detail = detail,
)

internal fun SnapshotEntity.decodeMloLinks(): List<MloLink> =
    mloLinksJson?.let { runCatching { exportJson.decodeFromString<List<MloLink>>(it) }.getOrNull() }
        ?: emptyList()
