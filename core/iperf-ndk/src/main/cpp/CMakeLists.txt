# E3.1 — build nativo do libiperf + ponte JNI.
# Ativado no build.gradle.kts (bloco externalNativeBuild) apos o NDK estar instalado.
cmake_minimum_required(VERSION 3.22.1)
project("wifilens_iperf")

# TODO(E3.1): adicionar as fontes do libiperf em libiperf/ e linkar aqui.
# add_subdirectory(libiperf)

add_library(wifilens_iperf SHARED
    iperf_jni.cpp
)

find_library(log-lib log)

target_link_libraries(wifilens_iperf
    ${log-lib}
    # iperf
)
