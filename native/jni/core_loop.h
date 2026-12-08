// Bucle de eventos nativo del hilo del núcleo: cola de tareas + temporizadores.
//
// Por qué no basta con el Handler de Android: durante la subida de firmware el núcleo bloquea su hilo
// y llama a ConnectionPlatform::pumpEvents() esperando que se sigan procesando los bytes del robot.
// Un Looper de Android no se puede vaciar desde dentro de un mensaje, así que la cola y los
// temporizadores viven aquí, en C++, y el Handler solo sirve de despertador:
//   - post() (desde cualquier hilo) encola y pide `jniWakeNow()` al anfitrión Kotlin;
//   - schedule() (hilo del núcleo) pide `jniWakeIn(ms)` para el siguiente vencimiento;
//   - el anfitrión llama a run() en el hilo del núcleo; pumpEvents() llama a run() directamente.
#pragma once

#include <jni.h>

#include <atomic>
#include <cstdint>
#include <deque>
#include <functional>
#include <map>
#include <mutex>

#include <zowi/scheduler.h>

#include "jni_util.h"

class CoreLoop : public zowi::Scheduler {
public:
    // `host`: objeto Kotlin con jniWakeNow() y jniWakeIn(long).
    CoreLoop(JNIEnv *e, jobject host);
    ~CoreLoop() override;

    std::int64_t nowMs() const override;
    TimerId schedule(int delayMs, Callback cb) override;
    void cancel(TimerId id) override;

    // Desde cualquier hilo.
    void post(std::function<void()> task);
    // Hilo del núcleo: ejecuta las tareas encoladas y los temporizadores vencidos, y reprograma el
    // despertador. Es reentrante (pumpEvents lo llama desde dentro de una tarea).
    void run();
    // Deja de llamar al anfitrión (antes de destruir el objeto).
    void shutdown();

private:
    struct Timer { std::int64_t deadline; Callback cb; };
    void armTimerWake();

    GlobalRef host_;
    jmethodID mWakeNow_ = nullptr;
    jmethodID mWakeIn_ = nullptr;

    std::mutex mutex_;                       // protege tasks_ y alive_
    std::deque<std::function<void()>> tasks_;
    bool alive_ = true;
    std::atomic<bool> wakePending_{false};

    std::map<TimerId, Timer> timers_;        // solo hilo del núcleo
    TimerId next_ = 0;
    std::int64_t armedDeadline_ = -1;
};
