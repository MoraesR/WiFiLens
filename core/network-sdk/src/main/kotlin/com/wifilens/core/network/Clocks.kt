package com.wifilens.core.network

import android.os.SystemClock
import com.wifilens.core.model.EventClock

/**
 * Fonte unica dos carimbos de tempo (decisao D6).
 *
 * Todo coletor usa este objeto para que UTC e relogio monotonico sejam lidos
 * praticamente no mesmo instante — e o que permite cruzar a timeline com o
 * `adb logcat -v epoch` sem desalinhamento.
 */
object Clocks {
    fun now(): EventClock = EventClock(
        utcMs = System.currentTimeMillis(),
        elapsedNanos = SystemClock.elapsedRealtimeNanos(),
    )
}
