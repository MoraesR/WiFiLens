// E3.2 — ponte JNI para a API C do iPerf3 (iperf_new_test / iperf_run_client).
// Placeholder: implementacao real entra junto com a vendorizacao do libiperf.
#include <jni.h>

extern "C" JNIEXPORT jstring JNICALL
Java_com_wifilens_core_iperf_IperfNativeBridge_nativeVersion(JNIEnv *env, jobject /* this */) {
    return env->NewStringUTF("libiperf nao vinculado (ver E3.1)");
}
