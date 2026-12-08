// zowi::BluetoothApi sobre un objeto Kotlin `Transport` (Bluetooth SPP hoy; USB más adelante).
//
// Llamadas núcleo -> Kotlin: los métodos de BluetoothApi (connect, send...) se reenvían al objeto.
// Eventos Kotlin -> núcleo (datos, conexión, dispositivo, error, fin de búsqueda, olvidar): si se
// crea con un CoreLoop, el objeto Kotlin recibe un «peer» (attachPeer) y sus emit*() llegan aquí
// desde cualquier hilo; se encolan en el bucle del núcleo y allí se entregan a los callbacks que
// puso el ConnectionController. Al destruirse el backend el peer se anula (detachPeer), así que un
// evento tardío se descarta sin tocar memoria liberada.
#pragma once

#include <jni.h>

#include <memory>
#include <mutex>
#include <string>

#include <zowi/bluetooth_api.h>

#include "jni_util.h"

class CoreLoop;
class JniTransport;

struct TransportPeer {
    std::mutex mutex;
    JniTransport *backend = nullptr;   // null cuando el backend ya no existe
    CoreLoop *loop = nullptr;
};

class JniTransport : public zowi::BluetoothApi {
public:
    // `loop` == nullptr: sin eventos hacia el núcleo (el dueño Kotlin los reenvía él mismo).
    JniTransport(JNIEnv *e, jobject transport, CoreLoop *loop);
    ~JniTransport() override;

    bool init() override;
    bool isAdapterAvailable() const override;
    void startDiscovery() override;
    void stopDiscovery() override;
    bool connect(const std::string &address) override;
    void disconnect() override;
    bool send(const std::string &data) override;
    bool isConnected() const override;
    std::string lastError() const override;
    void setAutoReconnect(bool enabled, int reconnectIntervalMs) override;
    void unpair(const std::string &address) override;

    jobject javaObject() const { return obj_.get(); }

    // Entrega en el hilo del núcleo (las llama la tarea encolada por el peer).
    void deliverDevice(const zowi::DeviceInfo &d) { if (m_onDevice) m_onDevice(d); }
    void deliverData(const std::string &s) { if (m_onData) m_onData(s); }
    void deliverConnection(bool c) { if (m_onConnect) m_onConnect(c); }
    void deliverError(const std::string &s) { if (m_onError) m_onError(s); }
    void deliverUnpair(bool ok, const std::string &s) { if (m_onUnpairResult) m_onUnpairResult(ok, s); }
    void deliverScanFinished() { if (m_onScanFinished) m_onScanFinished(); }

private:
    bool callBool(jmethodID m, const char *what) const;
    void callVoid(jmethodID m, const char *what);
    bool callBoolUtf8(jmethodID m, const std::string &arg, const char *what);

    GlobalRef obj_;
    std::shared_ptr<TransportPeer> peer_;
    jmethodID mInit_, mAdapter_, mStart_, mStop_, mConnect_, mDisconnect_, mSend_, mIsConnected_,
        mLastError_, mAuto_, mUnpair_, mAttach_, mDetach_;
};
