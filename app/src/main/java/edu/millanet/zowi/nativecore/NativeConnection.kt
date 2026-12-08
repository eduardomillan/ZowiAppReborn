package edu.millanet.zowi.nativecore

import android.bluetooth.BluetoothAdapter
import android.content.Context
import java.io.File

/**
 * La conexión con el robot de ZowiDesktop (`zowi::ConnectionController`): disponibilidad del
 * transporte, conexión y reconexión, tiempo de espera, situación (Demo, Conectando...), identidad,
 * batería, registro del Zowi y restauración del firmware. **Sin lógica propia**: solo pasa tipos e hilos.
 *
 * Hilos: todo se ejecuta en [core]. Las acciones se encolan (no esperan); las lecturas esperan al
 * hilo del núcleo, así que **no hay que leer desde el hilo principal mientras se sube un firmware**
 * (el núcleo está ocupado). Los avisos ([ConnectionEvents]) llegan por el hilo del núcleo.
 *
 * El bucle (cola y temporizadores) es nativo y el `Handler` de [core] solo lo despierta: así el núcleo
 * puede seguir recibiendo bytes del robot mientras bloquea su hilo en la subida del firmware.
 *
 * El registro del Zowi (dirección, nombre, transporte...) se guarda en el fichero de sesión de Desktop,
 * dentro de [configDir]. Lo escribe el anfitrión con [setRegistration], como el `SessionController`
 * de Desktop.
 */
class NativeConnection(
    private val core: CoreThread,
    platform: ConnectionPlatformHost,
    events: ConnectionEvents,
    configDir: File,
    settings: ConnectionSettings = ConnectionSettings(),
) : AutoCloseable {

    @Volatile private var handle = 0L
    private val runLoop = Runnable { if (handle != 0L) nativeRun(handle) }
    private val runTimers = Runnable { if (handle != 0L) nativeRun(handle) }

    init {
        handle = core.call {
            nativeCreate(this, platform, events, configDir.absolutePath, settings.ints(),
                settings.lowBatteryThreshold, settings.simulateLowBattery)
        }
        check(handle != 0L) { "No se pudo crear la conexión nativa" }
    }

    // --- Despertador del bucle nativo (lo llama el código nativo) ---
    /** Hay tareas en la cola. Desde cualquier hilo. */
    fun jniWakeNow() { core.handler.post(runLoop) }
    /** El siguiente temporizador vence dentro de [delayMs]. Hilo del núcleo. */
    fun jniWakeIn(delayMs: Long) {
        core.handler.removeCallbacks(runTimers)
        core.handler.postDelayed(runTimers, delayMs)
    }

    // --- Arranque ---
    /** Crea el backend Bluetooth, empieza a vigilar la disponibilidad y calcula la situación. */
    fun start() = post { nativeStart(it) }
    fun finishStartup(bluetoothAvailable: Boolean) = post { nativeFinishStartup(it, bluetoothAvailable) }
    fun configureStartup(definedBySystem: Boolean, configValue: Boolean) =
        post { nativeConfigureStartup(it, definedBySystem, configValue) }

    // --- Estado (esperan al hilo del núcleo) ---
    fun state(): ConnectionState = ConnectionState.fromJson(read("{}") { nativeStateJson(it) })
    fun situation(): Situation = Situation.of(read(0) { nativeSituation(it) })
    fun isConnected(): Boolean = read(false) { nativeConnected(it) }
    fun isConnecting(): Boolean = read(false) { nativeConnecting(it) }
    fun deviceName(): String = read("") { nativeDeviceName(it) }
    fun deviceAddress(): String = read("") { nativeDeviceAddress(it) }
    fun appId(): String = read("") { nativeAppId(it) }
    fun battery(): Int = read(-1) { nativeBattery(it) }

    // --- Acciones (se encolan) ---
    fun connectToDevice(address: String) = post { nativeConnectToDevice(it, address) }
    fun connectUsb(port: String = "") = post { nativeConnectUsb(it, port) }
    fun disconnect() = post { nativeDisconnect(it) }
    /** Desconecta y se queda en Standby hasta que se pida conectar otra vez. */
    fun userDisconnect() = post { nativeUserDisconnect(it) }
    fun startScan() = post { nativeStartScan(it) }
    fun stopScan() = post { nativeStopScan(it) }
    fun unpair(address: String) = post { nativeUnpair(it, address) }
    /** [data] son bytes del cable (Latin-1), por ejemplo `zowi::makeCommand(...)`. */
    fun sendData(data: String) = post { nativeSendData(it, data) }
    fun setDeviceName(name: String) = post { nativeSetDeviceName(it, name) }
    fun setDataPollingEnabled(enabled: Boolean) = post { nativeSetDataPolling(it, enabled) }
    fun setTransportPreference(kind: TransportKind) = post { nativeSetTransportPreference(it, kind.ordinal) }
    fun setStartupConnect(on: Boolean) = post { nativeSetStartupConnect(it, on) }
    fun refreshTransports() = post { nativeRefreshTransports(it) }
    fun clearUsbMismatch() = post { nativeClearUsbMismatch(it) }

    // --- Firmware ---
    fun checkRestore(firmwarePath: String): RestoreCheck = RestoreCheck.of(read(2) { nativeCheckRestore(it, firmwarePath) })
    fun startRestore(localHexPath: String, batteryAcknowledged: Boolean = false) =
        post { nativeStartRestore(it, localHexPath, batteryAcknowledged) }
    fun failRestore(result: RestoreResult, detail: String = "") = post { nativeFailRestore(it, result.ordinal, detail) }
    fun confirmRestoreBattery(proceed: Boolean) = post { nativeConfirmRestoreBattery(it, proceed) }

    // --- Registro del Zowi (claves de `zowi::RegistrationStore`) ---
    fun registration(key: String, fallback: String = ""): String = read(fallback) { nativeGetRegistration(it, key, fallback) }
    fun setRegistration(key: String, value: String) = post { nativeSetRegistration(it, key, value) }

    override fun close() {
        core.call {
            val h = handle
            if (h != 0L) {
                handle = 0L
                core.handler.removeCallbacks(runLoop)
                core.handler.removeCallbacks(runTimers)
                nativeDestroy(h)
            }
        }
    }

    private fun post(block: (Long) -> Unit) = core.post { val h = handle; if (h != 0L) block(h) }
    private fun <T> read(fallback: T, block: (Long) -> T): T = core.call { val h = handle; if (h != 0L) block(h) else fallback }

    private external fun nativeCreate(loopHost: NativeConnection, platform: ConnectionPlatformHost, events: ConnectionEvents,
                                      configDir: String, ints: IntArray, lowBattery: Float, simulateLow: Boolean): Long
    private external fun nativeDestroy(h: Long)
    private external fun nativeRun(h: Long)
    private external fun nativeStart(h: Long)
    private external fun nativeFinishStartup(h: Long, bt: Boolean)
    private external fun nativeConfigureStartup(h: Long, bySystem: Boolean, value: Boolean)
    private external fun nativeStateJson(h: Long): String
    private external fun nativeSituation(h: Long): Int
    private external fun nativeConnected(h: Long): Boolean
    private external fun nativeConnecting(h: Long): Boolean
    private external fun nativeDeviceName(h: Long): String
    private external fun nativeDeviceAddress(h: Long): String
    private external fun nativeAppId(h: Long): String
    private external fun nativeBattery(h: Long): Int
    private external fun nativeConnectToDevice(h: Long, address: String)
    private external fun nativeConnectUsb(h: Long, port: String)
    private external fun nativeDisconnect(h: Long)
    private external fun nativeUserDisconnect(h: Long)
    private external fun nativeStartScan(h: Long)
    private external fun nativeStopScan(h: Long)
    private external fun nativeUnpair(h: Long, address: String)
    private external fun nativeSendData(h: Long, data: String)
    private external fun nativeSetDeviceName(h: Long, name: String)
    private external fun nativeSetDataPolling(h: Long, on: Boolean)
    private external fun nativeSetTransportPreference(h: Long, kind: Int)
    private external fun nativeSetStartupConnect(h: Long, on: Boolean)
    private external fun nativeRefreshTransports(h: Long)
    private external fun nativeClearUsbMismatch(h: Long)
    private external fun nativeCheckRestore(h: Long, path: String): Int
    private external fun nativeStartRestore(h: Long, path: String, ack: Boolean)
    private external fun nativeFailRestore(h: Long, code: Int, detail: String)
    private external fun nativeConfirmRestoreBattery(h: Long, proceed: Boolean)
    private external fun nativeGetRegistration(h: Long, key: String, fallback: String): String
    private external fun nativeSetRegistration(h: Long, key: String, value: String)

    companion object {
        // Claves de `zowi::RegistrationStore`.
        const val KEY_ADDRESS = "activeZowiDeviceAddress"
        const val KEY_NAME = "activeZowiName"
        const val KEY_TRANSPORT = "activeZowiTransport"
        const val KEY_APP_ID = "activeZowiAppId"
        const val KEY_TRANSPORT_PREFERENCE = "transport"
        const val KEY_STARTUP_CONNECT = "startupConnect"

        init {
            System.loadLibrary("zowi_jni")
        }
    }
}

/** La plataforma Android: Bluetooth SPP y, por ahora, sin USB (D12). */
class AndroidConnectionPlatform(private val context: Context) : ConnectionPlatformHost() {
    override fun createBluetoothTransport(): Transport = SppTransport(context.applicationContext)
    override fun bluetoothAdapterAvailable(): Boolean = BluetoothAdapter.getDefaultAdapter()?.isEnabled == true
}
