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
