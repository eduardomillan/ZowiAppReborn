package edu.millanet.zowi.nativecore

import android.util.Log
import edu.millanet.zowi.models.commands.CalibrationCommand
import edu.millanet.zowi.models.commands.Command
import edu.millanet.zowi.models.commands.Command.Action
import edu.millanet.zowi.models.commands.Command.Direction
import edu.millanet.zowi.models.commands.DataRequestCommand
import edu.millanet.zowi.models.commands.LedCommand
import edu.millanet.zowi.models.commands.MouthCommand
import edu.millanet.zowi.models.commands.NameSetCommand
import edu.millanet.zowi.models.commands.StopCommand
import edu.millanet.zowi.models.commands.ToneCommand
import edu.millanet.zowi.protocol.WireEncoder

/**
 * Las órdenes del robot con el núcleo de ZowiDesktop (`zowi::robot_commands`): la app manda al robot lo
 * mismo que Desktop. Etapa F1.3 de `.local/MIGRATION_PLAN.md`.
 *
 * Solo traduce tipos: la acción y la dirección de Android al nombre de la función de Desktop. Los números
 * (MoveID, tamaños, patrones de las bocas) los pone el núcleo.
 *
 * Las órdenes que el núcleo todavía no tiene ([PENDING_IN_DESKTOP]) se codifican con [fallback] (el Kotlin
 * de siempre) y se anotan en el registro. Cuando ZowiDesktop las añada y se suba el submódulo, se quitan
 * de esa lista.
 */
class NativeWireEncoder(private val fallback: WireEncoder = WireEncoder.KOTLIN) : WireEncoder {

    override fun encode(command: Command): String {
        val action = command.getAction()
        if (action in PENDING_IN_DESKTOP) return fallback.encode(command)
        val native = runCatching { encodeNative(command, action) }.getOrNull()
        if (native == null) {
            Log.w(TAG, "El núcleo no codifica ${command.javaClass.simpleName}/$action/${command.getDirection()}; se usa el Kotlin")
            return fallback.encode(command)
        }
        return native
    }

    /** null si no hay equivalente en el núcleo. */
    internal fun encodeNative(command: Command, action: Action): String? {
        val durationMs = command.getDuration()?.toInt()
        return when (command) {
        is StopCommand -> NativeCore.stop()
        is ToneCommand -> durationMs?.let { NativeCore.tone(command.frequency, it) }
        is CalibrationCommand -> when (command.type) {
            CalibrationCommand.CALIBRATE_TRIM ->
                NativeCore.setTrims(command.leftLegYL, command.rightLegYR, command.leftFootRL, command.rightFootRR)
            CalibrationCommand.CALIBRATE_GRADES ->
                NativeCore.servoAt(command.leftLegYL, command.rightLegYR, command.leftFootRL, command.rightFootRR)
            else -> null
        }
        is NameSetCommand -> NativeCore.makeCommand('R', command.name)
        is DataRequestCommand -> REQUESTS[action]?.let { NativeCore.makeCommand(it, "") }
        is LedCommand -> NativeCore.mouthFromBinary(command.getLedMatrix())
        is MouthCommand -> MOUTH_IDS[action]?.let { NativeCore.mouthById(it) }
        else -> GESTURES[action]?.let { NativeCore.gesture(it) }
            ?: movementName(action, command.getDirection())?.let { name ->
                durationMs?.let { NativeCore.movement(name, it) }
            }
        }
    }

    companion object {
        private const val TAG = "NativeWireEncoder"

        /**
         * Sin equivalente en el núcleo todavía (decisiones del 2026-12-08, pendientes en ZowiDesktop):
         * FALL y las 5 bocas propias de Android.
         */
        val PENDING_IN_DESKTOP: Set<Action> = setOf(
            Action.FALL,
            Action.MOUTH_EMPTY, Action.MOUTH_WALRUS, Action.MOUTH_CONCENTRATED,
            Action.MOUTH_BIG_OPEN, Action.MOUTH_TEETH,
        )

        /** Acción y dirección de Android -> función de Desktop. Los MoveID coinciden (comprobado en los tests). */
        internal fun movementName(action: Action, direction: Direction?): String? = when (action) {
            Action.WALK -> if (direction == Direction.BACKWARD) "WalkBackward" else "WalkForward"
            Action.TURN -> if (direction == Direction.RIGHT) "TurnRight" else "TurnLeft"
            Action.MOONWALKER -> if (direction == Direction.RIGHT) "MoonwalkerRight" else "MoonwalkerLeft"
            // Android llama izquierda/derecha a lo que Desktop llama adelante/atrás (MoveID 9/10, 15/16).
            Action.CRUSAITO -> if (direction == Direction.RIGHT) "CrusaitoBackward" else "CrusaitoForward"
            Action.BEND -> if (direction == Direction.RIGHT) "BendBackward" else "BendForward"
            Action.SHAKE_LEG -> if (direction == Direction.RIGHT) "ShakeLegRight" else "ShakeLegLeft"
            // Y adelante/atrás a lo que Desktop llama izquierda/derecha (MoveID 12/13).
            Action.FLAPPING -> if (direction == Direction.BACKWARD) "FlappingRight" else "FlappingLeft"
            Action.UPDOWN -> "UpDown"
            Action.SWING -> "Swing"
            Action.JUMP -> "Jump"
            Action.TIP_TOE -> "TiptoeSwing"
            Action.JITTER -> "Jitter"
            Action.ASCENDING_TURN -> "AscendingTurn"
            else -> null
        }

        /** Gestos en el orden de `zowi::GestureId` (Happy = 0 ... Fail = 12). */
        private val GESTURES: Map<Action, Int> = listOf(
            Action.HAPPY, Action.SUPER_HAPPY, Action.SAD, Action.SLEEPY, Action.FART, Action.CONFUSED,
            Action.IN_LOVE, Action.ANGRY, Action.ANXIOUS, Action.MAGIC, Action.WAVE, Action.VICTORY,
            Action.GAME_OVER,
        ).withIndex().associate { (i, a) -> a to i }

        /** Bocas en el orden de `zowi::MouthId` (Zero = 0 ... Angry = 30). */
        private val MOUTH_IDS: Map<Action, Int> = listOf(
            Action.MOUTH_ZERO, Action.MOUTH_ONE, Action.MOUTH_TWO, Action.MOUTH_THREE, Action.MOUTH_FOUR,
            Action.MOUTH_FIVE, Action.MOUTH_SIX, Action.MOUTH_SEVEN, Action.MOUTH_EIGHT, Action.MOUTH_NINE,
            Action.MOUTH_SMILE, Action.MOUTH_HAPPY_OPEN, Action.MOUTH_HAPPY_CLOSED, Action.MOUTH_HEART,
            Action.MOUTH_BIG_SURPRISE, Action.MOUTH_SMALL_SURPRISE, Action.MOUTH_TONGUE_OUT,
            Action.MOUTH_VAMP1, Action.MOUTH_VAMP2, Action.MOUTH_LINE, Action.MOUTH_CONFUSED,
            Action.MOUTH_DIAGONAL, Action.MOUTH_SAD, Action.MOUTH_SAD_OPEN, Action.MOUTH_SAD_CLOSED,
            Action.MOUTH_OK, Action.MOUTH_X, Action.MOUTH_INTERROGATION, Action.MOUTH_THUNDER,
            Action.MOUTH_CULITO, Action.MOUTH_ANGRY,
        ).withIndex().associate { (i, a) -> a to i }

        /** `zowi::Command` de las consultas. */
        private val REQUESTS: Map<Action, Char> = mapOf(
            Action.NAME to 'E', Action.DISTANCE to 'D', Action.NOISE to 'N',
            Action.BATTERY to 'B', Action.APP_ID to 'I',
        )
    }
}
