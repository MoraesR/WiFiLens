package com.wifilens.core.data

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Timestamp legivel no CSV, sempre em UTC com milissegundos.
 *
 * Fuso local tornaria o arquivo ambiguo justamente quando ele mais importa: ao ser
 * cruzado com captura de Wireshark feita em outra maquina (RF-32).
 */
internal object IsoTime {
    private val formatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)

    fun format(utcMs: Long): String = formatter.format(Instant.ofEpochMilli(utcMs))
}
