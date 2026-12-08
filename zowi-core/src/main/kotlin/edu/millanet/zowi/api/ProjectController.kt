package edu.millanet.zowi.api

import edu.millanet.zowi.models.Project
import io.reactivex.Single

interface ProjectController {
    companion object {
        const val PROJECT_QUIZ_BLOCKADE_MILLIS_ON_FAILURE = 600000L

        /**
         * Tiempo que queda de bloqueo del quiz, o -1 si no está bloqueado.
         * [blockedAtMillis] es el instante (epoch) en que falló, o -1 si nunca; [nowMillis] el de ahora.
         */
        fun remainingBlockadeMillis(
            blockedAtMillis: Long,
            nowMillis: Long,
            durationMillis: Long = PROJECT_QUIZ_BLOCKADE_MILLIS_ON_FAILURE
        ): Long {
            if (blockedAtMillis < 0) return -1L
            val remaining = blockedAtMillis + durationMillis - nowMillis
            // Si el reloj retrocedió, nunca se bloquea más de la duración.
            return if (remaining <= 0) -1L else minOf(remaining, durationMillis)
        }
    }

    fun blockProjectQuiz(projectId: String): Single<Unit>
    fun getProject(projectId: String): Single<Project>
    fun getProjectIsCompleted(projectId: String): Single<Boolean>
    /** Milisegundos de bloqueo que quedan, o -1 si el quiz no está bloqueado. */
    fun isProjectQuizBlocked(projectId: String): Single<Long>
    fun resetAllProjects(): Single<Unit>
    fun setProjectCompleted(projectId: String): Single<Unit>
}
