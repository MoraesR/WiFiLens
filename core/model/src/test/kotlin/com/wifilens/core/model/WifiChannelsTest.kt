package com.wifilens.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiChannelsTest {

    @Test
    fun `canais de 2_4 GHz`() {
        assertEquals(1, WifiChannels.channelOf(2412))
        assertEquals(6, WifiChannels.channelOf(2437))
        assertEquals(11, WifiChannels.channelOf(2462))
        assertEquals(14, WifiChannels.channelOf(2484))
    }

    @Test
    fun `canais de 5 GHz`() {
        assertEquals(36, WifiChannels.channelOf(5180))
        assertEquals(64, WifiChannels.channelOf(5320))
        assertEquals(149, WifiChannels.channelOf(5745))
    }

    @Test
    fun `canais de 6 GHz usam a ancora de 5950 MHz`() {
        assertEquals(1, WifiChannels.channelOf(5955))
        assertEquals(37, WifiChannels.channelOf(6135))
        assertEquals(233, WifiChannels.channelOf(7115))
    }

    @Test
    fun `frequencia fora das faixas conhecidas nao vira canal`() {
        assertNull(WifiChannels.channelOf(1234))
    }

    @Test
    fun `bandas`() {
        assertEquals(WifiBand.BAND_2_4, WifiChannels.bandOf(2437))
        assertEquals(WifiBand.BAND_5, WifiChannels.bandOf(5180))
        assertEquals(WifiBand.BAND_6, WifiChannels.bandOf(6135))
    }

    @Test
    fun `faixas DFS de 5 GHz`() {
        assertTrue(WifiChannels.isDfs(5260))
        assertTrue(WifiChannels.isDfs(5500))
        assertTrue(WifiChannels.isDfs(5700))
        assertFalse(WifiChannels.isDfs(5180))
        assertFalse(WifiChannels.isDfs(5745))
        assertFalse(WifiChannels.isDfs(2437))
    }
}
