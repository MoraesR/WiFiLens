package com.wifilens.core.bridge

import com.wifilens.core.model.SarState
import com.wifilens.core.model.TimelineEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Costura do Dual-Mode (RNF-02 / decisao D5).
 *
 * O app inteiro conversa com esta interface e nunca pergunta "estou em Modo
 * Engenharia?": quando a ponte ADB nao esta presente, a implementacao padrao
 * simplesmente nao emite nada e a UI esconde os badges correspondentes.
 *
 * A implementacao real via WebSocket (ws://127.0.0.1:9090) entra no epico E7.
 */
interface EngineeringBridge {

    /** `true` enquanto o agente do host estiver conectado. */
    val connected: StateFlow<Boolean>

    /** Eventos de baixo nivel: classificacao de roaming, CSA/DFS, handshake EAP. */
    fun events(): Flow<TimelineEvent>

    /** Cenario SAR lido do `dumpsys wifi` no host (RF-24). */
    fun sarStates(): Flow<SarState>

    suspend fun connect()

    suspend fun disconnect()
}
