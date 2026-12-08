// Capa JNI: arranque de la biblioteca y la prueba de concepto de F1.1 (makeCommand, commandMouth).
// El resto (RobotLink con su hilo, Scheduler y transporte) está en robot_link_jni.cpp.
#include <jni.h>
#include <android/log.h>

#include <string>
#include <vector>

#include <zowi/protocol.h>
#include <zowi/robot_commands.h>

#include "jni_util.h"

namespace {
JavaVM *g_vm = nullptr;
}

JavaVM *zowiJavaVm() { return g_vm; }

bool zowiCheckException(JNIEnv *e, const char *where) {
    if (!e->ExceptionCheck()) return false;
    __android_log_print(ANDROID_LOG_ERROR, "ZowiJni", "Excepción de Java en %s", where);
    e->ExceptionDescribe();
    e->ExceptionClear();
    return true;
}

std::string zowiWireToStd(JNIEnv *e, jstring s) {
    if (!s) return {};
    const jsize n = e->GetStringLength(s);
    const jchar *chars = e->GetStringChars(s, nullptr);
    std::string out;
    out.reserve(static_cast<size_t>(n));
    for (jsize i = 0; i < n; ++i) out.push_back(chars[i] <= 0xFF ? static_cast<char>(chars[i]) : '?');
    e->ReleaseStringChars(s, chars);
    return out;
}

jstring zowiWireToJava(JNIEnv *e, const std::string &s) {
    std::vector<jchar> chars;
    chars.reserve(s.size());
    for (unsigned char c : s) chars.push_back(c);
    return e->NewString(chars.data(), static_cast<jsize>(chars.size()));
}

extern "C" {

JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM *vm, void *) {
    g_vm = vm;
    return JNI_VERSION_1_6;
}

// zowi::makeCommand(Command, args)  ->  "<cmd> [args]\r"
JNIEXPORT jstring JNICALL
Java_edu_millanet_zowi_nativecore_NativeCore_makeCommand(JNIEnv *env, jobject, jchar cmd, jstring args) {
    const std::string out = zowi::makeCommand(static_cast<zowi::Command>(static_cast<char>(cmd)), zowiWireToStd(env, args));
    return zowiWireToJava(env, out);
}

// zowi::commandMouth(matrix)
JNIEXPORT jstring JNICALL
Java_edu_millanet_zowi_nativecore_NativeCore_commandMouth(JNIEnv *env, jobject, jlong matrix) {
    return zowiWireToJava(env, zowi::commandMouth(static_cast<unsigned long>(matrix)));
}

// Qué compilador y qué estándar de C++ se usaron (para comprobarlo en el dispositivo).
JNIEXPORT jstring JNICALL
Java_edu_millanet_zowi_nativecore_NativeCore_buildInfo(JNIEnv *env, jobject) {
    const std::string info = "C++" + std::to_string(__cplusplus) + " " + __VERSION__;
    return env->NewStringUTF(info.c_str());
}

} // extern "C"
