package com.wifilens.core.iperf

/**
 * E3.2 — ponte Kotlin <-> JNI do iPerf3.
 *
 * TODO(E3.1): carregar a biblioteca nativa apos o NDK/CMake estarem configurados.
 */
object IperfNativeBridge {

    external fun nativeVersion(): String
}
