package edu.millanet.zowi.protocol

import edu.millanet.zowi.models.commands.Command

/**
 * Convierte una orden del modelo en el texto que viaja al robot.
 *
 * Es la costura de la migración (F1.3 de `.local/MIGRATION_PLAN.md`): la app Android inyecta la versión que
 * usa el núcleo C++ de ZowiDesktop (`NativeWireEncoder`), y el CLI JVM, que no puede cargar la biblioteca
 * de Android, sigue con [KOTLIN] hasta que se decida su destino (F1.7).
 */
fun interface WireEncoder {
    fun encode(command: Command): String

    companion object {
        /** La codificación Kotlin de siempre (`Command.getCommandValue()`). */
        @JvmField val KOTLIN = WireEncoder { it.getCommandValue() }
    }
}
