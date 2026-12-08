package com.wifilens.core.data

import com.wifilens.core.data.db.SnapshotEntity
import com.wifilens.core.data.db.TimelineEventEntity
import com.wifilens.core.data.db.WifiLensDatabase
import com.wifilens.core.model.LinkL3State
import com.wifilens.core.model.SessionMetadata
import com.wifilens.core.model.TimelineEvent
import com.wifilens.core.model.WifiSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Porta de entrada da persistencia de sessao (E0.6).
 *
 * A UI e o ForegroundService nunca tocam em DAO nem em entidade: trocam apenas tipos
 * do :core:model, o que mantem o Room como detalhe substituivel.
 */
@Singleton
class SessionRepository @Inject constructor(
    private val database: WifiLensDatabase,
) {

    suspend fun startSession(metadata: SessionMetadata) {
        database.sessionDao().upsert(metadata.toEntity())
    }

    suspend fun endSession(sessionId: String, endedAtUtcMs: Long) {
        database.sessionDao().markEnded(sessionId, endedAtUtcMs)
    }

    suspend fun findSession(sessionId: String): SessionMetadata? =
        database.sessionDao().find(sessionId)?.toModel()

    fun observeSessions(): Flow<List<SessionMetadata>> =
        database.sessionDao().observeAll().map { list -> list.map { it.toModel() } }

    fun observeRecentEvents(sessionId: String, limit: Int = 200): Flow<List<TimelineEvent>> =
        database.timelineEventDao().observeRecent(sessionId, limit)
            .map { list -> list.map { it.toModel() } }

    suspend fun snapshotCount(sessionId: String): Int =
        database.snapshotDao().count(sessionId)

    suspend fun eventCount(sessionId: String): Int =
        database.timelineEventDao().count(sessionId)

    suspend fun deleteSession(sessionId: String) {
        database.snapshotDao().deleteForSession(sessionId)
        database.timelineEventDao().deleteForSession(sessionId)
        database.sessionDao().delete(sessionId)
    }

    /** Abre um gravador em lote para a sessao; o chamador e dono do [scope]. */
    fun recorder(scope: CoroutineScope, sessionId: String): SessionRecorder =
        SessionRecorder(scope, sessionId, database)
}

/**
 * Grava a sessao em lotes (D4). Vive enquanto durar a captura e e fechado
 * explicitamente para que o ultimo lote nao se perca.
 */
class SessionRecorder internal constructor(
    scope: CoroutineScope,
    private val sessionId: String,
    database: WifiLensDatabase,
) {
    private val snapshotWriter = BatchWriter<SnapshotEntity>(scope) {
        database.snapshotDao().insertAll(it)
    }

    private val eventWriter = BatchWriter<TimelineEventEntity>(scope) {
        database.timelineEventDao().insertAll(it)
    }

    fun record(
        snapshot: WifiSnapshot,
        l3: LinkL3State? = null,
        latencyV4Ms: Double? = null,
        latencyV6Ms: Double? = null,
    ) {
        snapshotWriter.submit(snapshot.toEntity(sessionId, l3, latencyV4Ms, latencyV6Ms))
    }

    fun record(event: TimelineEvent) {
        eventWriter.submit(event.toEntity(sessionId))
    }

    suspend fun close() {
        snapshotWriter.close()
        eventWriter.close()
    }
}
