package com.wifilens.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelDerivationsTest {

    private val clock = EventClock(utcMs = 1_700_000_000_000, elapsedNanos = 0)

    @Test
    fun `pilha dupla e detectada quando ha IPv4 e IPv6 global`() {
        val state = LinkL3State(clock, ipv4 = "192.168.0.10", ipv6Global = listOf("2804::1"))
        assertEquals(IpStack.DUAL_STACK, state.stack)
    }

    @Test
    fun `IPv6-only com NAT64 ganha rotulo proprio no badge`() {
        val state = LinkL3State(clock, ipv6Global = listOf("2804::1"), nat64Prefix = "64:ff9b::/96")
        assertEquals(IpStack.IPV6_ONLY, state.stack)
        assertEquals("IPv6-only / NAT64", state.stackLabel)
    }

    @Test
    fun `gap monotonico ignora o relogio UTC`() {
        val before = EventClock(utcMs = 1_000, elapsedNanos = 1_000_000_000)
        val after = EventClock(utcMs = 999, elapsedNanos = 1_250_000_000)
        assertEquals(250.0, after.gapMsSince(before), 0.001)
    }

    @Test
    fun `perda de pacotes e media acumulam corretamente`() {
        var stats = PingStats(host = "1.1.1.1", ipv6 = false)
        stats = stats.accumulate(PingSample(clock, "1.1.1.1", false, 10.0))
        stats = stats.accumulate(PingSample(clock, "1.1.1.1", false, 20.0))
        stats = stats.accumulate(PingSample(clock, "1.1.1.1", false, null))
        assertEquals(3, stats.sent)
        assertEquals(2, stats.received)
        assertEquals(15.0, stats.avgMs!!, 0.001)
        assertEquals(10.0, stats.minMs!!, 0.001)
        assertEquals(20.0, stats.maxMs!!, 0.001)
        assertEquals(33.33, stats.lossPercent, 0.01)
    }

    @Test
    fun `badges refletem Wi-Fi 7 com MLO e pilha dupla`() {
        val snapshot = WifiSnapshot(
            clock = clock,
            connected = true,
            frequencyMhz = 6135,
            standard = WifiStandard.BE,
            mloLinks = listOf(
                MloLink(0, 5180, 36, WifiBand.BAND_5, -45, 1200, 1200, "ativo"),
                MloLink(1, 6135, 37, WifiBand.BAND_6, -52, 2400, 2400, "ativo"),
            ),
        )
        val state = TelemetryState(
            snapshot = snapshot,
            l3 = LinkL3State(clock, ipv4 = "192.168.0.10", ipv6Global = listOf("2804::1")),
        )
        assertTrue(state.badges.contains("Wi-Fi 7"))
        assertTrue(state.badges.contains("MLO x2"))
        assertTrue(state.badges.contains("Dual-Stack"))
    }
}
