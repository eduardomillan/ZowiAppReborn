// zowi::ConnectionController de ZowiDesktop por JNI (etapa F1.5 del plan).
//
// Piezas:
//   CoreLoop      Scheduler + cola de post(); el Handler de CoreThread solo lo despierta.
//   JniPlatform   ConnectionPlatform sobre un objeto Kotlin ConnectionPlatformHost.
//   JniListener   ConnectionListener hacia un objeto Kotlin ConnectionEvents.
//   El registro del Zowi se guarda con SessionRegistrationStore en la carpeta de datos de la app
//   (el mismo formato de sesión que Desktop).
//
// Reglas (ver NativeConnection.kt): todas las llamadas llegan desde el hilo del núcleo; los textos
// del cable (sendData, onDataReceived) viajan en Latin-1 y el resto (direcciones, nombres, JSON,
// registros) en UTF-8; ninguna excepción de C++ cruza la frontera (ZOWI_GUARD).
#include <jni.h>

#include <memory>
#include <string>
#include <vector>

#include <zowi/connection_controller.h>

#include "core_loop.h"
#include "jni_transport.h"
#include "jni_util.h"

namespace {

// --- Plataforma ------------------------------------------------------------------------------

class JniPlatform : public zowi::ConnectionPlatform {
public:
    JniPlatform(JNIEnv *e, jobject host, CoreLoop &loop) : host_(e, host), loop_(loop) {
        jclass c = e->GetObjectClass(host);
        mCreateBt_ = e->GetMethodID(c, "createBluetoothTransport", "()Ledu/millanet/zowi/nativecore/Transport;");
        mCreateSerial_ = e->GetMethodID(c, "createSerialTransport", "(II)Ledu/millanet/zowi/nativecore/Transport;");
        mCreateProbe_ = e->GetMethodID(c, "createProbeTransport", "(I)Ledu/millanet/zowi/nativecore/Transport;");
        mHasSerial_ = e->GetMethodID(c, "hasSerial", "()Z");
        mListPorts_ = e->GetMethodID(c, "listSerialPorts", "()[Ljava/lang/String;");
        mBtAvail_ = e->GetMethodID(c, "bluetoothAdapterAvailable", "()Z");
        mBootLink_ = e->GetMethodID(c, "setBootloaderLink", "(Ledu/millanet/zowi/nativecore/Transport;I)V");
        mRunBaud_ = e->GetMethodID(c, "setRunningBaud", "(Ledu/millanet/zowi/nativecore/Transport;I)V");
        mReset_ = e->GetMethodID(c, "pulseReset", "(Ledu/millanet/zowi/nativecore/Transport;)V");
        e->DeleteLocalRef(c);
    }

    void post(std::function<void()> task) override { loop_.post(std::move(task)); }
    void pumpEvents() override { loop_.run(); }

    std::unique_ptr<zowi::BluetoothApi> createBluetoothBackend() override {
        return wrap(callObject(mCreateBt_, "createBluetoothTransport"));
    }
    std::unique_ptr<zowi::BluetoothApi> createSerialBackend(int baud, int bootDelayMs) override {
        return wrap(callObject(mCreateSerial_, "createSerialTransport", baud, bootDelayMs));
    }
    std::unique_ptr<zowi::BluetoothApi> createProbeBackend(int baud) override {
        return wrap(callObject(mCreateProbe_, "createProbeTransport", baud));
    }

    bool hasSerial() const override { return callBool(mHasSerial_, "hasSerial"); }
    bool bluetoothAdapterAvailable() override { return callBool(mBtAvail_, "bluetoothAdapterAvailable"); }

    std::vector<std::string> listSerialPorts() override {
        std::vector<std::string> out;
        JNIEnv *e = zowiEnv();
        auto arr = static_cast<jobjectArray>(e->CallObjectMethod(host_.get(), mListPorts_));
        if (zowiCheckException(e, "listSerialPorts") || !arr) return out;
        const jsize n = e->GetArrayLength(arr);
        for (jsize i = 0; i < n; ++i) {
            auto s = static_cast<jstring>(e->GetObjectArrayElement(arr, i));
            out.push_back(zowiJavaToUtf8(e, s));
            e->DeleteLocalRef(s);
        }
        e->DeleteLocalRef(arr);
        return out;
    }

    void setBootloaderLink(zowi::BluetoothApi &serial, int baud) override { callOnTransport(mBootLink_, serial, baud, "setBootloaderLink"); }
    void setRunningBaud(zowi::BluetoothApi &serial, int baud) override { callOnTransport(mRunBaud_, serial, baud, "setRunningBaud"); }
    void pulseReset(zowi::BluetoothApi &serial) override {
        auto *t = dynamic_cast<JniTransport *>(&serial);
        if (!t) return;
        JNIEnv *e = zowiEnv();
        e->CallVoidMethod(host_.get(), mReset_, t->javaObject());
        zowiCheckException(e, "pulseReset");
    }

private:
    template <typename... A>
    jobject callObject(jmethodID m, const char *what, A... args) {
        JNIEnv *e = zowiEnv();
        jobject o = e->CallObjectMethod(host_.get(), m, args...);
        if (zowiCheckException(e, what)) return nullptr;
        return o;
    }
    std::unique_ptr<zowi::BluetoothApi> wrap(jobject transport) {
        if (!transport) return nullptr;
        JNIEnv *e = zowiEnv();
        auto t = std::make_unique<JniTransport>(e, transport, &loop_);
        e->DeleteLocalRef(transport);
        return t;
    }
    bool callBool(jmethodID m, const char *what) const {
        JNIEnv *e = zowiEnv();
        const bool r = e->CallBooleanMethod(host_.get(), m);
        return zowiCheckException(e, what) ? false : r;
    }
    void callOnTransport(jmethodID m, zowi::BluetoothApi &serial, int baud, const char *what) {
        auto *t = dynamic_cast<JniTransport *>(&serial);
        if (!t) return;
        JNIEnv *e = zowiEnv();
        e->CallVoidMethod(host_.get(), m, t->javaObject(), baud);
        zowiCheckException(e, what);
    }

    GlobalRef host_;
    CoreLoop &loop_;
    jmethodID mCreateBt_, mCreateSerial_, mCreateProbe_, mHasSerial_, mListPorts_, mBtAvail_,
        mBootLink_, mRunBaud_, mReset_;
};

// --- Avisos hacia Kotlin ---------------------------------------------------------------------

class JniListener : public zowi::ConnectionListener {
public:
    JniListener(JNIEnv *e, jobject events) : obj_(e, events) {
        jclass c = e->GetObjectClass(events);
        auto m = [&](const char *name, const char *sig) { return e->GetMethodID(c, name, sig); };
        mConnected_ = m("onConnectedChanged", "(Z)V");
        mConnecting_ = m("onConnectingChanged", "()V");
        mScanning_ = m("onScanningChanged", "()V");
        mScanFinished_ = m("onScanFinished", "()V");
        mDiscovered_ = m("onDeviceDiscovered", "(Ljava/lang/String;Ljava/lang/String;)V");
        mDevice_ = m("onDeviceChanged", "()V");
        mAppId_ = m("onAppIdChanged", "()V");
        mBattery_ = m("onBatteryChanged", "()V");
        mLowBattery_ = m("onLowBattery", "(I)V");
        mData_ = m("onDataReceived", "(Ljava/lang/String;)V");
        mSoftAck_ = m("onSoftwareAck", "()V");
        mFinalAck_ = m("onFinalAck", "()V");
        mError_ = m("jniOnError", "(ILjava/lang/String;)V");
        mUsbIdentity_ = m("onUsbIdentityMismatch", "()V");
        mUsbMismatch_ = m("onUsbMismatchChanged", "()V");
        mUnpair_ = m("onUnpairFinished", "(ZLjava/lang/String;)V");
        mPref_ = m("onTransportPreferenceChanged", "()V");
        mActive_ = m("onActiveTransportChanged", "()V");
        mTransports_ = m("onTransportsChanged", "()V");
        mBoth_ = m("onBothTransportsAvailable", "()V");
        mSituation_ = m("onSituationChanged", "()V");
        mStartup_ = m("onStartupConnectChanged", "()V");
        mRestoring_ = m("onRestoringChanged", "()V");
        mAwaiting_ = m("onAwaitingBatteryConfirmChanged", "()V");
        mRestoreStarted_ = m("onRestoreStarted", "()V");
        mRestoreProgress_ = m("onRestoreProgress", "(III)V");
        mRestoreBattery_ = m("onRestoreBatteryLow", "(F)V");
        mRestoreFinished_ = m("jniOnRestoreFinished", "(ZILjava/lang/String;)V");
        mLog_ = m("jniOnLog", "(ILjava/lang/String;)V");
        e->DeleteLocalRef(c);
    }

    void onConnectedChanged(bool c) override { call(mConnected_, "onConnectedChanged", static_cast<jboolean>(c)); }
    void onConnectingChanged() override { call(mConnecting_, "onConnectingChanged"); }
    void onScanningChanged() override { call(mScanning_, "onScanningChanged"); }
    void onScanFinished() override { call(mScanFinished_, "onScanFinished"); }
    void onDeviceDiscovered(const std::string &name, const std::string &address) override {
        JNIEnv *e = zowiEnv();
        jstring n = zowiUtf8ToJava(e, name), a = zowiUtf8ToJava(e, address);
        call(mDiscovered_, "onDeviceDiscovered", n, a);
        e->DeleteLocalRef(n);
        e->DeleteLocalRef(a);
    }
    void onDeviceChanged() override { call(mDevice_, "onDeviceChanged"); }
    void onAppIdChanged() override { call(mAppId_, "onAppIdChanged"); }
    void onBatteryChanged() override { call(mBattery_, "onBatteryChanged"); }
    void onLowBattery(int level) override { call(mLowBattery_, "onLowBattery", level); }
    void onDataReceived(const std::string &data) override { withWire(mData_, "onDataReceived", data); }
    void onSoftwareAck() override { call(mSoftAck_, "onSoftwareAck"); }
    void onFinalAck() override { call(mFinalAck_, "onFinalAck"); }
    void onError(zowi::ConnectionError code, const std::string &detail) override {
        textLast(mError_, "onError", detail, static_cast<jint>(code));
    }
    void onUsbIdentityMismatch() override { call(mUsbIdentity_, "onUsbIdentityMismatch"); }
    void onUsbMismatchChanged() override { call(mUsbMismatch_, "onUsbMismatchChanged"); }
    void onUnpairFinished(bool ok, const std::string &message) override {
        textLast(mUnpair_, "onUnpairFinished", message, static_cast<jboolean>(ok));
    }
    void onTransportPreferenceChanged() override { call(mPref_, "onTransportPreferenceChanged"); }
    void onActiveTransportChanged() override { call(mActive_, "onActiveTransportChanged"); }
    void onTransportsChanged() override { call(mTransports_, "onTransportsChanged"); }
    void onBothTransportsAvailable() override { call(mBoth_, "onBothTransportsAvailable"); }
    void onSituationChanged() override { call(mSituation_, "onSituationChanged"); }
    void onStartupConnectChanged() override { call(mStartup_, "onStartupConnectChanged"); }
    void onRestoringChanged() override { call(mRestoring_, "onRestoringChanged"); }
    void onAwaitingBatteryConfirmChanged() override { call(mAwaiting_, "onAwaitingBatteryConfirmChanged"); }
    void onRestoreStarted() override { call(mRestoreStarted_, "onRestoreStarted"); }
    void onRestoreProgress(int percent, int written, int total) override {
        call(mRestoreProgress_, "onRestoreProgress", percent, written, total);
    }
    void onRestoreBatteryLow(float level) override { call(mRestoreBattery_, "onRestoreBatteryLow", level); }
    void onRestoreFinished(bool success, zowi::RestoreResult result, const std::string &detail) override {
        textLast(mRestoreFinished_, "onRestoreFinished", detail, static_cast<jboolean>(success), static_cast<jint>(result));
    }
    void onLog(zowi::LogLevel level, const std::string &text) override {
        textLast(mLog_, "onLog", text, static_cast<jint>(level));
    }

private:
    template <typename... A>
    void call(jmethodID m, const char *what, A... args) {
        JNIEnv *e = zowiEnv();
        e->CallVoidMethod(obj_.get(), m, args...);
        zowiCheckException(e, what);
    }
    // Un texto UTF-8 como último argumento, tras los demás.
    template <typename... A>
    void textLast(jmethodID m, const char *what, const std::string &text, A... leading) {
        JNIEnv *e = zowiEnv();
        jstring s = zowiUtf8ToJava(e, text);
        call(m, what, leading..., s);
        e->DeleteLocalRef(s);
    }
    void withWire(jmethodID m, const char *what, const std::string &data) {
        JNIEnv *e = zowiEnv();
        jstring s = zowiWireToJava(e, data);
        call(m, what, s);
        e->DeleteLocalRef(s);
    }

    GlobalRef obj_;
    jmethodID mConnected_, mConnecting_, mScanning_, mScanFinished_, mDiscovered_, mDevice_, mAppId_,
        mBattery_, mLowBattery_, mData_, mSoftAck_, mFinalAck_, mError_, mUsbIdentity_, mUsbMismatch_,
        mUnpair_, mPref_, mActive_, mTransports_, mBoth_, mSituation_, mStartup_, mRestoring_,
        mAwaiting_, mRestoreStarted_, mRestoreProgress_, mRestoreBattery_, mRestoreFinished_, mLog_;
};

// --- El objeto que guarda Kotlin -------------------------------------------------------------

zowi::ConnectionConfig configFrom(JNIEnv *e, jintArray ints, jfloat lowBattery, jboolean simulateLow) {
    zowi::ConnectionConfig c;
    jint v[7] = {c.usbBaud, c.usbBootloaderBaud, c.connectTimeoutMs, c.pollIntervalMs,
                 c.probeTimeoutMs, c.serialBootDelayMs, 0};
    if (ints && e->GetArrayLength(ints) >= 6) e->GetIntArrayRegion(ints, 0, 6, v);
    c.usbBaud = v[0];
    c.usbBootloaderBaud = v[1];
    c.connectTimeoutMs = v[2];
    c.pollIntervalMs = v[3];
    c.probeTimeoutMs = v[4];
    c.serialBootDelayMs = v[5];
    c.lowBatteryThreshold = lowBattery;
    c.simulateLowBattery = simulateLow;
    return c;
}

// El orden de los miembros importa: se destruyen al revés, así que el controlador (que destruye
// los backends y con ellos anula sus peers) se va antes que la plataforma y el bucle.
struct ConnectionHandle {
    ConnectionHandle(JNIEnv *e, jobject loopHost, jobject platformHost, jobject events,
                     const std::string &configDir, const zowi::ConnectionConfig &config)
        : loop(e, loopHost), platform(e, platformHost, loop), store(configDir), listener(e, events),
          controller(loop, platform, store, config) {
        controller.setListener(&listener);
    }
    ~ConnectionHandle() { controller.setListener(nullptr); }

    CoreLoop loop;
    JniPlatform platform;
    zowi::SessionRegistrationStore store;
    JniListener listener;
    zowi::ConnectionController controller;
};

ConnectionHandle *H(jlong h) { return reinterpret_cast<ConnectionHandle *>(h); }
zowi::ConnectionController &C(jlong h) { return H(h)->controller; }

} // namespace

#define CONN_FN(ret, name) extern "C" JNIEXPORT ret JNICALL Java_edu_millanet_zowi_nativecore_NativeConnection_##name

CONN_FN(jlong, nativeCreate)(JNIEnv *env, jobject, jobject loopHost, jobject platformHost, jobject events,
                             jstring configDir, jintArray ints, jfloat lowBattery, jboolean simulateLow) {
    ZOWI_GUARD("nativeCreate", 0, {
        auto *h = new ConnectionHandle(env, loopHost, platformHost, events, zowiJavaToUtf8(env, configDir),
                                       configFrom(env, ints, lowBattery, simulateLow));
        return reinterpret_cast<jlong>(h);
    })
}

CONN_FN(void, nativeDestroy)(JNIEnv *, jobject, jlong h) {
    ZOWI_GUARD("nativeDestroy", , { delete H(h); })
}

CONN_FN(void, nativeRun)(JNIEnv *, jobject, jlong h) { ZOWI_GUARD("nativeRun", , { H(h)->loop.run(); }) }

// --- Arranque ---
CONN_FN(void, nativeStart)(JNIEnv *, jobject, jlong h) { ZOWI_GUARD("start", , { C(h).start(); }) }
CONN_FN(void, nativeFinishStartup)(JNIEnv *, jobject, jlong h, jboolean bt) {
    ZOWI_GUARD("finishStartup", , { C(h).finishStartup(bt); })
}
CONN_FN(void, nativeConfigureStartup)(JNIEnv *, jobject, jlong h, jboolean bySystem, jboolean value) {
    ZOWI_GUARD("configureStartup", , { C(h).configureStartup(bySystem, value); })
}

// --- Estado ---
CONN_FN(jstring, nativeStateJson)(JNIEnv *env, jobject, jlong h) {
    // stateJson() usa json::dump() estricto: un nombre con bytes que no son UTF-8 lanzaría.
    ZOWI_GUARD("stateJson", zowiUtf8ToJava(env, "{}"), { return zowiUtf8ToJava(env, C(h).stateJson()); })
}
CONN_FN(jint, nativeSituation)(JNIEnv *, jobject, jlong h) {
    ZOWI_GUARD("situation", 0, { return static_cast<jint>(C(h).situation()); })
}
CONN_FN(jboolean, nativeConnected)(JNIEnv *, jobject, jlong h) { ZOWI_GUARD("connected", false, { return C(h).connected(); }) }
CONN_FN(jboolean, nativeConnecting)(JNIEnv *, jobject, jlong h) { ZOWI_GUARD("connecting", false, { return C(h).connecting(); }) }
CONN_FN(jstring, nativeDeviceName)(JNIEnv *env, jobject, jlong h) {
    ZOWI_GUARD("deviceName", nullptr, { return zowiWireToJava(env, C(h).deviceName()); })
}
CONN_FN(jstring, nativeDeviceAddress)(JNIEnv *env, jobject, jlong h) {
    ZOWI_GUARD("deviceAddress", nullptr, { return zowiUtf8ToJava(env, C(h).deviceAddress()); })
}
CONN_FN(jstring, nativeAppId)(JNIEnv *env, jobject, jlong h) {
    ZOWI_GUARD("appId", nullptr, { return zowiWireToJava(env, C(h).appId()); })
}
CONN_FN(jint, nativeBattery)(JNIEnv *, jobject, jlong h) { ZOWI_GUARD("battery", -1, { return C(h).battery(); }) }

// --- Acciones ---
CONN_FN(void, nativeConnectToDevice)(JNIEnv *env, jobject, jlong h, jstring a) {
    ZOWI_GUARD("connectToDevice", , { C(h).connectToDevice(zowiJavaToUtf8(env, a)); })
}
CONN_FN(void, nativeConnectUsb)(JNIEnv *env, jobject, jlong h, jstring port) {
    ZOWI_GUARD("connectUsb", , { C(h).connectUsb(zowiJavaToUtf8(env, port)); })
}
CONN_FN(void, nativeDisconnect)(JNIEnv *, jobject, jlong h) { ZOWI_GUARD("disconnect", , { C(h).disconnectFromDevice(); }) }
CONN_FN(void, nativeUserDisconnect)(JNIEnv *, jobject, jlong h) { ZOWI_GUARD("userDisconnect", , { C(h).userDisconnect(); }) }
CONN_FN(void, nativeStartScan)(JNIEnv *, jobject, jlong h) { ZOWI_GUARD("startScan", , { C(h).startScan(); }) }
CONN_FN(void, nativeStopScan)(JNIEnv *, jobject, jlong h) { ZOWI_GUARD("stopScan", , { C(h).stopScan(); }) }
CONN_FN(void, nativeUnpair)(JNIEnv *env, jobject, jlong h, jstring a) {
    ZOWI_GUARD("unpair", , { C(h).unpairDevice(zowiJavaToUtf8(env, a)); })
}
CONN_FN(void, nativeSendData)(JNIEnv *env, jobject, jlong h, jstring data) {
    ZOWI_GUARD("sendData", , { C(h).sendData(zowiWireToStd(env, data)); })
}
CONN_FN(void, nativeSetDeviceName)(JNIEnv *env, jobject, jlong h, jstring name) {
    ZOWI_GUARD("setDeviceName", , { C(h).setDeviceName(zowiWireToStd(env, name)); })
}
CONN_FN(void, nativeSetDataPolling)(JNIEnv *, jobject, jlong h, jboolean on) {
    ZOWI_GUARD("setDataPolling", , { C(h).setDataPollingEnabled(on); })
}
CONN_FN(void, nativeSetTransportPreference)(JNIEnv *, jobject, jlong h, jint t) {
    ZOWI_GUARD("setTransportPreference", , { C(h).setTransportPreference(static_cast<zowi::TransportKind>(t)); })
}
CONN_FN(void, nativeSetStartupConnect)(JNIEnv *, jobject, jlong h, jboolean on) {
    ZOWI_GUARD("setStartupConnect", , { C(h).setStartupConnect(on); })
}
CONN_FN(void, nativeRefreshTransports)(JNIEnv *, jobject, jlong h) { ZOWI_GUARD("refreshTransports", , { C(h).refreshTransports(); }) }
CONN_FN(void, nativeClearUsbMismatch)(JNIEnv *, jobject, jlong h) { ZOWI_GUARD("clearUsbMismatch", , { C(h).clearUsbMismatch(); }) }

// --- Firmware ---
CONN_FN(jint, nativeCheckRestore)(JNIEnv *env, jobject, jlong h, jstring path) {
    ZOWI_GUARD("checkRestore", static_cast<jint>(zowi::RestoreCheck::EmptyPath),
               { return static_cast<jint>(C(h).checkRestore(zowiJavaToUtf8(env, path))); })
}
CONN_FN(void, nativeStartRestore)(JNIEnv *env, jobject, jlong h, jstring path, jboolean ack) {
    ZOWI_GUARD("startRestore", , { C(h).startRestore(zowiJavaToUtf8(env, path), ack); })
}
CONN_FN(void, nativeFailRestore)(JNIEnv *env, jobject, jlong h, jint code, jstring detail) {
    ZOWI_GUARD("failRestore", , { C(h).failRestore(static_cast<zowi::RestoreResult>(code), zowiJavaToUtf8(env, detail)); })
}
CONN_FN(void, nativeConfirmRestoreBattery)(JNIEnv *, jobject, jlong h, jboolean proceed) {
    ZOWI_GUARD("confirmRestoreBattery", , { C(h).confirmRestoreBattery(proceed); })
}

// --- Registro del Zowi (lo que en Desktop escribe su SessionController) ---
CONN_FN(jstring, nativeGetRegistration)(JNIEnv *env, jobject, jlong h, jstring key, jstring fallback) {
    ZOWI_GUARD("getRegistration", fallback, {
        return zowiUtf8ToJava(env, H(h)->store.get(zowiJavaToUtf8(env, key), zowiJavaToUtf8(env, fallback)));
    })
}
CONN_FN(void, nativeSetRegistration)(JNIEnv *env, jobject, jlong h, jstring key, jstring value) {
    ZOWI_GUARD("setRegistration", , { H(h)->store.set(zowiJavaToUtf8(env, key), zowiJavaToUtf8(env, value)); })
}
