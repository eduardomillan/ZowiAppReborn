package edu.millanet.zowi.protocol

import edu.millanet.zowi.models.commands.AnimationCommand
import edu.millanet.zowi.models.commands.CalibrationCommand
import edu.millanet.zowi.models.commands.Command
import edu.millanet.zowi.models.commands.DataRequestCommand
import edu.millanet.zowi.models.commands.ForwardBackwardCommand
import edu.millanet.zowi.models.commands.LeftRightCommand
import edu.millanet.zowi.models.commands.MouthCommand
import edu.millanet.zowi.models.commands.NameSetCommand
import edu.millanet.zowi.models.commands.StopCommand
import edu.millanet.zowi.models.commands.ToneCommand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Conformidad con ZowiDesktop: lo que la app manda al robot debe ser lo mismo que manda Desktop
 * (valores copiados de `test_robot_commands.cpp` y de la tabla `kMouthPatterns` de
 * `robot_commands.cpp`, en src/core de ZowiDesktop).
 *
 * Diferencias de formato que no importan al firmware y se normalizan aquí: Desktop termina con
 * "\r" y Android con "\r\n", y Android deja un espacio final cuando no hay argumentos extra.
 */
class DesktopCommandConformanceTest {

    private fun wire(command: Command): String = command.getCommandValue().trim()

    // Velocidades de Desktop: Slow = 2000, Medium = 1000, Fast = 700.
    private val slow = 2000L
    private val medium = 1000L
    private val fast = 700L

    @Test
    fun movement() {
        assertEquals("M 1 1000", wire(ForwardBackwardCommand(Command.Action.WALK, Command.Direction.FORWARD, medium)))
        assertEquals("M 2 1000", wire(ForwardBackwardCommand(Command.Action.WALK, Command.Direction.BACKWARD, medium)))
        assertEquals("M 3 1000", wire(LeftRightCommand(Command.Action.TURN, Command.Direction.LEFT, medium)))
        assertEquals("M 4 1000", wire(LeftRightCommand(Command.Action.TURN, Command.Direction.RIGHT, medium)))
        assertEquals("M 6 1000 30", wire(LeftRightCommand(Command.Action.MOONWALKER, Command.Direction.LEFT, medium)))
        assertEquals("M 7 1000 30", wire(LeftRightCommand(Command.Action.MOONWALKER, Command.Direction.RIGHT, medium)))
    }

    @Test
    fun movementSpeeds() {
        assertEquals("M 1 2000", wire(ForwardBackwardCommand(Command.Action.WALK, Command.Direction.FORWARD, slow)))
        assertEquals("M 1 700", wire(ForwardBackwardCommand(Command.Action.WALK, Command.Direction.FORWARD, fast)))
        assertEquals("M 2 2000", wire(ForwardBackwardCommand(Command.Action.WALK, Command.Direction.BACKWARD, slow)))
        assertEquals("M 3 700", wire(LeftRightCommand(Command.Action.TURN, Command.Direction.LEFT, fast)))
        assertEquals("M 4 1000", wire(LeftRightCommand(Command.Action.TURN, Command.Direction.RIGHT, medium)))
        assertEquals("M 6 2000 30", wire(LeftRightCommand(Command.Action.MOONWALKER, Command.Direction.LEFT, slow)))
        assertEquals("M 7 700 30", wire(LeftRightCommand(Command.Action.MOONWALKER, Command.Direction.RIGHT, fast)))
    }

    @Test
    fun stopToneTrimsAndServos() {
        assertEquals("S", wire(StopCommand()))
        assertEquals("T 1000 200", wire(ToneCommand(1000, 200)))
        assertEquals("T 880 8", wire(ToneCommand(880, 8)))
        assertEquals("C 0 0 0 0", wire(CalibrationCommand(CalibrationCommand.CALIBRATE_TRIM, 0, 0, 0, 0)))
        assertEquals("C 20 0 -8 3", wire(CalibrationCommand(CalibrationCommand.CALIBRATE_TRIM, 20, 0, -8, 3)))
        assertEquals("C -60 60 -30 30", wire(CalibrationCommand(CalibrationCommand.CALIBRATE_TRIM, -60, 60, -30, 30)))
        assertEquals("G 90 90 90 90", wire(CalibrationCommand(CalibrationCommand.CALIBRATE_GRADES, 90, 90, 90, 90)))
        assertEquals("G 150 30 96 78", wire(CalibrationCommand(CalibrationCommand.CALIBRATE_GRADES, 150, 30, 96, 78)))
    }

    /** Gestos: protocolo base 1 (Happy = 1 ... Fail = 13), en el orden del enum de Desktop. */
    @Test
    fun gesturesFollowDesktopOrder() {
        val inDesktopOrder = listOf(
            Command.Action.HAPPY, Command.Action.SUPER_HAPPY, Command.Action.SAD,
            Command.Action.SLEEPY, Command.Action.FART, Command.Action.CONFUSED,
            Command.Action.IN_LOVE, Command.Action.ANGRY, Command.Action.ANXIOUS,
            Command.Action.MAGIC, Command.Action.WAVE, Command.Action.VICTORY,
            Command.Action.GAME_OVER
        )
        inDesktopOrder.forEachIndexed { index, action ->
            assertEquals("H ${index + 1}", wire(AnimationCommand(action)))
        }
    }

    @Test
    fun nameAndDataRequests() {
        assertEquals("R TestZowi", wire(NameSetCommand("TestZowi")))
        assertEquals("E", wire(DataRequestCommand(Command.Action.NAME)))
        assertEquals("D", wire(DataRequestCommand(Command.Action.DISTANCE)))
        assertEquals("N", wire(DataRequestCommand(Command.Action.NOISE)))
        assertEquals("B", wire(DataRequestCommand(Command.Action.BATTERY)))
        assertEquals("I", wire(DataRequestCommand(Command.Action.APP_ID)))
    }

    /** Las 31 bocas de Desktop (`kMouthPatterns`, de `Zowi_mouths.h`), bit a bit. */
    @Test
    fun mouthsMatchDesktopPatterns() {
        for ((actionName, bits) in DESKTOP_MOUTHS) {
            val action = Command.Action.valueOf(actionName)
            assertEquals("L $bits", wire(MouthCommand(action)))
        }
        assertEquals(31, DESKTOP_MOUTHS.size)
    }

    /** okMouth debe ser el patrón canónico de `Zowi_mouths.h`, no la variante "corregida". */
    @Test
    fun okMouthIsTheCanonicalPattern() {
        assertEquals("L 00000001000010010100001000000000", wire(MouthCommand(Command.Action.MOUTH_OK)))
    }

    /** Las bocas que solo tiene Android también deben ser patrones de 32 bits válidos. */
    @Test
    fun androidOnlyMouthsAreWellFormed() {
        val extras = listOf(
            Command.Action.MOUTH_EMPTY, Command.Action.MOUTH_WALRUS, Command.Action.MOUTH_CONCENTRATED,
            Command.Action.MOUTH_BIG_OPEN, Command.Action.MOUTH_TEETH
        )
        for (action in extras) {
            val value = wire(MouthCommand(action))
            assertTrue(value, Regex("^L [01]{32}$").matches(value))
        }
    }

    private companion object {
        val DESKTOP_MOUTHS = listOf(
        "MOUTH_ZERO" to "00001100010010010010010010001100",
        "MOUTH_ONE" to "00000100001100000100000100001110",
        "MOUTH_TWO" to "00001100010010000100001000011110",
        "MOUTH_THREE" to "00001100010010000100010010001100",
        "MOUTH_FOUR" to "00010010010010011110000010000010",
        "MOUTH_FIVE" to "00011110010000011100000010011100",
        "MOUTH_SIX" to "00000100001000011100010010001100",
        "MOUTH_SEVEN" to "00011110000010000100001000010000",
        "MOUTH_EIGHT" to "00001100010010001100010010001100",
        "MOUTH_NINE" to "00001100010010001110000010001110",
        "MOUTH_SMILE" to "00000000100001010010001100000000",
        "MOUTH_HAPPY_OPEN" to "00000000111111010010001100000000",
        "MOUTH_HAPPY_CLOSED" to "00000000111111011110000000000000",
        "MOUTH_HEART" to "00010010101101100001010010001100",
        "MOUTH_BIG_SURPRISE" to "00001100010010100001010010001100",
        "MOUTH_SMALL_SURPRISE" to "00000000000000001100001100000000",
        "MOUTH_TONGUE_OUT" to "00111111001001001001000110000000",
        "MOUTH_VAMP1" to "00111111101101101101010010000000",
        "MOUTH_VAMP2" to "00111111101101010010000000000000",
        "MOUTH_LINE" to "00000000000000111111000000000000",
        "MOUTH_CONFUSED" to "00000000001000010101100010000000",
        "MOUTH_DIAGONAL" to "00100000010000001000000100000010",
        "MOUTH_SAD" to "00000000001100010010100001000000",
        "MOUTH_SAD_OPEN" to "00000000001100010010111111000000",
        "MOUTH_SAD_CLOSED" to "00000000001100011110110011000000",
        "MOUTH_OK" to "00000001000010010100001000000000",
        "MOUTH_X" to "00100001010010001100010010100001",
        "MOUTH_INTERROGATION" to "00001100010010000100000100000100",
        "MOUTH_THUNDER" to "00000100001000011100001000010000",
        "MOUTH_CULITO" to "00000000100001101101010010000000",
        "MOUTH_ANGRY" to "00000000011110100001100001000000"
        )
    }
}
