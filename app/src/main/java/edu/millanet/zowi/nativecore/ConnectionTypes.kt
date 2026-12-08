package edu.millanet.zowi.nativecore

import org.json.JSONObject

/** `zowi::Situation`. Los valores numéricos son los del núcleo: no cambiarlos. */
enum class Situation { Demo, Unregistered, Connecting, Connected, Disconnected, TransportLost, Standby;
    companion object {
        fun of(code: Int) = values().getOrElse(code) { Demo }
        fun of(name: String) = values().firstOrNull { it.name == name } ?: Demo
    }
}

/** `zowi::TransportKind`: Auto = 0, Bluetooth = 1, Usb = 2. */
enum class TransportKind { Auto, Bluetooth, Usb;
    companion object {
        fun of(name: String) = when (name) { "bluetooth" -> Bluetooth; "usb" -> Usb; else -> Auto }
    }
}

/** `zowi::ConnectionError`. */
enum class ConnectionError { NoUsbRobot, UsbOpenFailed, Backend;
    companion object { fun of(code: Int) = values().getOrElse(code) { Backend } }
}

/** `zowi::RestoreResult`. */
enum class RestoreResult { Success, Failed, EmptyPath, TempFileFailed, ResourceOpenFailed;
    companion object { fun of(code: Int) = values().getOrElse(code) { Failed } }
}

/** `zowi::RestoreCheck`. */
enum class RestoreCheck { Ok, AlreadyRunning, EmptyPath, NotConnected, NoTarget;
    companion object { fun of(code: Int) = values().getOrElse(code) { EmptyPath } }
}

/** `zowi::LogLevel`. */
enum class LogLevel { Debug, Info, Warning;
    companion object { fun of(code: Int) = values().getOrElse(code) { Info } }
}

/**
 * `zowi::ConnectionConfig`. Los valores por defecto son los de Desktop. Cuando se decidan las capas de
 * configuración (D14) saldrán de ahí; hoy los fija quien crea la conexión.
 */
data class ConnectionSettings(
    val usbBaud: Int = 9600,
    val usbBootloaderBaud: Int = 115200,
    val connectTimeoutMs: Int = 10000,
    val lowBatteryThreshold: Float = 50f,
    val simulateLowBattery: Boolean = false,
    val pollIntervalMs: Int = 2500,
    val probeTimeoutMs: Int = 6000,
    val serialBootDelayMs: Int = 5000,
) {
    internal fun ints() = intArrayOf(usbBaud, usbBootloaderBaud, connectTimeoutMs, pollIntervalMs, probeTimeoutMs, serialBootDelayMs)
}

/** `zowi::ConnectionState`: lo que muestra la interfaz. Se lee de `stateJson()` del núcleo. */
data class ConnectionState(
    val situation: Situation = Situation.Demo,
    val connected: Boolean = false,
    val connecting: Boolean = false,
    val scanning: Boolean = false,
    val deviceName: String = "",
    val deviceAddress: String = "",
    val appId: String = "",
    val battery: Int = -1,
    val batteryLow: Boolean = false,
    val lowBatteryThreshold: Int = 50,
    val transportPreference: TransportKind = TransportKind.Auto,
    val activeTransport: TransportKind = TransportKind.Bluetooth,
    val bluetoothAvailable: Boolean = false,
    val usbAvailable: Boolean = false,
    val usbZowiConfirmed: Boolean = false,
    val usbMismatch: Boolean = false,
    val usbMismatchName: String = "",
    val restoring: Boolean = false,
    val awaitingBatteryConfirm: Boolean = false,
    val startupConnect: Boolean = false,
    val startupConnectLocked: Boolean = false,
) {
    companion object {
        fun fromJson(json: String): ConnectionState {
            val j = runCatching { JSONObject(json) }.getOrElse { return ConnectionState() }
            return ConnectionState(
                situation = Situation.of(j.optString("situation")),
                connected = j.optBoolean("connected"),
                connecting = j.optBoolean("connecting"),
                scanning = j.optBoolean("scanning"),
                deviceName = j.optString("deviceName"),
                deviceAddress = j.optString("deviceAddress"),
                appId = j.optString("appId"),
                battery = j.optInt("battery", -1),
                batteryLow = j.optBoolean("batteryLow"),
                lowBatteryThreshold = j.optInt("lowBatteryThreshold", 50),
                transportPreference = TransportKind.of(j.optString("transportPreference")),
                activeTransport = TransportKind.of(j.optString("activeTransport", "bluetooth")),
                bluetoothAvailable = j.optBoolean("bluetoothAvailable"),
                usbAvailable = j.optBoolean("usbAvailable"),
                usbZowiConfirmed = j.optBoolean("usbZowiConfirmed"),
                usbMismatch = j.optBoolean("usbMismatch"),
                usbMismatchName = j.optString("usbMismatchName"),
                restoring = j.optBoolean("restoring"),
                awaitingBatteryConfirm = j.optBoolean("awaitingBatteryConfirm"),
                startupConnect = j.optBoolean("startupConnect"),
                startupConnectLocked = j.optBoolean("startupConnectLocked"),
            )
        }
    }
}

/**
 * Avisos de la conexión (`zowi::ConnectionListener`). Llegan **por el hilo del núcleo**: para tocar la
 * interfaz hay que pasarlos al hilo principal. Todos tienen cuerpo vacío; se sobrescribe lo que interese.
 */
open class ConnectionEvents {
    open fun onConnectedChanged(connected: Boolean) {}
    open fun onConnectingChanged() {}
    open fun onScanningChanged() {}
    open fun onScanFinished() {}
    open fun onDeviceDiscovered(name: String, address: String) {}
    open fun onDeviceChanged() {}
    open fun onAppIdChanged() {}
    open fun onBatteryChanged() {}
    open fun onLowBattery(level: Int) {}
    open fun onDataReceived(data: String) {}
    open fun onSoftwareAck() {}
    open fun onFinalAck() {}
    open fun onError(code: ConnectionError, detail: String) {}
    open fun onUsbIdentityMismatch() {}
    open fun onUsbMismatchChanged() {}
    open fun onUnpairFinished(success: Boolean, message: String) {}
    open fun onTransportPreferenceChanged() {}
    open fun onActiveTransportChanged() {}
    open fun onTransportsChanged() {}
    open fun onBothTransportsAvailable() {}
    open fun onSituationChanged() {}
    open fun onStartupConnectChanged() {}
    open fun onRestoringChanged() {}
    open fun onAwaitingBatteryConfirmChanged() {}
    open fun onRestoreStarted() {}
    open fun onRestoreProgress(percent: Int, written: Int, total: Int) {}
    open fun onRestoreBatteryLow(level: Float) {}
    open fun onRestoreFinished(success: Boolean, result: RestoreResult, detail: String) {}
    open fun onLog(level: LogLevel, text: String) {}

    // Puertas de entrada desde JNI (no llamarlas desde Kotlin): pasan los enteros del núcleo a sus enums.
    // Son públicas y finales porque JNI no encuentra de forma fiable métodos privados de una superclase.
    fun jniOnError(code: Int, detail: String) = onError(ConnectionError.of(code), detail)
    fun jniOnRestoreFinished(success: Boolean, result: Int, detail: String) =
        onRestoreFinished(success, RestoreResult.of(result), detail)
    fun jniOnLog(level: Int, text: String) = onLog(LogLevel.of(level), text)
}

/**
 * Servicios de la plataforma (`zowi::ConnectionPlatform`), salvo `post()` y `pumpEvents()`, que resuelve
 * el bucle nativo. Lo llama el núcleo desde su hilo. Sin USB todavía (D12): las funciones de puerto serie
 * dicen «no hay».
 */
abstract class ConnectionPlatformHost {
    /** Un transporte Bluetooth nuevo: el núcleo lo usa hasta que lo suelta (`Transport.onDetached`). */
    abstract fun createBluetoothTransport(): Transport
    /** Hay un adaptador Bluetooth utilizable ahora. Debe ser rápido. */
    abstract fun bluetoothAdapterAvailable(): Boolean

    open fun hasSerial(): Boolean = false
    open fun createSerialTransport(baud: Int, bootDelayMs: Int): Transport? = null
    open fun createProbeTransport(baud: Int): Transport? = null
    open fun listSerialPorts(): Array<String> = emptyArray()
    open fun setBootloaderLink(transport: Transport, baud: Int) {}
    open fun setRunningBaud(transport: Transport, baud: Int) {}
    open fun pulseReset(transport: Transport) {}
}
