package com.wifilens.app.telemetry

import android.os.Build
import com.wifilens.core.bridge.EngineeringBridge
import com.wifilens.core.data.SessionRecorder
import com.wifilens.core.data.SessionRepository
import com.wifilens.core.model.EventSeverity
import com.wifilens.core.model.LinkL3State
import com.wifilens.core.model.ParallelPingReport
import com.wifilens.core.model.SarState
import com.wifilens.core.model.ScanEntry
import com.wifilens.core.model.SessionMetadata
import com.wifilens.core.model.TelemetryState
import com.wifilens.core.model.TimelineEvent
import com.wifilens.core.model.TimelineEventDetector
import com.wifilens.core.model.TimelineEventType
import com.wifilens.core.model.TimelinePoint
import com.wifilens.core.model.WifiSnapshot
import com.wifilens.core.network.Clocks
import com.wifilens.core.network.LinkPropertiesCollector
import com.wifilens.core.network.ParallelPingRunner
import com.wifilens.core.network.WifiScanCollector
import com.wifilens.core.network.WifiTelemetryCollector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Motor da Timeline Unificada (E0.7).
 *
 * Todos os coletores — SDK ou ponte ADB — viram um unico [Signal] e sao fundidos com
 * `merge()`. Essa e a razao de o app conseguir colocar RSSI, latencia, roaming, CSA e
 * SAR no mesmo eixo de tempo: a ordem e resolvida pelo carimbo de cada evento (D6),
 * nao pela ordem de chegada.
 */
@Singleton
class TelemetryEngine @Inject constructor(
    private val wifiCollector: WifiTelemetryCollector,
    private val linkPropertiesCollector: LinkPropertiesCollector,
    private val scanCollector: WifiScanCollector,
    private val pingRunner: ParallelPingRunner,
    private val repository: SessionRepository,
    private val bridge: EngineeringBridge,
) {
    private val _state = MutableStateFlow(TelemetryState())
    val state: StateFlow<TelemetryState> = _state.asStateFlow()

    private var job: Job? = null
    private var recorder: SessionRecorder? = null
    private var previousSnapshot: WifiSnapshot? = null

    /**
     * Fluxo entregue a UI com throttling (RNF-04).
     *
     * Sem isso o Compose recomporia a cada amostra de ping e a cada leitura de RSSI,
     * gastando CPU que deveria estar sobrando para a medicao de throughput.
     */
    fun uiState(): Flow<TelemetryState> = _state.sample(UI_THROTTLE_MS)

    val isRunning: Boolean get() = job?.isActive == true

    fun start(scope: CoroutineScope) {
        if (isRunning) return

        val sessionId = UUID.randomUUID().toString()
        val metadata = SessionMetadata(
            id = sessionId,
            startedAtUtcMs = System.currentTimeMillis(),
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            androidRelease = Build.VERSION.RELEASE ?: "?",
            sdkInt = Build.VERSION.SDK_INT,
            engineeringMode = bridge.connected.value,
        )

        previousSnapshot = null
        _state.value = TelemetryState(sessionId = sessionId, running = true)

        job = scope.launch {
            repository.startSession(metadata)
            val sessionRecorder = repository.recorder(this, sessionId)
            recorder = sessionRecorder

            record(
                TimelineEvent(
                    id = "session-start-$sessionId",
                    clock = Clocks.now(),
                    type = TimelineEventType.SESSION,
                    severity = EventSeverity.INFO,
                    title = "Sessao iniciada",
                    detail = "${metadata.deviceModel} · Android ${metadata.androidRelease} (API ${metadata.sdkInt})",
                ),
            )

            merge(
                wifiCollector.snapshots().map(Signal::Snapshot),
                linkPropertiesCollector.states().map(Signal::L3),
                scanCollector.scans().map(Signal::Scans),
                pingRunner.run().map(Signal::Ping),
                bridge.events().map(Signal::BridgeEvent),
                bridge.sarStates().map(Signal::Sar),
            ).collect(::reduce)
        }
    }

    suspend fun stop() {
        val sessionId = _state.value.sessionId
        record(
            TimelineEvent(
                id = "session-stop-$sessionId",
                clock = Clocks.now(),
                type = TimelineEventType.SESSION,
                severity = EventSeverity.INFO,
                title = "Sessao encerrada",
                detail = null,
            ),
        )
        job?.cancel()
        job = null
        recorder?.close()
        recorder = null
        sessionId?.let { repository.endSession(it, System.currentTimeMillis()) }
        _state.value = _state.value.copy(running = false)
    }

    /** Marcacao manual com timestamp sincronizado (RF-31). */
    fun addManualTag(label: String) {
        record(
            TimelineEvent(
                id = "tag-${System.nanoTime()}",
                clock = Clocks.now(),
                type = TimelineEventType.MANUAL_TAG,
                severity = EventSeverity.INFO,
                title = label,
                detail = null,
            ),
        )
    }

    private fun reduce(signal: Signal) {
        when (signal) {
            is Signal.Snapshot -> onSnapshot(signal.value)
            is Signal.L3 -> onL3(signal.value)
            is Signal.Scans -> _state.value = _state.value.copy(scans = signal.value)
            is Signal.Ping -> onPing(signal.value)
            is Signal.BridgeEvent -> record(signal.value)
            is Signal.Sar -> _state.value = _state.value.copy(sar = signal.value)
        }
    }

    private fun onSnapshot(snapshot: WifiSnapshot) {
        TimelineEventDetector.detect(previousSnapshot, snapshot).forEach(::record)
        previousSnapshot = snapshot

        val current = _state.value
        val latency = current.ping?.v4?.lastMs
        recorder?.record(
            snapshot = snapshot,
            l3 = current.l3,
            latencyV4Ms = current.ping?.v4?.lastMs,
            latencyV6Ms = current.ping?.v6?.lastMs,
        )

        _state.value = current.copy(
            snapshot = snapshot,
            series = (current.series + TimelinePoint(snapshot.clock, snapshot.rssiDbm, latency))
                .takeLast(MAX_SERIES_POINTS),
        )
    }

    private fun onL3(l3: LinkL3State) {
        val previous = _state.value.l3
        // Perda de conectividade validada sem queda de Wi-Fi e sintoma classico de
        // CSA mal resolvido ou de DHCP travado — vale um marcador proprio (RF-30).
        if (previous != null && previous.hasInternet && !l3.hasInternet) {
            record(
                TimelineEvent(
                    id = "l3drop-${l3.clock.utcMs}",
                    clock = l3.clock,
                    type = TimelineEventType.L3_DROP,
                    severity = EventSeverity.CRITICAL,
                    title = "Perda de conectividade L3",
                    detail = "Pilha ${previous.stackLabel} · interface ${previous.interfaceName ?: "?"}",
                ),
            )
        }
        if (previous != null && previous.stackLabel != l3.stackLabel) {
            record(
                TimelineEvent(
                    id = "stack-${l3.clock.utcMs}",
                    clock = l3.clock,
                    type = TimelineEventType.L2_STATE,
                    severity = EventSeverity.WARNING,
                    title = "Pilha IP: ${previous.stackLabel} → ${l3.stackLabel}",
                    detail = l3.ipv4 ?: l3.ipv6Global.firstOrNull(),
                ),
            )
        }
        _state.value = _state.value.copy(l3 = l3)
    }

    private fun onPing(report: ParallelPingReport) {
        _state.value = _state.value.copy(ping = report)
    }

    private fun record(event: TimelineEvent) {
        recorder?.record(event)
        val current = _state.value
        _state.value = current.copy(
            events = (listOf(event) + current.events).take(MAX_EVENTS_IN_MEMORY),
        )
    }

    /** Fonte unica para o `merge()`: heterogenea na origem, homogenea no consumo. */
    private sealed interface Signal {
        @JvmInline value class Snapshot(val value: WifiSnapshot) : Signal

        @JvmInline value class L3(val value: LinkL3State) : Signal

        @JvmInline value class Scans(val value: List<ScanEntry>) : Signal

        @JvmInline value class Ping(val value: ParallelPingReport) : Signal

        @JvmInline value class BridgeEvent(val value: TimelineEvent) : Signal

        @JvmInline value class Sar(val value: SarState) : Signal
    }

    private companion object {
        const val UI_THROTTLE_MS = 250L
        const val MAX_SERIES_POINTS = 600
        const val MAX_EVENTS_IN_MEMORY = 200
    }
}
