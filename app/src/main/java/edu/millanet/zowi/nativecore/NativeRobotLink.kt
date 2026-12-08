package edu.millanet.zowi.nativecore

/**
 * `zowi::RobotLink` del núcleo de ZowiDesktop: sondeo de identidad, lectura de lo que envía el robot,
 * nombre, programa y batería, y el aviso de batería baja. No lleva lógica propia.
 *
 * Es el módulo de ejemplo de F1.2 (ver `.local/MIGRATION_PLAN.md`): el patrón es el de todos los
 * demás: un `long` opaco, un hilo único ([CoreThread]) y los temporizadores del `Handler` de ese hilo.
 */
class NativeRobotLink(
    private val core: CoreThread,
    transport: Transport,
    listener: LinkListener,
    lowBatteryThreshold: Float = 50f,
) : TimerHost, AutoCloseable {

    private val timers = HashMap<Int, Runnable>()   // solo se toca desde el hilo del núcleo
    private var handle: Long = 0

    init {
        handle = core.call { nativeCreate(this, transport, listener, lowBatteryThreshold) }
    }

    // --- TimerHost (lo llama el núcleo, en su hilo) ---
    override fun schedule(id: Int, delayMs: Int) {
        val r = Runnable {
            timers.remove(id)
            if (handle != 0L) nativeFireTimer(handle, id)
        }
        timers[id] = r
        core.handler.postDelayed(r, delayMs.toLong())
    }

    override fun cancel(id: Int) {
        timers.remove(id)?.let { core.handler.removeCallbacks(it) }
    }

    // --- Eventos del enlace (desde el transporte; se pasan al hilo del núcleo) ---
    fun onConnected(verifyName: String? = null) = post { nativeOnConnected(handle, verifyName) }
    fun onDisconnected() = post { nativeOnDisconnected(handle) }
    fun onData(data: String) = post { nativeOnData(handle, data) }
    fun requestData() = post { nativeRequestData(handle) }
    fun setPollingEnabled(enabled: Boolean) = post { nativeSetPollingEnabled(handle, enabled) }
    fun clearNameAndBattery() = post { nativeClearNameAndBattery(handle) }

    // --- Estado (espera al hilo del núcleo) ---
    fun name(): String = read { nativeName(handle) }
    fun appId(): String = read { nativeAppId(handle) }
    fun battery(): Float = read { nativeBattery(handle) }          // -1 = desconocida
    fun isConnected(): Boolean = read { nativeConnected(handle) }
    fun isBatteryLow(): Boolean = read { nativeIsBatteryLow(handle) }

    override fun close() {
        core.call {
            if (handle != 0L) {
                timers.values.forEach { core.handler.removeCallbacks(it) }
                timers.clear()
                nativeDestroy(handle)
                handle = 0
            }
        }
    }

    private fun post(block: () -> Unit) = core.post { if (handle != 0L) block() }
    private fun <T> read(block: () -> T): T = core.call { check(handle != 0L) { "Enlace cerrado" }; block() }

    private external fun nativeCreate(timerHost: TimerHost, transport: Transport, listener: LinkListener, lowBattery: Float): Long
    private external fun nativeDestroy(handle: Long)
    private external fun nativeFireTimer(handle: Long, id: Int)
    private external fun nativeOnConnected(handle: Long, verifyName: String?)
    private external fun nativeOnDisconnected(handle: Long)
    private external fun nativeOnData(handle: Long, data: String)
    private external fun nativeRequestData(handle: Long)
    private external fun nativeSetPollingEnabled(handle: Long, enabled: Boolean)
    private external fun nativeClearNameAndBattery(handle: Long)
    private external fun nativeName(handle: Long): String
    private external fun nativeAppId(handle: Long): String
    private external fun nativeBattery(handle: Long): Float
    private external fun nativeConnected(handle: Long): Boolean
    private external fun nativeIsBatteryLow(handle: Long): Boolean

    private companion object {
        init {
            System.loadLibrary("zowi_jni")
        }
    }
}
