// Utilidades JNI comunes. Reglas de la capa (ver .local/MIGRATION_PLAN.md, F1.2):
//  - TODO el núcleo corre en un único hilo de Android (CoreThread); nada de esto es multihilo.
//  - Ninguna excepción cruza la frontera: lo que lance Java se registra y se limpia.
//  - Las cadenas que viajan por el cable del robot son bytes: se pasan a Java como Latin-1
//    (un char por byte) y no como UTF-8 modificado, para no alterarlas.
#pragma once

#include <jni.h>

#include <string>

JavaVM *zowiJavaVm();

// JNIEnv del hilo actual (el hilo del núcleo ya es de Java; si no, se engancha).
inline JNIEnv *zowiEnv() {
    JNIEnv *e = nullptr;
    if (zowiJavaVm()->GetEnv(reinterpret_cast<void **>(&e), JNI_VERSION_1_6) == JNI_OK) return e;
    zowiJavaVm()->AttachCurrentThread(&e, nullptr);
    return e;
}

// Referencia global con RAII.
class GlobalRef {
public:
    GlobalRef() = default;
    GlobalRef(JNIEnv *e, jobject o) : ref_(o ? e->NewGlobalRef(o) : nullptr) {}
    GlobalRef(const GlobalRef &) = delete;
    GlobalRef &operator=(const GlobalRef &) = delete;
    ~GlobalRef() { reset(); }
    jobject get() const { return ref_; }
    void reset() {
        if (ref_) { zowiEnv()->DeleteGlobalRef(ref_); ref_ = nullptr; }
    }
private:
    jobject ref_ = nullptr;
};

// Registra y limpia una excepción pendiente. Devuelve true si la había.
bool zowiCheckException(JNIEnv *e, const char *where);

// Bytes <-> String de Java (Latin-1, un char por byte).
std::string zowiWireToStd(JNIEnv *e, jstring s);
jstring zowiWireToJava(JNIEnv *e, const std::string &s);

// Texto UTF-8 del núcleo (JSON, registros) <-> String de Java. Las secuencias no válidas se
// sustituyen por U+FFFD; no se usa NewStringUTF porque espera UTF-8 *modificado*.
jstring zowiUtf8ToJava(JNIEnv *e, const std::string &s);
std::string zowiJavaToUtf8(JNIEnv *e, jstring s);

void zowiLogError(const char *where, const char *what);

// Ninguna excepción de C++ cruza la frontera JNI: cada punto de entrada que llama al núcleo
// va envuelto en ZOWI_GUARD(nombre, valor_si_falla, { ... }).
#define ZOWI_GUARD(where, fallback, body)                                   \
    try { body }                                                           \
    catch (const std::exception &ex) { zowiLogError(where, ex.what()); }   \
    catch (...) { zowiLogError(where, "excepción desconocida"); }          \
    return fallback;
