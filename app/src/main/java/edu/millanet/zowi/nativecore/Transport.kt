package edu.millanet.zowi.nativecore

/** Lo que el núcleo pide al sistema para medir el tiempo: los temporizadores de un solo disparo. */
interface TimerHost {
    /** Llama a `fireTimer(id)` del enlace dentro de [delayMs] milisegundos. Solo desde el hilo del núcleo. */
    fun schedule(id: Int, delayMs: Int)
    fun cancel(id: Int)
}

/**
 * Transporte con el robot: la `zowi::BluetoothApi` del núcleo. Hoy es Bluetooth Classic SPP
 * ([SppTransport]); el USB (decisión D12) será otra implementación.
 *
 * Los métodos los llama el núcleo desde su hilo y no deben bloquear. Los **eventos** (datos recibidos,
 * conexión, dispositivo encontrado...) no vuelven por aquí: quien tiene el transporte los reenvía al
 * enlace (`NativeRobotLink.onData`, `onConnected`...).
 */
interface Transport {
    fun initialize(): Boolean
    fun isAdapterAvailable(): Boolean
    fun startDiscovery()
    fun stopDiscovery()
    fun connect(address: String): Boolean
    fun disconnect()
    fun send(data: String): Boolean
    fun isConnected(): Boolean
    fun lastError(): String
    fun setAutoReconnect(enabled: Boolean, intervalMs: Int)
    fun unpair(address: String)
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
