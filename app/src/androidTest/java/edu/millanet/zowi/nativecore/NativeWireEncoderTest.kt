package edu.millanet.zowi.nativecore

import androidx.test.ext.junit.runners.AndroidJUnit4
import edu.millanet.zowi.models.commands.AnimationCommand
import edu.millanet.zowi.models.commands.CalibrationCommand
import edu.millanet.zowi.models.commands.Command
import edu.millanet.zowi.models.commands.Command.Action
import edu.millanet.zowi.models.commands.Command.Direction
import edu.millanet.zowi.models.commands.DataRequestCommand
import edu.millanet.zowi.models.commands.ForwardBackwardCommand
import edu.millanet.zowi.models.commands.LedCommand
import edu.millanet.zowi.models.commands.LeftRightCommand
import edu.millanet.zowi.models.commands.MouthCommand
import edu.millanet.zowi.models.commands.NameSetCommand
import edu.millanet.zowi.models.commands.StaticCommand
import edu.millanet.zowi.models.commands.StopCommand
import edu.millanet.zowi.models.commands.ToneCommand
import edu.millanet.zowi.protocol.WireEncoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * El codificador del núcleo frente al Kotlin de siempre, para **todas** las órdenes que el modelo deja
 * crear. Es la comprobación de F1.3 antes de retirar el Kotlin: mismo resultado salvo las diferencias que
 * se enumeran aquí, cada una con su motivo.
 */
@RunWith(AndroidJUnit4::class)
class NativeWireEncoderTest {

    private val encoder = NativeWireEncoder(fallback = WireEncoder { error("no debía usar el Kotlin: ${it.getAction()}") })
    private val durations = listOf(700L, 1000L, 2000L)

    /** Todas las órdenes que se pueden construir con el modelo. */
    private fun allCommands(): List<Command> {
        val out = mutableListOf<Command>()
        for (d in durations) {
            for (a in ForwardBackwardCommand(Action.WALK, Direction.FORWARD, d).getAllowedActions())
                for (dir in listOf(Direction.FORWARD, Direction.BACKWARD)) out += ForwardBackwardCommand(a, dir, d)
            for (a in LeftRightCommand(Action.TURN, Direction.LEFT, d).getAllowedActions())
                for (dir in listOf(Direction.LEFT, Direction.RIGHT)) out += LeftRightCommand(a, dir, d)
            for (a in StaticCommand(Action.JUMP, d).getAllowedActions()) out += StaticCommand(a, d)
        }
        for (a in AnimationCommand(Action.HAPPY).getAllowedActions()) out += AnimationCommand(a)
        for (a in MouthCommand(Action.MOUTH_SMILE).getAllowedActions()) out += MouthCommand(a)
        out += StopCommand()
        out += ToneCommand(1000, 200)
        out += ToneCommand(880, 8)
        out += CalibrationCommand(CalibrationCommand.CALIBRATE_TRIM, 20, 0, -8, 3)
        out += CalibrationCommand(CalibrationCommand.CALIBRATE_GRADES, 150, 30, 96, 78)
        out += NameSetCommand("TestZowi")
        for (a in listOf(Action.NAME, Action.DISTANCE, Action.NOISE, Action.BATTERY, Action.APP_ID)) out += DataRequestCommand(a)
        out += LedCommand("000000100001010010001100000000")
        out += LedCommand("111111111111111111111111111111")
        return out
    }

    /**
     * Las diferencias conocidas con el Kotlin, normalizadas:
     * - fin de línea: Desktop termina con "\r" y Android con "\r\n" (el firmware lee hasta cualquiera de los
     *   dos); Android además deja un espacio final cuando no hay tamaño.
     * - tamaño por defecto: en UpDown, Swing, TipToe, Jitter y AscendingTurn Desktop manda 15 y Android no
     *   manda nada (el firmware original usa 15 si falta: pendiente de confirmar con el robot).
     * - aleteo: Android mandaba 10 y ahora las dos apps mandan 12 (decidido con el robot real).
     */
    private fun normalizedKotlin(c: Command): String {
        val k = c.getCommandValue().trim()
        return when (c.getAction()) {
            in SIZE_15 -> "$k 15"
            Action.FLAPPING -> k.removeSuffix(" 10") + " 12"
            else -> k
        }
    }

    @Test
    fun everyCommandMatchesTheKotlinEncoding() {
        val checked = mutableListOf<String>()
        for (c in allCommands()) {
            if (c.getAction() in NativeWireEncoder.PENDING_IN_DESKTOP) continue
            val native = encoder.encode(c)
            assertTrue("termina en \\r: $native", native.endsWith("\r") && !native.endsWith("\r\n"))
            assertEquals("${c.javaClass.simpleName} ${c.getAction()} ${c.getDirection()} ${c.getDuration()}",
                normalizedKotlin(c), native.trimEnd('\r'))
            checked += native
        }
        // Que el recorrido no esté vacío por error: 3 velocidades × (4 + 10 + 6) movimientos + 13 gestos +
        // 31 bocas + el resto. Las 5 bocas propias de Android se saltan.
        assertTrue("órdenes comprobadas: ${checked.size}", checked.size >= 3 * (4 + 10 + 6) + 13 + 31 + 12)
    }

    @Test
    fun pendingActionsUseTheFallback() {
        val kotlin = NativeWireEncoder()   // con el Kotlin de verdad como reserva
        for (a in listOf(Action.MOUTH_TEETH, Action.MOUTH_WALRUS, Action.MOUTH_EMPTY)) {
            val c = MouthCommand(a)
            assertEquals(c.getCommandValue(), kotlin.encode(c))
        }
    }

    @Test
    fun flappingUsesTheSizeChosenOnTheRobot() {
        assertEquals("M 12 1000 12\r", encoder.encode(ForwardBackwardCommand(Action.FLAPPING, Direction.FORWARD, 1000)))
        assertEquals("M 13 700 12\r", encoder.encode(ForwardBackwardCommand(Action.FLAPPING, Direction.BACKWARD, 700)))
    }

    @Test
    fun theCoreAlreadyHasEveryNonPendingMovement() {
        // Si un día el núcleo pierde o renombra una función, esto lo dice antes que el robot.
        for (a in Action.values()) {
            for (dir in Direction.values()) {
                val name = NativeWireEncoder.movementName(a, dir) ?: continue
                assertNotNull("$a/$dir -> $name", NativeCore.movement(name, 1000))
            }
        }
    }

    @Test
    fun desktopValuesForTheMovesWhoseNamesDiffer() {
        // Android: izquierda/derecha; Desktop: adelante/atrás. Mismo MoveID.
        assertEquals("M 9 1000 30\r", encoder.encode(LeftRightCommand(Action.CRUSAITO, Direction.LEFT, 1000)))
        assertEquals("M 10 1000 30\r", encoder.encode(LeftRightCommand(Action.CRUSAITO, Direction.RIGHT, 1000)))
        assertEquals("M 15 1000\r", encoder.encode(LeftRightCommand(Action.BEND, Direction.LEFT, 1000)))
        assertEquals("M 16 1000\r", encoder.encode(LeftRightCommand(Action.BEND, Direction.RIGHT, 1000)))
        assertEquals("M 8 700 15\r", encoder.encode(StaticCommand(Action.SWING, 700)))
    }

    private companion object {
        val SIZE_15 = setOf(Action.UPDOWN, Action.SWING, Action.TIP_TOE, Action.JITTER, Action.ASCENDING_TURN)
    }
}
