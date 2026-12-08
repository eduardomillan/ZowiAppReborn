// Capa JNI: arranque de la biblioteca y la prueba de concepto de F1.1 (makeCommand, commandMouth).
// El resto (RobotLink con su hilo, Scheduler y transporte) está en robot_link_jni.cpp.
#include <jni.h>
#include <android/log.h>

#include <cstdint>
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

void zowiLogError(const char *where, const char *what) {
    __android_log_print(ANDROID_LOG_ERROR, "ZowiJni", "Excepción de C++ en %s: %s", where, what);
}

jstring zowiUtf8ToJava(JNIEnv *e, const std::string &s) {
    std::vector<jchar> out;
    out.reserve(s.size());
    const auto *p = reinterpret_cast<const unsigned char *>(s.data());
    const size_t n = s.size();
    size_t i = 0;
    while (i < n) {
        unsigned char c = p[i];
        uint32_t cp;
        size_t len;
        if (c < 0x80) { cp = c; len = 1; }
        else if ((c >> 5) == 0x6) { cp = c & 0x1F; len = 2; }
        else if ((c >> 4) == 0xE) { cp = c & 0x0F; len = 3; }
        else if ((c >> 3) == 0x1E) { cp = c & 0x07; len = 4; }
        else { out.push_back(0xFFFD); ++i; continue; }
        if (i + len > n) { out.push_back(0xFFFD); break; }
        bool ok = true;
        for (size_t k = 1; k < len; ++k) {
            if ((p[i + k] >> 6) != 0x2) { ok = false; break; }
            cp = (cp << 6) | (p[i + k] & 0x3F);
        }
        const bool overlong = (len == 2 && cp < 0x80) || (len == 3 && cp < 0x800) || (len == 4 && cp < 0x10000);
        if (!ok || overlong || cp > 0x10FFFF || (cp >= 0xD800 && cp <= 0xDFFF)) {
            out.push_back(0xFFFD); ++i; continue;
        }
        if (cp >= 0x10000) {
            cp -= 0x10000;
            out.push_back(static_cast<jchar>(0xD800 + (cp >> 10)));
            out.push_back(static_cast<jchar>(0xDC00 + (cp & 0x3FF)));
        } else {
            out.push_back(static_cast<jchar>(cp));
        }
        i += len;
    }
    return e->NewString(out.data(), static_cast<jsize>(out.size()));
}

std::string zowiJavaToUtf8(JNIEnv *e, jstring s) {
    if (!s) return {};
    const jsize n = e->GetStringLength(s);
    const jchar *c = e->GetStringChars(s, nullptr);
    std::string out;
    out.reserve(static_cast<size_t>(n));
    for (jsize i = 0; i < n; ++i) {
        uint32_t cp = c[i];
        if (cp >= 0xD800 && cp <= 0xDBFF && i + 1 < n && c[i + 1] >= 0xDC00 && c[i + 1] <= 0xDFFF) {
            cp = 0x10000 + ((cp - 0xD800) << 10) + (c[i + 1] - 0xDC00);
            ++i;
        } else if (cp >= 0xD800 && cp <= 0xDFFF) {
            cp = 0xFFFD;
        }
        if (cp < 0x80) out.push_back(static_cast<char>(cp));
        else if (cp < 0x800) { out.push_back(static_cast<char>(0xC0 | (cp >> 6))); out.push_back(static_cast<char>(0x80 | (cp & 0x3F))); }
        else if (cp < 0x10000) { out.push_back(static_cast<char>(0xE0 | (cp >> 12))); out.push_back(static_cast<char>(0x80 | ((cp >> 6) & 0x3F))); out.push_back(static_cast<char>(0x80 | (cp & 0x3F))); }
        else { out.push_back(static_cast<char>(0xF0 | (cp >> 18))); out.push_back(static_cast<char>(0x80 | ((cp >> 12) & 0x3F))); out.push_back(static_cast<char>(0x80 | ((cp >> 6) & 0x3F))); out.push_back(static_cast<char>(0x80 | (cp & 0x3F))); }
    }
    e->ReleaseStringChars(s, c);
    return out;
}

// Prueba de las conversiones (la usa NativeCoreTest).
extern "C" JNIEXPORT jstring JNICALL
Java_edu_millanet_zowi_nativecore_NativeCore_utf8RoundTrip(JNIEnv *env, jobject, jstring s) {
    return zowiUtf8ToJava(env, zowiJavaToUtf8(env, s));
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
