package com.wifilens.core.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ClosedReceiveChannelException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Acumula itens e descarrega em lotes (decisao D4).
 *
 * O motivo e concreto: uma sessao de 30 minutos a 1 Hz gera ~1800 linhas, e gravar
 * uma a uma faria o Room abrir uma transacao por amostra, roubando CPU justamente da
 * medicao de throughput que o app deveria estar observando (RNF-04).
 *
 * O lote fecha por tamanho ([maxBatchSize]) ou por tempo ([maxDelayMs]) — o que vier
 * primeiro —, para que uma sessao ociosa nao segure dados indefinidamente na memoria.
 */
class BatchWriter<T>(
    scope: CoroutineScope,
    private val maxBatchSize: Int = DEFAULT_BATCH_SIZE,
    private val maxDelayMs: Long = DEFAULT_MAX_DELAY_MS,
    private val sink: suspend (List<T>) -> Unit,
) {
    private val channel = Channel<T>(capacity = Channel.BUFFERED)

    private val job = scope.launch {
        val batch = ArrayList<T>(maxBatchSize)
        try {
            while (true) {
                // Bloqueia ate o primeiro item: lote vazio nunca chega ao banco.
                batch += channel.receive()
                withTimeoutOrNull(maxDelayMs) {
                    while (batch.size < maxBatchSize) {
                        batch += channel.receive()
                    }
                }
                flush(batch)
            }
        } catch (_: ClosedReceiveChannelException) {
            // Canal fechado: grava o que sobrou antes de encerrar.
            flush(batch)
        }
    }

    private suspend fun flush(batch: MutableList<T>) {
        if (batch.isEmpty()) return
        runCatching { sink(batch.toList()) }
        batch.clear()
    }

    fun submit(item: T) {
        channel.trySend(item)
    }

    /** Fecha o canal e espera o ultimo lote chegar ao banco — chamado ao encerrar a sessao. */
    suspend fun close() {
        channel.close()
        job.join()
    }

    private companion object {
        const val DEFAULT_BATCH_SIZE = 200
        const val DEFAULT_MAX_DELAY_MS = 2_000L
    }
}
