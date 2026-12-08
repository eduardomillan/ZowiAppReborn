// Capa JNI mínima (prueba de concepto de F1.1): llama al núcleo de ZowiDesktop.
#include <jni.h>

#include <string>

#include <zowi/protocol.h>
#include <zowi/robot_commands.h>

namespace {
std::string toString(JNIEnv *env, jstring s) {
    if (!s) return {};
    const char *chars = env->GetStringUTFChars(s, nullptr);
    std::string out(chars ? chars : "");
    if (chars) env->ReleaseStringUTFChars(s, chars);
    return out;
}
} // namespace

extern "C" {

// zowi::makeCommand(Command, args)  ->  "<cmd> [args]\r"
JNIEXPORT jstring JNICALL
Java_edu_millanet_zowi_nativecore_NativeCore_makeCommand(JNIEnv *env, jobject, jchar cmd, jstring args) {
    const std::string out = zowi::makeCommand(static_cast<zowi::Command>(static_cast<char>(cmd)), toString(env, args));
    return env->NewStringUTF(out.c_str());
}

// zowi::commandMouth(matrix)
JNIEXPORT jstring JNICALL
Java_edu_millanet_zowi_nativecore_NativeCore_commandMouth(JNIEnv *env, jobject, jlong matrix) {
    const std::string out = zowi::commandMouth(static_cast<unsigned long>(matrix));
    return env->NewStringUTF(out.c_str());
}

// Qué compilador y qué estándar de C++ se usaron (para comprobarlo en el dispositivo).
JNIEXPORT jstring JNICALL
Java_edu_millanet_zowi_nativecore_NativeCore_buildInfo(JNIEnv *env, jobject) {
    const std::string info = "C++" + std::to_string(__cplusplus) + " " + __VERSION__;
    return env->NewStringUTF(info.c_str());
}

} // extern "C"
