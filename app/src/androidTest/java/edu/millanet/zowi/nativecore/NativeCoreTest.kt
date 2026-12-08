package edu.millanet.zowi.nativecore

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Comprueba en el dispositivo que el núcleo C++ carga y responde igual que ZowiDesktop. */
@RunWith(AndroidJUnit4::class)
class NativeCoreTest {
    @Test
    fun makeCommandMatchesDesktop() {
        // Valores de test_robot_commands.cpp de ZowiDesktop.
        assertEquals("S\r", NativeCore.makeCommand('S', ""))
        assertEquals("M 1 1000\r", NativeCore.makeCommand('M', "1 1000"))
        assertEquals("R TestZowi\r", NativeCore.makeCommand('R', "TestZowi"))
    }

    @Test
    fun commandMouthMatchesDesktop() {
        assertEquals("L 00000000100001010010001100000000\r", NativeCore.commandMouth(0b00000000100001010010001100000000L))
        assertEquals("L 00000000000000000000000000000000\r", NativeCore.commandMouth(0L))
    }

    @Test
    fun reportsCpp20() {
        val info = NativeCore.buildInfo()
        println("NativeCore.buildInfo = $info")
        assertTrue(info, info.startsWith("C++2020") || info.startsWith("C++2023"))
    }

    @Test
    fun utf8CrossesTheBoundaryIntact() {
        for (t in listOf("", "Zowi", "ñandú Ελληνικά русский", "robot 🤖 ok", "a\u0000b"))
            assertEquals(t, NativeCore.utf8RoundTrip(t))
        // Un sustituto suelto no es UTF-16 válido: se cambia por U+FFFD en vez de romperse.
        assertEquals("x\uFFFDy", NativeCore.utf8RoundTrip("x\uD800y"))
    }
}
