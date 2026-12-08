// RobotLink de ZowiDesktop por JNI, con su Scheduler y su transporte (BluetoothApi) puestos por Android.
// Es el módulo de ejemplo de la etapa F1.2: fija el patrón para el resto (ver MIGRATION_PLAN.md).
//
// Patrón:
//  - Un `long` opaco (puntero a LinkHandle) identifica el objeto del núcleo; la clase Kotlin lo guarda y lo
//    libera en close().
//  - Todas las llamadas llegan desde el hilo del núcleo (CoreThread); el núcleo no es multihilo.
//  - Los temporizadores los ejecuta el Handler de ese mismo hilo (Scheduler -> Kotlin -> fireTimer).
//  - Las referencias a objetos Java son globales y viven lo que el LinkHandle.
#include <jni.h>

#include <chrono>
#include <map>
#include <memory>
#include <string>

#include <zowi/bluetooth_api.h>
#include <zowi/robot_link.h>
#include <zowi/scheduler.h>

#include "jni_util.h"

namespace {

class JniScheduler : public zowi::Scheduler {
public:
    JniScheduler(JNIEnv *e, jobject host) : host_(e, host) {
        jclass c = e->GetObjectClass(host);
        mSchedule_ = e->GetMethodID(c, "schedule", "(II)V");
        mCancel_ = e->GetMethodID(c, "cancel", "(I)V");
        e->DeleteLocalRef(c);
    }

    std::int64_t nowMs() const override {
        using namespace std::chrono;
        return duration_cast<milliseconds>(steady_clock::now().time_since_epoch()).count();
    }

    TimerId schedule(int delayMs, Callback cb) override {
        const TimerId id = ++next_;
        timers_[id] = std::move(cb);
        JNIEnv *e = zowiEnv();
        e->CallVoidMethod(host_.get(), mSchedule_, id, delayMs);
        zowiCheckException(e, "Scheduler.schedule");
        return id;
    }

    void cancel(TimerId id) override {
        if (timers_.erase(id) == 0) return;   // ya disparado o cancelado
        JNIEnv *e = zowiEnv();
        e->CallVoidMethod(host_.get(), mCancel_, id);
        zowiCheckException(e, "Scheduler.cancel");
    }

    // Llamado por Kotlin cuando vence el temporizador.
    void fire(TimerId id) {
        auto it = timers_.find(id);
        if (it == timers_.end()) return;
        Callback cb = std::move(it->second);
        timers_.erase(it);
        cb();
    }

private:
    GlobalRef host_;
    jmethodID mSchedule_ = nullptr;
    jmethodID mCancel_ = nullptr;
    TimerId next_ = 0;
    std::map<TimerId, Callback> timers_;
};

// BluetoothApi sobre un objeto Kotlin `Transport`. Los eventos (datos, conexión) NO vuelven por aquí:
// quien posee el transporte los reenvía al enlace (NativeRobotLink.onData / onConnected...).
class JniBluetooth : public zowi::BluetoothApi {
public:
    JniBluetooth(JNIEnv *e, jobject transport) : obj_(e, transport) {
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
        e->DeleteLocalRef(c);
    }

    bool init() override { return callBool(mInit_, "initialize"); }
    bool isAdapterAvailable() const override { return callBool(mAdapter_, "isAdapterAvailable"); }
    void startDiscovery() override { callVoid(mStart_, "startDiscovery"); }
    void stopDiscovery() override { callVoid(mStop_, "stopDiscovery"); }
    bool connect(const std::string &address) override { return callBoolStr(mConnect_, address, "connect"); }
    void disconnect() override { callVoid(mDisconnect_, "disconnect"); }
    bool send(const std::string &data) override { return callBoolStr(mSend_, data, "send"); }
    bool isConnected() const override { return callBool(mIsConnected_, "isConnected"); }
    std::string lastError() const override {
        JNIEnv *e = zowiEnv();
        auto s = static_cast<jstring>(e->CallObjectMethod(obj_.get(), mLastError_));
        if (zowiCheckException(e, "lastError") || !s) return {};
        std::string out = zowiWireToStd(e, s);
        e->DeleteLocalRef(s);
        return out;
    }
    void setAutoReconnect(bool enabled, int reconnectIntervalMs) override {
        JNIEnv *e = zowiEnv();
        e->CallVoidMethod(obj_.get(), mAuto_, static_cast<jboolean>(enabled), reconnectIntervalMs);
        zowiCheckException(e, "setAutoReconnect");
    }
    void unpair(const std::string &address) override {
        JNIEnv *e = zowiEnv();
        jstring a = zowiWireToJava(e, address);
        e->CallVoidMethod(obj_.get(), mUnpair_, a);
        e->DeleteLocalRef(a);
        zowiCheckException(e, "unpair");
    }

private:
    bool callBool(jmethodID m, const char *what) const {
        JNIEnv *e = zowiEnv();
        const bool r = e->CallBooleanMethod(obj_.get(), m);
        return zowiCheckException(e, what) ? false : r;
    }
    void callVoid(jmethodID m, const char *what) {
        JNIEnv *e = zowiEnv();
        e->CallVoidMethod(obj_.get(), m);
        zowiCheckException(e, what);
    }
    bool callBoolStr(jmethodID m, const std::string &arg, const char *what) {
        JNIEnv *e = zowiEnv();
        jstring a = zowiWireToJava(e, arg);
        const bool r = e->CallBooleanMethod(obj_.get(), m, a);
        e->DeleteLocalRef(a);
        return zowiCheckException(e, what) ? false : r;
    }

    GlobalRef obj_;
    jmethodID mInit_, mAdapter_, mStart_, mStop_, mConnect_, mDisconnect_, mSend_, mIsConnected_,
        mLastError_, mAuto_, mUnpair_;
};

struct LinkHandle {
    LinkHandle(JNIEnv *e, jobject timerHost, jobject transport, jobject listener, float lowBattery)
        : scheduler(e, timerHost), backend(e, transport), link(scheduler, lowBattery), listener(e, listener) {
        jclass c = e->GetObjectClass(listener);
        mName = e->GetMethodID(c, "onNameChanged", "()V");
        mAppId = e->GetMethodID(c, "onAppIdChanged", "()V");
        mBattery = e->GetMethodID(c, "onBatteryChanged", "()V");
        mLow = e->GetMethodID(c, "onLowBattery", "(I)V");
        mSoftAck = e->GetMethodID(c, "onSoftwareAck", "()V");
        mFinalAck = e->GetMethodID(c, "onFinalAck", "()V");
        mIdentity = e->GetMethodID(c, "onIdentityChecked", "(Z)V");
        e->DeleteLocalRef(c);

        link.setBackend(&backend);
        zowi::RobotLink::Callbacks cb;
        cb.nameChanged = [this] { call(mName, "onNameChanged"); };
        cb.appIdChanged = [this] { call(mAppId, "onAppIdChanged"); };
        cb.batteryChanged = [this] { call(mBattery, "onBatteryChanged"); };
        cb.lowBatteryDetected = [this](int level) { call(mLow, "onLowBattery", level); };
        cb.softwareAck = [this] { call(mSoftAck, "onSoftwareAck"); };
        cb.finalAck = [this] { call(mFinalAck, "onFinalAck"); };
        cb.identityChecked = [this](bool match) { call(mIdentity, "onIdentityChecked", static_cast<jboolean>(match)); };
        link.setCallbacks(std::move(cb));
    }

    template <typename... A>
    void call(jmethodID m, const char *what, A... args) {
        JNIEnv *e = zowiEnv();
        e->CallVoidMethod(listener.get(), m, args...);
        zowiCheckException(e, what);
    }

    JniScheduler scheduler;
    JniBluetooth backend;
    zowi::RobotLink link;
    GlobalRef listener;
    jmethodID mName, mAppId, mBattery, mLow, mSoftAck, mFinalAck, mIdentity;
};

LinkHandle *H(jlong h) { return reinterpret_cast<LinkHandle *>(h); }

} // namespace

#define LINK_FN(ret, name) extern "C" JNIEXPORT ret JNICALL Java_edu_millanet_zowi_nativecore_NativeRobotLink_##name

LINK_FN(jlong, nativeCreate)(JNIEnv *env, jobject, jobject timerHost, jobject transport, jobject listener, jfloat lowBattery) {
    return reinterpret_cast<jlong>(new LinkHandle(env, timerHost, transport, listener, lowBattery));
}
LINK_FN(void, nativeDestroy)(JNIEnv *, jobject, jlong h) { delete H(h); }
LINK_FN(void, nativeFireTimer)(JNIEnv *, jobject, jlong h, jint id) { H(h)->scheduler.fire(id); }

LINK_FN(void, nativeOnConnected)(JNIEnv *env, jobject, jlong h, jstring verifyName) {
    if (verifyName) H(h)->link.onConnected(zowiWireToStd(env, verifyName));
    else H(h)->link.onConnected();
}
LINK_FN(void, nativeOnDisconnected)(JNIEnv *, jobject, jlong h) { H(h)->link.onDisconnected(); }
LINK_FN(void, nativeOnData)(JNIEnv *env, jobject, jlong h, jstring data) { H(h)->link.onData(zowiWireToStd(env, data)); }
LINK_FN(void, nativeRequestData)(JNIEnv *, jobject, jlong h) { H(h)->link.requestData(); }
LINK_FN(void, nativeSetPollingEnabled)(JNIEnv *, jobject, jlong h, jboolean on) { H(h)->link.setPollingEnabled(on); }
LINK_FN(void, nativeClearNameAndBattery)(JNIEnv *, jobject, jlong h) { H(h)->link.clearNameAndBattery(); }

LINK_FN(jstring, nativeName)(JNIEnv *env, jobject, jlong h) { return zowiWireToJava(env, H(h)->link.name()); }
LINK_FN(jstring, nativeAppId)(JNIEnv *env, jobject, jlong h) { return zowiWireToJava(env, H(h)->link.appId()); }
LINK_FN(jfloat, nativeBattery)(JNIEnv *, jobject, jlong h) { return H(h)->link.battery(); }
LINK_FN(jboolean, nativeConnected)(JNIEnv *, jobject, jlong h) { return H(h)->link.connected(); }
LINK_FN(jboolean, nativeIsBatteryLow)(JNIEnv *, jobject, jlong h) { return H(h)->link.isBatteryLow(); }
