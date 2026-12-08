package edu.millanet.zowi.admin

/**
 * Interruptores de administración de los logros, como los atajos de ZowiDesktop (`Ctrl+Shift+L`, `A`, `Q`;
 * ver su `ACHIEVEMENTS_HOWTO.md`). Duran **hasta que se cierra la app**: no se guardan.
 *
 * - [lockContent]: los logros bloquean el contenido no ganado (botones del mando, línea de tiempo, editor de
 *   bocas). Apagado, todo está disponible, pero los logros se siguen ganando y avisando.
 * - [layerEnabled]: toda la capa de logros. Apagada no se bloquea nada, no se gana nada, no hay avisos y se
 *   oculta el botón de Logros. Lo ganado se conserva y vuelve al encenderla.
 * - [quizWait]: esperar tras suspender un cuestionario. Apagado, nada está bloqueado y nada nuevo se bloquea.
 */
class AdminSwitches {
    @Volatile var lockContent: Boolean = true
    @Volatile var layerEnabled: Boolean = true
    @Volatile var quizWait: Boolean = true

    /** El contenido bloqueado por logros está abierto (capa apagada o bloqueo apagado). */
    val contentOpen: Boolean get() = !layerEnabled || !lockContent

    fun toggleLockContent(): Boolean { lockContent = !lockContent; return lockContent }
    fun toggleLayer(): Boolean { layerEnabled = !layerEnabled; return layerEnabled }
    fun toggleQuizWait(): Boolean { quizWait = !quizWait; return quizWait }

    companion object {
        /** Los de la app en marcha. */
        @JvmField val current = AdminSwitches()
    }
}
