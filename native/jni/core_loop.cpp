#include "core_loop.h"

#include <chrono>
#include <vector>

CoreLoop::CoreLoop(JNIEnv *e, jobject host) : host_(e, host) {
    jclass c = e->GetObjectClass(host);
    mWakeNow_ = e->GetMethodID(c, "jniWakeNow", "()V");
    mWakeIn_ = e->GetMethodID(c, "jniWakeIn", "(J)V");
    e->DeleteLocalRef(c);
}

CoreLoop::~CoreLoop() { shutdown(); }

void CoreLoop::shutdown() {
    std::lock_guard<std::mutex> lock(mutex_);
    alive_ = false;
    tasks_.clear();
}

std::int64_t CoreLoop::nowMs() const {
    using namespace std::chrono;
    return duration_cast<milliseconds>(steady_clock::now().time_since_epoch()).count();
}

CoreLoop::TimerId CoreLoop::schedule(int delayMs, Callback cb) {
    TimerId id = ++next_;
    if (id == kNoTimer) id = ++next_;
    timers_[id] = Timer{nowMs() + (delayMs > 0 ? delayMs : 0), std::move(cb)};
    armTimerWake();
    return id;
}

void CoreLoop::cancel(TimerId id) {
    timers_.erase(id);   // un despertar de más no hace daño: run() no encontrará nada vencido
}

void CoreLoop::post(std::function<void()> task) {
    {
        std::lock_guard<std::mutex> lock(mutex_);
        if (!alive_) return;
        tasks_.push_back(std::move(task));
        // La llamada a Kotlin va dentro del cerrojo: así shutdown() no puede adelantarse y dejar
        // al anfitrión con un objeto destruido. wakeNow() solo hace Handler.post: no bloquea.
        if (!wakePending_.exchange(true)) {
            JNIEnv *e = zowiEnv();
            e->CallVoidMethod(host_.get(), mWakeNow_);
            zowiCheckException(e, "CoreLoop.wakeNow");
        }
    }
}

void CoreLoop::run() {
    wakePending_ = false;
    // 1. Tareas encoladas (las que lleguen mientras tanto también se ejecutan).
    for (;;) {
        std::function<void()> task;
        {
            std::lock_guard<std::mutex> lock(mutex_);
            if (!alive_ || tasks_.empty()) break;
            task = std::move(tasks_.front());
            tasks_.pop_front();
        }
        try { task(); }
        catch (const std::exception &ex) { zowiLogError("CoreLoop task", ex.what()); }
        catch (...) { zowiLogError("CoreLoop task", "excepción desconocida"); }
    }
    // 2. Temporizadores vencidos. Se recogen los ids primero: un callback puede cancelar otros.
    const std::int64_t now = nowMs();
    std::vector<TimerId> due;
    for (const auto &[id, t] : timers_)
        if (t.deadline <= now) due.push_back(id);
    for (TimerId id : due) {
        auto it = timers_.find(id);
        if (it == timers_.end()) continue;
        Callback cb = std::move(it->second.cb);
        timers_.erase(it);
        try { cb(); }
        catch (const std::exception &ex) { zowiLogError("CoreLoop timer", ex.what()); }
        catch (...) { zowiLogError("CoreLoop timer", "excepción desconocida"); }
    }
    armedDeadline_ = -1;   // el despertador de temporizadores que nos trajo aquí ya se consumió
    armTimerWake();
}

void CoreLoop::armTimerWake() {
    {
        std::lock_guard<std::mutex> lock(mutex_);
        if (!alive_) return;
    }
    if (timers_.empty()) return;
    std::int64_t next = timers_.begin()->second.deadline;
    for (const auto &[id, t] : timers_) next = std::min(next, t.deadline);
    if (armedDeadline_ >= 0 && armedDeadline_ <= next) return;   // ya hay uno antes o a la vez
    armedDeadline_ = next;
    const std::int64_t delay = std::max<std::int64_t>(0, next - nowMs());
    JNIEnv *e = zowiEnv();
    e->CallVoidMethod(host_.get(), mWakeIn_, static_cast<jlong>(delay));
    zowiCheckException(e, "CoreLoop.wakeIn");
}
