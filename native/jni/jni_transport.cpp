#include "jni_transport.h"

#include "core_loop.h"

JniTransport::JniTransport(JNIEnv *e, jobject transport, CoreLoop *loop) : obj_(e, transport) {
    jclass c = e->GetObjectClass(transport);
    mInit_ = e->GetMethodID(c, "initialize", "()Z");
    mAdapter_ = e->GetMethodID(c, "isAdapterAvailable", "()Z");
    mStart_ = e->GetMethodID(c, "startDiscovery", "()V");
    mStop_ = e->GetMethodID(c, "stopDiscovery", "()V");
    mConnect_ = e->GetMethodID(c, "connect", "(Ljava/lang/String;)Z");
    mDisconnect_ = e->GetMethodID(c, "disconnect", "()V");
    mSend_ = e->GetMethodID(c, "send", "(Ljava/lang/String;)Z");
    mIsConnected_ = e->GetMethodID(c, "isConnected", "()Z");
    mLastError_ = e->GetMethodID(c, "lastError", "()Ljava/lang/String;");
    mAuto_ = e->GetMethodID(c, "setAutoReconnect", "(ZI)V");
    mUnpair_ = e->GetMethodID(c, "unpair", "(Ljava/lang/String;)V");
    mAttach_ = e->GetMethodID(c, "jniAttachPeer", "(J)V");
    mDetach_ = e->GetMethodID(c, "jniDetachPeer", "()V");
    e->DeleteLocalRef(c);

    if (loop) {
        peer_ = std::make_shared<TransportPeer>();
        peer_->backend = this;
        peer_->loop = loop;
        // Kotlin guarda una copia del shared_ptr en el heap y la libera con nativeReleasePeer.
        auto *handle = new std::shared_ptr<TransportPeer>(peer_);
        e->CallVoidMethod(obj_.get(), mAttach_, reinterpret_cast<jlong>(handle));
        if (zowiCheckException(e, "Transport.attachPeer")) delete handle;
    }
}

JniTransport::~JniTransport() {
    if (peer_) {
        {
            std::lock_guard<std::mutex> lock(peer_->mutex);
            peer_->backend = nullptr;
            peer_->loop = nullptr;
        }
        // Fuera del cerrojo: detachPeer toma el cerrojo de Kotlin, y emit* toma los dos en el otro
        // orden (Kotlin y luego este), así que aquí no se puede tener el nuestro.
        JNIEnv *e = zowiEnv();
        e->CallVoidMethod(obj_.get(), mDetach_);
        zowiCheckException(e, "Transport.detachPeer");
    }
}

bool JniTransport::init() { return callBool(mInit_, "initialize"); }
bool JniTransport::isAdapterAvailable() const { return callBool(mAdapter_, "isAdapterAvailable"); }
void JniTransport::startDiscovery() { callVoid(mStart_, "startDiscovery"); }
void JniTransport::stopDiscovery() { callVoid(mStop_, "stopDiscovery"); }
bool JniTransport::connect(const std::string &address) { return callBoolUtf8(mConnect_, address, "connect"); }
void JniTransport::disconnect() { callVoid(mDisconnect_, "disconnect"); }
bool JniTransport::isConnected() const { return callBool(mIsConnected_, "isConnected"); }

bool JniTransport::send(const std::string &data) {
    JNIEnv *e = zowiEnv();
    jstring a = zowiWireToJava(e, data);   // bytes del cable
    const bool r = e->CallBooleanMethod(obj_.get(), mSend_, a);
    e->DeleteLocalRef(a);
    return zowiCheckException(e, "send") ? false : r;
}

std::string JniTransport::lastError() const {
    JNIEnv *e = zowiEnv();
    auto s = static_cast<jstring>(e->CallObjectMethod(obj_.get(), mLastError_));
    if (zowiCheckException(e, "lastError") || !s) return {};
    std::string out = zowiJavaToUtf8(e, s);
    e->DeleteLocalRef(s);
    return out;
}

void JniTransport::setAutoReconnect(bool enabled, int reconnectIntervalMs) {
    JNIEnv *e = zowiEnv();
    e->CallVoidMethod(obj_.get(), mAuto_, static_cast<jboolean>(enabled), reconnectIntervalMs);
    zowiCheckException(e, "setAutoReconnect");
}

void JniTransport::unpair(const std::string &address) {
    JNIEnv *e = zowiEnv();
    jstring a = zowiUtf8ToJava(e, address);
    e->CallVoidMethod(obj_.get(), mUnpair_, a);
    e->DeleteLocalRef(a);
    zowiCheckException(e, "unpair");
}

bool JniTransport::callBool(jmethodID m, const char *what) const {
    JNIEnv *e = zowiEnv();
    const bool r = e->CallBooleanMethod(obj_.get(), m);
    return zowiCheckException(e, what) ? false : r;
}

void JniTransport::callVoid(jmethodID m, const char *what) {
    JNIEnv *e = zowiEnv();
    e->CallVoidMethod(obj_.get(), m);
    zowiCheckException(e, what);
}

bool JniTransport::callBoolUtf8(jmethodID m, const std::string &arg, const char *what) {
    JNIEnv *e = zowiEnv();
    jstring a = zowiUtf8ToJava(e, arg);
    const bool r = e->CallBooleanMethod(obj_.get(), m, a);
    e->DeleteLocalRef(a);
    return zowiCheckException(e, what) ? false : r;
}

// --- Eventos desde Kotlin (cualquier hilo) ------------------------------------------------------

namespace {

std::shared_ptr<TransportPeer> peerOf(jlong h) {
    return *reinterpret_cast<std::shared_ptr<TransportPeer> *>(h);
}

// Encola `deliver(backend)` en el bucle del núcleo si el backend sigue vivo.
template <typename F>
void emit(jlong h, F deliver) {
    if (h == 0) return;
    auto peer = peerOf(h);
    std::lock_guard<std::mutex> lock(peer->mutex);
    if (!peer->loop || !peer->backend) return;
    peer->loop->post([peer, deliver = std::move(deliver)]() {
        JniTransport *b;
        {
            std::lock_guard<std::mutex> l(peer->mutex);
            b = peer->backend;
        }
        if (b) deliver(*b);
    });
}

} // namespace

#define TRANSPORT_FN(ret, name) extern "C" JNIEXPORT ret JNICALL Java_edu_millanet_zowi_nativecore_Transport_##name

TRANSPORT_FN(void, nativeReleasePeer)(JNIEnv *, jclass, jlong h) {
    delete reinterpret_cast<std::shared_ptr<TransportPeer> *>(h);
}

TRANSPORT_FN(void, nativeEmitData)(JNIEnv *env, jclass, jlong h, jstring data) {
    ZOWI_GUARD("emitData", , {
        std::string s = zowiWireToStd(env, data);
        emit(h, [s](JniTransport &b) { b.deliverData(s); });
    })
}

TRANSPORT_FN(void, nativeEmitConnection)(JNIEnv *, jclass, jlong h, jboolean connected) {
    ZOWI_GUARD("emitConnection", , {
        const bool c = connected;
        emit(h, [c](JniTransport &b) { b.deliverConnection(c); });
    })
}

TRANSPORT_FN(void, nativeEmitDevice)(JNIEnv *env, jclass, jlong h, jstring name, jstring address, jint rssi) {
    ZOWI_GUARD("emitDevice", , {
        zowi::DeviceInfo d;
        d.name = zowiJavaToUtf8(env, name);
        d.address = zowiJavaToUtf8(env, address);
        d.rssi = rssi;
        emit(h, [d](JniTransport &b) { b.deliverDevice(d); });
    })
}

TRANSPORT_FN(void, nativeEmitError)(JNIEnv *env, jclass, jlong h, jstring message) {
    ZOWI_GUARD("emitError", , {
        std::string s = zowiJavaToUtf8(env, message);
        emit(h, [s](JniTransport &b) { b.deliverError(s); });
    })
}

TRANSPORT_FN(void, nativeEmitUnpair)(JNIEnv *env, jclass, jlong h, jboolean ok, jstring message) {
    ZOWI_GUARD("emitUnpair", , {
        const bool okb = ok;
        std::string s = zowiJavaToUtf8(env, message);
        emit(h, [okb, s](JniTransport &b) { b.deliverUnpair(okb, s); });
    })
}

TRANSPORT_FN(void, nativeEmitScanFinished)(JNIEnv *, jclass, jlong h) {
    ZOWI_GUARD("emitScanFinished", , {
        emit(h, [](JniTransport &b) { b.deliverScanFinished(); });
    })
}
