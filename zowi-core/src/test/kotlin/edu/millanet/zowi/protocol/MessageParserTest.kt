package edu.millanet.zowi.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Casos copiados de `test_message_parser.cpp` de ZowiDesktop (src/core/tests), para vigilar que
 * la app y Desktop interpretan igual lo que dice el robot.
 */
class MessageParserTest {

    private fun msg(cmd: Char, value: String, hasValue: Boolean, legacy: Boolean) =
        RobotMessage(cmd, value, hasValue, legacy)

    // ── parseRobotToken ─────────────────────────────────────────────

    @Test
    fun tokenPrefixedName() {
        assertEquals(msg('E', "Zowi", true, false), MessageParser.parseRobotToken("&&E Zowi"))
    }

    @Test
    fun tokenBareAck() {
        assertEquals(msg('A', "", false, false), MessageParser.parseRobotToken("&&A"))
    }

    @Test
    fun tokenEmptyValueSlot() {
        assertEquals(msg('I', "", true, false), MessageParser.parseRobotToken("&&I "))
    }

    @Test
    fun tokenLegacyName() {
        assertEquals(msg('N', "Rebecowi", true, true), MessageParser.parseRobotToken("N Rebecowi"))
    }

    @Test
    fun tokenLegacyWithCarriageReturn() {
        assertEquals(msg('B', "85.0", true, true), MessageParser.parseRobotToken("B 85.0\r"))
    }

    @Test
    fun tokensThatAreNotMessages() {
        assertNull(MessageParser.parseRobotToken("&&"))
        assertNull(MessageParser.parseRobotToken(""))
        assertNull(MessageParser.parseRobotToken("B"))
        assertNull(MessageParser.parseRobotToken("AB"))
    }

    // ── Tramas completas ────────────────────────────────────────────

    @Test
    fun singlePrefixedName() {
        val p = MessageParser()
        p.feed("&&E Rebecowi%%\r\n")
        assertEquals(listOf(msg('E', "Rebecowi", true, false)), p.drain())
        assertTrue(p.idle())
    }

    @Test
    fun twoBareAcksInOneChunkWithoutLineEnding() {
        val p = MessageParser()
        p.feed("&&A%%&&F%%")
        assertEquals(
            listOf(msg('A', "", false, false), msg('F', "", false, false)),
            p.drain()
        )
    }

    @Test
    fun legacyLines() {
        val p = MessageParser()
        p.feed("N Zowi\nU ZOWI_BASE_v2\r\nB 85.0\n")
        assertEquals(
            listOf(
                msg('N', "Zowi", true, true),
                msg('U', "ZOWI_BASE_v2", true, true),
                msg('B', "85.0", true, true)
            ),
            p.drain()
        )
        assertTrue(p.idle())
    }

    // ── Trozos partidos ─────────────────────────────────────────────

    @Test
    fun frameSplitAcrossChunks() {
        val p = MessageParser()
        p.feed("&&E Zo")
        assertTrue(p.drain().isEmpty())
        p.feed("wi%%\r")
        assertEquals(listOf(msg('E', "Zowi", true, false)), p.drain())
        assertTrue(p.idle())
    }

    /** Visto en enlaces Bluetooth reales: el prefijo llega partido justo tras el primer '&'. */
    @Test
    fun ackSplitRightAfterFirstAmpersand() {
        val p = MessageParser()
        p.feed("&")
        assertTrue(p.drain().isEmpty())
        p.feed("&F%%\r\n")
        val msgs = p.drain()
        assertEquals(1, msgs.size)
        assertEquals('F', msgs[0].cmd)
        assertTrue(!msgs[0].legacy)
        assertTrue(p.idle())
    }

    // ── Mezclas, ruido y basura ─────────────────────────────────────

    @Test
    fun noiseIsDroppedAndOrderPreserved() {
        val p = MessageParser()
        p.feed("  \r\n&&B 91.0%%noise\nN Other\n")
        assertEquals(
            listOf(msg('B', "91.0", true, false), msg('N', "Other", true, true)),
            p.drain()
        )
    }

    @Test
    fun distanceAndNoiseParse() {
        val p = MessageParser()
        p.feed("&&D 12%%\n&&N 512%%\n")
        assertEquals(
            listOf(msg('D', "12", true, false), msg('N', "512", true, false)),
            p.drain()
        )
    }

    @Test
    fun unterminatedGarbageCannotWedgeTheParser() {
        val p = MessageParser()
        p.feed("a".repeat(5000))
        assertTrue(p.drain().isEmpty())
        assertTrue(p.idle())
        p.feed("&&B 50%%\r\n")
        assertEquals(listOf(msg('B', "50", true, false)), p.drain())
    }

    @Test
    fun resetDropsPartialFrame() {
        val p = MessageParser()
        p.feed("&&E Zowi")
        p.reset()
        assertTrue(p.idle())
        p.feed("%%")
        assertTrue(p.drain().isEmpty())
    }

    // ── Texto que se entrega a la app ───────────────────────────────

    @Test
    fun payloadsMatchWhatPresentersExpect() {
        assertEquals("A", msg('A', "", false, false).toPayload())
        assertEquals("F", msg('F', "", false, false).toPayload())
        assertEquals("E Zowi", msg('E', "Zowi", true, false).toPayload())
        assertEquals("B 85.0", msg('B', "85.0", true, true).toPayload())
        assertNotNull(MessageParser.parseRobotToken("&&F"))
    }
}
