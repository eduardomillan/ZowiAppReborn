package edu.millanet.zowi.nativecore

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Transporte simulado: guarda lo que el núcleo envía. */
private class FakeTransport : Transport() {
    val sent = CopyOnWriteArrayList<String>()
    @Volatile var connected = false
    override fun initialize() = true
    override fun isAdapterAvailable() = true
    override fun startDiscovery() {}
    override fun stopDiscovery() {}
    override fun connect(address: String): Boolean { connected = true; return true }
    override fun disconnect() { connected = false }
    override fun send(data: String): Boolean { sent.add(data); return true }
    override fun isConnected() = connected
    override fun lastError() = ""
    override fun setAutoReconnect(enabled: Boolean, intervalMs: Int) {}
    override fun unpair(address: String) {}
}

/**
 * RobotLink de ZowiDesktop por JNI, con transporte simulado: comprueba el patrón de F1.2
 * (hilo único, Scheduler por Handler, callbacks a Kotlin) sin necesitar un robot.
 */
@RunWith(AndroidJUnit4::class)
class NativeRobotLinkTest {
    private lateinit var core: CoreThread
    private lateinit var transport: FakeTransport
    private val events = CopyOnWriteArrayList<String>()
    private val coreThreadNames = CopyOnWriteArrayList<String>()
    private lateinit var link: NativeRobotLink

    @Before
    fun setUp() {
        core = CoreThread("zowi-core-test")
        transport = FakeTransport()
        link = NativeRobotLink(core, transport, object : LinkListener {
            override fun onNameChanged() { events.add("name"); coreThreadNames.add(Thread.currentThread().name) }
            override fun onAppIdChanged() { events.add("appId") }
            override fun onBatteryChanged() { events.add("battery") }
            override fun onLowBattery(level: Int) { events.add("low:$level") }
            override fun onSoftwareAck() { events.add("ack") }
        })
    }

    @After
    fun tearDown() {
        link.close()
        core.close()
    }

    /** Espera a que el hilo del núcleo termine lo encolado. */
    private fun drain() = core.call { }

    @Test
    fun connectingAsksForNameProgramAndBattery() {
        link.onConnected()
        drain()
        assertEquals(3, transport.sent.size)
        assertTrue(link.isConnected())
    }

    @Test
    fun parsesWhatTheRobotSendsAndCallsBack() {
        link.onConnected()
        link.onData("&&E Rebecowi%%&&I ZOWI_v2%%&&B 30.0%%")
        drain()
        assertEquals("Rebecowi", link.name())
        assertEquals("ZOWI_v2", link.appId())
        assertEquals(30f, link.battery(), 0.01f)
        assertTrue(link.isBatteryLow())
        assertTrue(events.containsAll(listOf("name", "appId", "battery", "low:30")))
        assertEquals(listOf("zowi-core-test"), coreThreadNames.distinct())   // los avisos llegan por el hilo del núcleo
    }

    @Test
    fun frameSplitAcrossReadsIsReassembled() {
        link.onConnected()
        link.onData("&&E Zo")
        link.onData("wi%%")
        drain()
        assertEquals("Zowi", link.name())
    }

    @Test
    fun softwareAckIsReported() {
        link.onConnected()
        link.onData("&&A%%")
        drain()
        assertTrue(events.contains("ack"))
    }

    @Test
    fun pollTimerRunsOnTheHandlerAndStopsOnDisconnect() {
        link.onConnected()
        drain()
        val firstBatch = transport.sent.size
        // el sondeo es de 1200 ms
        val deadline = System.currentTimeMillis() + 4000
        while (transport.sent.size == firstBatch && System.currentTimeMillis() < deadline) Thread.sleep(50)
        assertTrue("el sondeo debe repetir las consultas", transport.sent.size > firstBatch)

        link.onDisconnected()
        drain()
        val afterDisconnect = transport.sent.size
        Thread.sleep(1800)
        assertEquals("tras desconectar no debe haber más envíos", afterDisconnect, transport.sent.size)
        assertFalse(link.isConnected())
        assertEquals("", link.name())
        assertEquals(-1f, link.battery(), 0.01f)
    }

    @Test
    fun closeTwiceAndUseAfterCloseAreSafe() {
        link.close()
        link.close()
        link.onData("&&B 10.0%%")   // se ignora, no debe caerse
        val latch = CountDownLatch(1)
        core.post { latch.countDown() }
        assertTrue(latch.await(2, TimeUnit.SECONDS))
    }
}
