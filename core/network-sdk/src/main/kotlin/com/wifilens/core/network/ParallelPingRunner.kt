package com.wifilens.core.network

import android.net.DnsResolver
import android.os.CancellationSignal
import com.wifilens.core.model.ParallelPingReport
import com.wifilens.core.model.PingSample
import com.wifilens.core.model.PingStats
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.net.InetAddress
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Validacao paralela IPv4 vs. IPv6 (RF-06).
 *
 * As duas pilhas sao exercitadas na mesma janela de tempo, nao em sequencia: o caso
 * que interessa em QA — v6 degradado enquanto v4 vai bem — so aparece quando as duas
 * medidas compartilham as mesmas condicoes de radio.
 */
@Singleton
class ParallelPingRunner @Inject constructor() {

    data class Config(
        val ipv4Host: String = DEFAULT_V4_HOST,
        val ipv6Host: String = DEFAULT_V6_HOST,
        val dnsName: String = DEFAULT_DNS_NAME,
        val intervalMs: Long = 1_000L,
        val timeoutSeconds: Int = 1,
    )

    fun run(config: Config = Config()): Flow<ParallelPingReport> = flow {
        var v4 = PingStats(host = config.ipv4Host, ipv6 = false)
        var v6 = PingStats(host = config.ipv6Host, ipv6 = true)

        val dnsA = runCatching { measureDns(config.dnsName, DnsResolver.TYPE_A) }.getOrNull()
        val dnsAaaa = runCatching { measureDns(config.dnsName, DnsResolver.TYPE_AAAA) }.getOrNull()

        emit(ParallelPingReport(v4, v6, dnsA, dnsAaaa, running = true))

        while (currentCoroutineContext().isActive) {
            val (sample4, sample6) = coroutineScope {
                val a = async { ping(config.ipv4Host, ipv6 = false, timeoutSeconds = config.timeoutSeconds) }
                val b = async { ping(config.ipv6Host, ipv6 = true, timeoutSeconds = config.timeoutSeconds) }
                a.await() to b.await()
            }
            v4 = v4.accumulate(sample4)
            v6 = v6.accumulate(sample6)
            emit(ParallelPingReport(v4, v6, dnsA, dnsAaaa, running = true))
            delay(config.intervalMs)
        }
    }

    /**
     * Um unico eco ICMP via binario do sistema.
     *
     * InetAddress.isReachable() nao serve aqui: sem root ele cai para um handshake TCP
     * na porta 7, o que mede outra coisa e falha em redes que filtram essa porta.
     */
    suspend fun ping(host: String, ipv6: Boolean, timeoutSeconds: Int = 1): PingSample =
        withContext(Dispatchers.IO) {
            val clock = Clocks.now()
            val binary = if (ipv6) "/system/bin/ping6" else "/system/bin/ping"
            val latency = runCatching {
                val process = ProcessBuilder(
                    binary, "-n", "-c", "1", "-W", timeoutSeconds.toString(), host,
                ).redirectErrorStream(true).start()

                val output = process.inputStream.bufferedReader().use(BufferedReader::readText)
                val finished = process.waitFor(timeoutSeconds + 1L, TimeUnit.SECONDS)
                if (!finished) {
                    process.destroy()
                    null
                } else {
                    parseLatencyMs(output)
                }
            }.getOrNull()

            PingSample(clock = clock, host = host, ipv6 = ipv6, latencyMs = latency)
        }

    /** Extrai o `time=12.3 ms` da saida do ping, tolerando virgula decimal. */
    internal fun parseLatencyMs(output: String): Double? {
        val match = TIME_REGEX.find(output) ?: return null
        return match.groupValues[1].replace(',', '.').toDoubleOrNull()
    }

    /**
     * Mede a resolucao DNS de um tipo especifico (A ou AAAA) — RF-06.
     *
     * InetAddress.getAllByName() resolveria as duas familias numa chamada so e nao
     * permitiria separar os tempos, que e justamente o que se quer comparar.
     */
    private suspend fun measureDns(domain: String, type: Int): Long? =
        suspendCancellableCoroutine { continuation ->
            val resolver = DnsResolver.getInstance()
            val signal = CancellationSignal()
            val startedAt = System.nanoTime()
            val executor = Executor { it.run() }

            continuation.invokeOnCancellation { runCatching { signal.cancel() } }

            runCatching {
                resolver.query(
                    null,
                    domain,
                    type,
                    DnsResolver.FLAG_EMPTY,
                    executor,
                    signal,
                    object : DnsResolver.Callback<List<InetAddress>> {
                        override fun onAnswer(answer: List<InetAddress>, rcode: Int) {
                            if (continuation.isActive) {
                                val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000
                                continuation.resume(if (answer.isEmpty()) null else elapsedMs)
                            }
                        }

                        override fun onError(error: DnsResolver.DnsException) {
                            if (continuation.isActive) continuation.resume(null)
                        }
                    },
                )
            }.onFailure {
                if (it is CancellationException) throw it
                if (continuation.isActive) continuation.resume(null)
            }
        }

    companion object {
        const val DEFAULT_V4_HOST = "1.1.1.1"
        const val DEFAULT_V6_HOST = "2606:4700:4700::1111"
        const val DEFAULT_DNS_NAME = "one.one.one.one"

        private val TIME_REGEX = Regex("""time[=<]\s*([0-9]+[.,]?[0-9]*)\s*ms""", RegexOption.IGNORE_CASE)
    }
}
