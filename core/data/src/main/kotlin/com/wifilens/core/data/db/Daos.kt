package com.wifilens.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: SessionEntity)

    @Query("UPDATE sessions SET endedAtUtcMs = :endedAtUtcMs WHERE id = :sessionId")
    suspend fun markEnded(sessionId: String, endedAtUtcMs: Long)

    @Query("SELECT * FROM sessions WHERE id = :sessionId")
    suspend fun find(sessionId: String): SessionEntity?

    @Query("SELECT * FROM sessions ORDER BY startedAtUtcMs DESC")
    fun observeAll(): Flow<List<SessionEntity>>

    @Query("DELETE FROM sessions WHERE id = :sessionId")
    suspend fun delete(sessionId: String)
}

@Dao
interface SnapshotDao {

    /** Insercao em lote — e o unico caminho de escrita, por decisao D4. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(snapshots: List<SnapshotEntity>)

    @Query("SELECT COUNT(*) FROM snapshots WHERE sessionId = :sessionId")
    suspend fun count(sessionId: String): Int

    /** Leitura paginada: o exportador nunca carrega a sessao inteira em memoria. */
    @Query(
        "SELECT * FROM snapshots WHERE sessionId = :sessionId " +
            "ORDER BY utcMs ASC LIMIT :limit OFFSET :offset",
    )
    suspend fun page(sessionId: String, limit: Int, offset: Int): List<SnapshotEntity>

    @Query("DELETE FROM snapshots WHERE sessionId = :sessionId")
    suspend fun deleteForSession(sessionId: String)
}

@Dao
interface TimelineEventDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(events: List<TimelineEventEntity>)

    @Query("SELECT COUNT(*) FROM events WHERE sessionId = :sessionId")
    suspend fun count(sessionId: String): Int

    @Query(
        "SELECT * FROM events WHERE sessionId = :sessionId " +
            "ORDER BY utcMs ASC LIMIT :limit OFFSET :offset",
    )
    suspend fun page(sessionId: String, limit: Int, offset: Int): List<TimelineEventEntity>

    @Query("SELECT * FROM events WHERE sessionId = :sessionId ORDER BY utcMs DESC LIMIT :limit")
    fun observeRecent(sessionId: String, limit: Int): Flow<List<TimelineEventEntity>>

    @Query("DELETE FROM events WHERE sessionId = :sessionId")
    suspend fun deleteForSession(sessionId: String)
}
