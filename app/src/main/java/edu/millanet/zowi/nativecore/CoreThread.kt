package edu.millanet.zowi.nativecore

import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Log
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicReference

/**
 * El único hilo donde vive el núcleo C++.
 *
 * El núcleo de ZowiDesktop no es multihilo, así que **todas** las llamadas a él pasan por aquí:
 * [post] las encola y [call] espera el resultado. Los eventos del núcleo (callbacks) llegan por este
 * mismo hilo; quien quiera tocar la interfaz debe pasarlos al hilo principal. Los temporizadores
 * (`Scheduler`) son `postDelayed` de este mismo `Handler`.
 */
class CoreThread(name: String = "zowi-core") : AutoCloseable {
    private val thread = HandlerThread(name).apply { start() }
    val handler: Handler = Handler(thread.looper)

    fun isCoreThread(): Boolean = Looper.myLooper() == thread.looper

    fun requireCoreThread() = check(isCoreThread()) { "Hay que llamar al núcleo desde el hilo ${thread.name}" }

    /** Ejecuta [block] en el hilo del núcleo, sin esperar. Una excepción se registra y no mata el hilo. */
    fun post(block: () -> Unit) {
        handler.post {
            try {
                block()
            } catch (t: Throwable) {
                Log.e(TAG, "Fallo en el hilo del núcleo", t)
            }
        }
    }

    /** Ejecuta [block] en el hilo del núcleo y devuelve su resultado (o relanza su excepción). */
    fun <T> call(block: () -> T): T {
        if (isCoreThread()) return block()
        val result = AtomicReference<Result<T>>()
        val done = CountDownLatch(1)
        handler.post {
            result.set(runCatching(block))
            done.countDown()
        }
        done.await()
        return result.get().getOrThrow()
    }

    override fun close() {
        thread.quitSafely()
    }

    private companion object {
        const val TAG = "CoreThread"
    }
}
