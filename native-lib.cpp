#include <jni.h>
#include <string>

extern "C"
JNIEXPORT jstring JNICALL
Java_org_bachar_aipro_MainActivity_getEngineStatus(
        JNIEnv* env,
        jobject /* this */) {
    std::string message = "Moteur natif BACHAR AI PRO prêt.";
    return env->NewStringUTF(message.c_str());
}
