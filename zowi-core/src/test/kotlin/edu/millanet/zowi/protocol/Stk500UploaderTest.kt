package edu.millanet.zowi.protocol

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.io.InputStream
import java.io.PipedInputStream
import java.io.PipedOutputStream

/** Bootloader Optiboot simulado: responde al protocolo STK500v1 y guarda lo que se programa. */
private class FakeOptiboot(
    private val ignoreSyncs: Int = 0,
    private val neverAnswer: Boolean = false,
    private val failProgPage: Boolean = false
) {
    private val fromApp = PipedInputStream(1 shl 16)
    private val toBootloader = PipedOutputStream(fromApp)
    private val fromBootloader = PipedOutputStream()
    private val toApp = PipedInputStream(fromBootloader, 1 shl 16)

    val flash = HashMap<Int, Byte>()
    @Volatile var leftProgramMode = false
    @Volatile var enteredProgramMode = false
    private var pageWrites = 0
    private var syncsSeen = 0

    /** Lo que el bootloader recibe de la app. */
    val appOutput = toBootloader
    /** Lo que la app lee del bootloader. */
    val appInput: InputStream = toApp

    private val thread = Thread {
        try {
            run()
        } catch (e: Exception) {
            // el test terminó y cerró los flujos
        }
    }.apply { isDaemon = true; start() }

    private fun read(): Int = fromApp.read()

    private fun expectEop() {
        val eop = read()
        if (eop != 0x20) throw IllegalStateException("EOP esperado, llegó $eop")
    }

    private fun reply() {
        fromBootloader.write(byteArrayOf(0x14, 0x10))
        fromBootloader.flush()
    }

    private var address = 0

    private fun run() {
        while (true) {
            val cmd = read()
            if (cmd < 0) return
            when (cmd) {
                0x30 -> { // GET_SYNC
                    expectEop()
                    syncsSeen++
                    if (!neverAnswer && syncsSeen > ignoreSyncs) reply()
                }
                0x50 -> { expectEop(); enteredProgramMode = true; reply() }
                0x55 -> {
                    val lo = read(); val hi = read(); expectEop()
                    address = ((hi shl 8) or lo) * 2
                    reply()
                }
                0x64 -> {
                    val size = (read() shl 8) or read()
                    val memType = read()
                    val data = ByteArray(size) { read().toByte() }
                    expectEop()
                    assertEquals('F'.code, memType)
                    if (failProgPage) {
                        fromBootloader.write(byteArrayOf(0x14, 0x11)) // INSYNC + FAILED
                        fromBootloader.flush()
                    } else {
                        data.forEachIndexed { i, b -> flash[address + i] = b }
                        pageWrites++
                        reply()
                    }
                }
                0x51 -> { expectEop(); leftProgramMode = true; reply() }
                else -> throw IllegalStateException("Comando inesperado 0x${cmd.toString(16)}")
            }
        }
    }
}

class Stk500UploaderTest {

    private val fastTimeouts = Stk500Uploader.Timeouts(
        syncMs = 150, syncRetryDelayMs = 5, commandMs = 300, pageMs = 600
    )

    private fun assets(name: String): ByteArray {
        val file = File("../app/src/main/assets/$name")
        assertTrue("no existe ${file.absolutePath}", file.exists())
        return file.readBytes()
    }

    private fun expectedFlash(hex: ByteArray): Map<Int, Byte> {
        val map = HashMap<Int, Byte>()
        for (chunk in IntelHex.pages(hex)) {
            chunk.data.forEachIndexed { i, b -> map[chunk.address + i] = b }
        }
        return map
    }

    private fun upload(boot: FakeOptiboot, hex: ByteArray, progress: (Int) -> Unit = {}) {
        Stk500Uploader(boot.appInput, boot.appOutput, fastTimeouts).upload(hex, progress)
    }

    private val tinyHex = (
        ":10000000000102030405060708090A0B0C0D0E0F78\n" +
        ":0400100010111213A6\n" +
        ":00000001FF\n"
    ).toByteArray()

    @Test
    fun programsTheExactBytesOfAHexFile() {
        val boot = FakeOptiboot()
        upload(boot, tinyHex)
        assertEquals(20, boot.flash.size)
        for (i in 0 until 20) assertEquals(i.toByte(), boot.flash[i])
        assertTrue(boot.enteredProgramMode)
        assertTrue(boot.leftProgramMode)
    }

    @Test
    fun programsTheRealFirmwareFilesFromTheApp() {
        for (name in listOf("ZOWI_BASE_v2.hex", "ZOWI_Alarm_v2.hex", "ZOWI_Adivinawi_v2.hex")) {
            val hex = assets(name)
            val boot = FakeOptiboot()
            upload(boot, hex)
            assertEquals(name, expectedFlash(hex), boot.flash)
            assertTrue(name, boot.flash.size > 20000)
            assertTrue(name, boot.leftProgramMode)
        }
    }

    @Test
    fun reportsProgressUpToOneHundred() {
        val boot = FakeOptiboot()
        val seen = ArrayList<Int>()
        upload(boot, assets("ZOWI_Alarm_v2.hex")) { seen.add(it) }
        assertEquals(0, seen.first())
        assertEquals(100, seen.last())
        assertEquals(seen.sorted(), seen)
    }

    @Test
    fun retriesSyncWhileTheBootloaderIsStillStarting() {
        val boot = FakeOptiboot(ignoreSyncs = 3)
        upload(boot, tinyHex)
        assertTrue(boot.leftProgramMode)
    }

    @Test
    fun failsWhenThereIsNoBootloader() {
        val boot = FakeOptiboot(neverAnswer = true)
        try {
            upload(boot, tinyHex)
            fail("debía fallar")
        } catch (e: Stk500Exception) {
            assertTrue(e.message!!.contains("sincronizar"))
        }
        assertFalse(boot.enteredProgramMode)
    }

    @Test
    fun failsWhenAPageIsRejected() {
        val boot = FakeOptiboot(failProgPage = true)
        try {
            upload(boot, tinyHex)
            fail("debía fallar")
        } catch (e: Stk500Exception) {
            assertTrue(e.message!!, e.message!!.contains("programar"))
        }
    }

    @Test
    fun rejectsAHexFileWithABadChecksum() {
        val bad = ":10000000000102030405060708090A0B0C0D0E0F79\n:00000001FF\n".toByteArray()
        val boot = FakeOptiboot()
        try {
            upload(boot, bad)
            fail("debía fallar")
        } catch (e: IntelHex.FormatException) {
            assertTrue(e.message!!.contains("Checksum"))
        }
        assertFalse(boot.enteredProgramMode)
    }

    @Test
    fun hexPagesAre128BytesAndKeepRealAddresses() {
        val pages = IntelHex.pages(assets("ZOWI_BASE_v2.hex"))
        assertTrue(pages.all { it.data.size in 1..128 })
        assertEquals(0, pages.first().address)
        for (p in pages) assertArrayEquals(p.data, p.data.copyOf())
    }

    @Test
    fun gapsInTheHexAreNotFilled() {
        val withGap = (
            ":0400000001020304F2\n" +
            ":0400100005060708D2\n" +
            ":00000001FF\n"
        ).toByteArray()
        val pages = IntelHex.pages(withGap)
        assertEquals(2, pages.size)
        assertEquals(0, pages[0].address)
        assertEquals(0x10, pages[1].address)
    }
}
