package edu.millanet.zowi.nativecore

/** Lo que el núcleo pide al sistema para medir el tiempo: los temporizadores de un solo disparo. */
interface TimerHost {
    /** Llama a `fireTimer(id)` del enlace dentro de [delayMs] milisegundos. Solo desde el hilo del núcleo. */
    fun schedule(id: Int, delayMs: Int)
    fun cancel(id: Int)
}

/** Avisos de un transporte para quien lo use sin el núcleo (por ejemplo, el dueño de un [NativeRobotLink]). */
interface TransportObserver {
    fun onDeviceFound(name: String, address: String, rssi: Int) {}
    fun onScanFinished() {}
    fun onData(data: String) {}
    fun onConnectionChanged(connected: Boolean) {}
    fun onError(message: String) {}
    fun onUnpairFinished(success: Boolean, message: String) {}
}

/**
 * Transporte con el robot: la `zowi::BluetoothApi` del núcleo. Hoy es Bluetooth Classic SPP
 * ([SppTransport]); el USB (decisión D12) será otra subclase.
 *
 * - **Órdenes** (`connect`, `send`...): las llama el núcleo desde su hilo; no deben bloquear.
 * - **Eventos**: la subclase llama a los `emit*` desde el hilo que sea. Si el transporte pertenece a un
 *   [NativeConnection], el núcleo lo ha enganchado (`attachPeer`) y el evento le llega por su bucle;
 *   además se avisa a [observer], si hay.
 * - `send` recibe y `emitData` entrega los bytes del cable como texto Latin-1 (un carácter por byte).
 */
abstract class Transport {
    @Volatile var observer: TransportObserver? = null

    abstract fun initialize(): Boolean
    abstract fun isAdapterAvailable(): Boolean
    abstract fun startDiscovery()
    abstract fun stopDiscovery()
    abstract fun connect(address: String): Boolean
    abstract fun disconnect()
    abstract fun send(data: String): Boolean
    abstract fun isConnected(): Boolean
    abstract fun lastError(): String
    abstract fun setAutoReconnect(enabled: Boolean, intervalMs: Int)
    abstract fun unpair(address: String)

    /** El núcleo deja de usar este transporte (se destruyó su backend): soltar recursos. */
    protected open fun onDetached() {}

    // --- Eventos (desde cualquier hilo) ---
    protected fun emitData(data: String) {
        observer?.onData(data)
        withPeer { nativeEmitData(it, data) }
    }
    protected fun emitConnection(connected: Boolean) {
        observer?.onConnectionChanged(connected)
        withPeer { nativeEmitConnection(it, connected) }
    }
    protected fun emitDevice(name: String, address: String, rssi: Int) {
        observer?.onDeviceFound(name, address, rssi)
        withPeer { nativeEmitDevice(it, name, address, rssi) }
    }
    protected fun emitError(message: String) {
        observer?.onError(message)
        withPeer { nativeEmitError(it, message) }
    }
    protected fun emitUnpair(success: Boolean, message: String) {
        observer?.onUnpairFinished(success, message)
        withPeer { nativeEmitUnpair(it, success, message) }
    }
    protected fun emitScanFinished() {
        observer?.onScanFinished()
        withPeer { nativeEmitScanFinished(it) }
    }

    // --- Enganche con el núcleo (lo llama el código nativo, en el hilo del núcleo; no llamar desde
    // Kotlin). Públicas y finales porque JNI no encuentra de forma fiable métodos privados de una
    // superclase. ---
    private val peerLock = Any()
    private var peer = 0L

    fun jniAttachPeer(handle: Long) = synchronized(peerLock) {
        if (peer != 0L) nativeReleasePeer(peer)
        peer = handle
    }

    fun jniDetachPeer() {
        val had = synchronized(peerLock) {
            val h = peer
            peer = 0L
            if (h != 0L) nativeReleasePeer(h)
            h != 0L
        }
        if (had) onDetached()
    }

    private inline fun withPeer(block: (Long) -> Unit) = synchronized(peerLock) {
        if (peer != 0L) block(peer)
    }

    private companion object {
        init {
            System.loadLibrary("zowi_jni")
        }

        @JvmStatic external fun nativeReleasePeer(peer: Long)
        @JvmStatic external fun nativeEmitData(peer: Long, data: String)
        @JvmStatic external fun nativeEmitConnection(peer: Long, connected: Boolean)
        @JvmStatic external fun nativeEmitDevice(peer: Long, name: String, address: String, rssi: Int)
        @JvmStatic external fun nativeEmitError(peer: Long, message: String)
        @JvmStatic external fun nativeEmitUnpair(peer: Long, success: Boolean, message: String)
        @JvmStatic external fun nativeEmitScanFinished(peer: Long)
    }
}

/** Avisos del enlace con el robot (`zowi::RobotLink::Callbacks`). Llegan por el hilo del núcleo. */
interface LinkListener {
    fun onNameChanged() {}
    fun onAppIdChanged() {}
    fun onBatteryChanged() {}
    fun onLowBattery(level: Int) {}
    fun onSoftwareAck() {}
    fun onFinalAck() {}
    fun onIdentityChecked(match: Boolean) {}
}
