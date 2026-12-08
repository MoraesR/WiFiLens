package com.wifilens.core.model

/**
 * Conversoes de frequencia que nao dependem do framework Android, para poderem ser
 * testadas em JVM pura e reutilizadas tanto pelo Modo Padrao quanto pelos parsers
 * de log do Modo Engenharia.
 */
object WifiChannels {

    /** Numero do canal a partir da frequencia central em MHz (RF-01). */
    fun channelOf(frequencyMhz: Int): Int? = when {
        frequencyMhz == 2484 -> 14
        frequencyMhz in 2412..2472 -> (frequencyMhz - 2407) / 5
        // 6 GHz (Wi-Fi 6E/7): canal 1 em 5955 MHz, espacamento de 5 MHz.
        frequencyMhz in 5955..7115 -> (frequencyMhz - 5950) / 5
        frequencyMhz in 5160..5885 -> (frequencyMhz - 5000) / 5
        frequencyMhz in 58_320..70_200 -> (frequencyMhz - 56_160) / 2160
        else -> null
    }

    fun bandOf(frequencyMhz: Int): WifiBand = when {
        frequencyMhz in 2400..2500 -> WifiBand.BAND_2_4
        frequencyMhz in 5160..5885 -> WifiBand.BAND_5
        frequencyMhz in 5925..7125 -> WifiBand.BAND_6
        frequencyMhz >= 58_320 -> WifiBand.BAND_60
        else -> WifiBand.UNKNOWN
    }

    /**
     * Canais sujeitos a DFS (radar meteorologico) na faixa de 5 GHz — U-NII-2A e U-NII-2C.
     * Usado para destacar eventos CSA que envolvem saida forcada de canal (RF-13).
     */
    fun isDfs(frequencyMhz: Int): Boolean = frequencyMhz in 5260..5320 || frequencyMhz in 5500..5720
}
