package edu.millanet.zowi.nativecore

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/** Transporte simulado: guarda las órdenes y deja hacer de robot con los `emit*`. */
private class FakeLink : Transport() {
    val connects = CopyOnWriteArrayList<String>()
    val sent = CopyOnWriteArrayList<String>()
    @Volatile var disconnects = 0
    @Volatile var detached = false
    @Volatile private var up = false

    override fun initialize() = true
    override fun isAdapterAvailable() = true
    override fun startDiscovery() {}
    override fun stopDiscovery() {}
    override fun connect(address: String): Boolean { connects.add(address); return true }
    override fun disconnect() { disconnects++; up = false }
    override fun send(data: String): Boolean { sent.add(data); return true }
    override fun isConnected() = up
    override fun lastError() = ""
    override fun setAutoReconnect(enabled: Boolean, intervalMs: Int) {}
    override fun unpair(address: String) {}
    override fun onDetached() { detached = true }

    // Lo que haría el Bluetooth real, desde su propio hilo.
    fun linkUp() { up = true; emitConnection(true) }
    fun linkDown() { up = false; emitConnection(false) }
    fun robotSays(data: String) = emitData(data)
    fun found(name: String, address: String) = emitDevice(name, address, -50)
}

private class FakePlatform : ConnectionPlatformHost() {
    val transports = CopyOnWriteArrayList<FakeLink>()
    override fun createBluetoothTransport(): Transport = FakeLink().also { transports.add(it) }
    override fun bluetoothAdapterAvailable() = true
    val current get() = transports.last()
}

/**
 * `zowi::ConnectionController` de ZowiDesktop por JNI, con plataforma y transporte simulados: bucle
 * nativo, eventos desde otros hilos, registro en el fichero de sesión, tiempo de espera y cierre.
 * No sustituye a la prueba con el robot real (criterio de salida de F1.5).
 */
@RunWith(AndroidJUnit4::class)
class NativeConnectionTest {
    private val addr = "B4:9D:0B:32:41:0E"
    private lateinit var core: CoreThread
    private lateinit var platform: FakePlatform
    private lateinit var dir: File
    private val events = CopyOnWriteArrayList<String>()
    private val eventThreads = CopyOnWriteArrayList<String>()
    private var conn: NativeConnection? = null

    private val listener = object : ConnectionEvents() {
        override fun onConnectedChanged(connected: Boolean) = note("connected:$connected")
        override fun onDeviceDiscovered(name: String, address: String) = note("found:$name@$address")
        override fun onDeviceChanged() = note("device")
        override fun onAppIdChanged() = note("appId")
        override fun onLowBattery(level: Int) = note("low:$level")
        override fun onSituationChanged() = note("situation")
        override fun onError(code: ConnectionError, detail: String) = note("error:$code:$detail")
        override fun onLog(level: LogLevel, text: String) { /* en el test no interesa */ }
        private fun note(e: String) { events.add(e); eventThreads.add(Thread.currentThread().name) }
    }

    @Before
    fun setUp() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        dir = File(ctx.cacheDir, "conn-test-${System.nanoTime()}").apply { mkdirs() }
        core = CoreThread("zowi-core-test")
        platform = FakePlatform()
    }

    @After
    fun tearDown() {
        conn?.close()
        core.close()
        dir.deleteRecursively()
    }

    private fun open(settings: ConnectionSettings = ConnectionSettings()): NativeConnection =
        NativeConnection(core, platform, listener, dir, settings).also { conn = it }

    /** Las acciones se encolan; una lectura espera a que el hilo del núcleo las haya ejecutado. */
    private fun NativeConnection.sync() { state() }

    private fun waitFor(what: String, timeoutMs: Long = 3000, cond: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMs
        while (!cond()) {
            if (System.currentTimeMillis() > end) throw AssertionError("No llegó: $what. Eventos: $events")
            Thread.sleep(20)
        }
    }

    @Test
    fun withoutARegisteredZowiTheSituationIsUnregistered() {
        val c = open()
        c.start()
        c.finishStartup(true)
        val s = c.state()
        assertEquals(Situation.Unregistered, s.situation)
        assertTrue(s.bluetoothAvailable)
        assertEquals(1, platform.transports.size)
    }

    @Test
    fun connectIdentifyAndRegisterOverBluetooth() {
        val c = open()
        c.setRegistration(NativeConnection.KEY_ADDRESS, addr)
        c.setRegistration(NativeConnection.KEY_NAME, "Zowi")
        c.start()
        c.finishStartup(true)
        c.sync()
        c.connectToDevice(addr)
        waitFor("intento de conexión") { platform.current.connects.contains(addr) }
        assertTrue(c.isConnecting())

        thread(name = "bt-reader") { platform.current.linkUp() }   // como el hilo del socket
        waitFor("conectado") { events.contains("connected:true") }
        waitFor("consultas de identidad") { platform.current.sent.size >= 3 }

        thread(name = "bt-reader") { platform.current.robotSays("&&E Rebecowi%%&&I ZOWI_v2%%&&B 30.0%%") }
        waitFor("nombre") { c.deviceName() == "Rebecowi" }
        val s = c.state()
        assertEquals(Situation.Connected, s.situation)
        assertEquals("ZOWI_v2", s.appId)
        assertEquals(30, s.battery)
        assertTrue(s.batteryLow)
        assertTrue(events.contains("low:30"))
        // Lo que guarda el núcleo en la sesión: el programa y el transporte del Zowi registrado.
        assertEquals("ZOWI_v2", c.registration(NativeConnection.KEY_APP_ID))
        assertEquals("bt", c.registration(NativeConnection.KEY_TRANSPORT))
        assertTrue("el fichero de sesión vive en configDir", dir.listFiles()!!.isNotEmpty())
        // Los avisos llegan por el hilo del núcleo, nunca por el del Bluetooth.
        assertEquals(listOf("zowi-core-test"), eventThreads.distinct())
    }

    @Test
    fun aConnectAttemptThatNeverLandsFallsBackToDemo() {
        val c = open(ConnectionSettings(connectTimeoutMs = 300))
        c.setRegistration(NativeConnection.KEY_ADDRESS, addr)
        c.start()
        c.finishStartup(true)
        c.sync()
        c.connectToDevice(addr)
        waitFor("Demo tras el tiempo de espera") { c.situation() == Situation.Demo && !c.isConnecting() }
        assertTrue("cancela el intento Bluetooth", platform.current.disconnects >= 1)
    }

    @Test
    fun discoveredDevicesReachTheListener() {
        val c = open()
        c.start()
        c.sync()
        c.startScan()
        waitFor("búsqueda") { c.state().scanning }
        thread { platform.current.found("Zowi", addr) }
        waitFor("dispositivo") { events.contains("found:Zowi@$addr") }
    }

    @Test
    fun fiftyConnectDisconnectCyclesFromAnotherThread() {
        val c = open()
        c.setRegistration(NativeConnection.KEY_ADDRESS, addr)
        c.start()
        c.finishStartup(true)
        c.sync()
        c.connectToDevice(addr)
        waitFor("intento") { platform.current.connects.isNotEmpty() }
        val t = platform.current
        thread(name = "bt-reader") {
            repeat(50) {
                t.linkUp()
                t.robotSays("&&B 90.0%%")
                t.linkDown()
            }
        }.join()
        waitFor("50 desconexiones") { events.count { it == "connected:false" } == 50 }
        assertEquals(50, events.count { it == "connected:true" })
        assertFalse(c.isConnected())
    }

    @Test
    fun eventsAfterCloseAreDroppedAndTheTransportIsReleased() {
        val c = open()
        c.start()
        c.sync()
        val t = platform.current
        c.close()
        assertTrue("el núcleo suelta su transporte", t.detached)
        t.linkUp()
        t.robotSays("&&E Zowi%%")   // no debe caerse ni llegar a nadie
        Thread.sleep(200)
        assertFalse(events.contains("connected:true"))
        c.close()   // dos veces no pasa nada
    }

    @Test
    fun restoreNeedsAConnection() {
        val c = open()
        c.start()
        assertEquals(RestoreCheck.EmptyPath, c.checkRestore(""))
        assertEquals(RestoreCheck.NotConnected, c.checkRestore("/x/ZOWI_BASE_v2.hex"))
    }
}
