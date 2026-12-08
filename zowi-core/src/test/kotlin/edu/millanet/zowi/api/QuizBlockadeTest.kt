package edu.millanet.zowi.api

import org.junit.Assert.assertEquals
import org.junit.Test

/** Bloqueo del quiz de un proyecto tras una respuesta incorrecta. */
class QuizBlockadeTest {
    private val ten = ProjectController.PROJECT_QUIZ_BLOCKADE_MILLIS_ON_FAILURE

    @Test
    fun neverFailedMeansNotBlocked() {
        assertEquals(-1L, ProjectController.remainingBlockadeMillis(-1L, 1_000_000L))
    }

    @Test
    fun justFailedMeansTheWholeBlockadeIsLeft() {
        assertEquals(ten, ProjectController.remainingBlockadeMillis(5_000L, 5_000L))
    }

    @Test
    fun halfwayMeansHalfIsLeft() {
        assertEquals(ten / 2, ProjectController.remainingBlockadeMillis(0L, ten / 2))
    }

    @Test
    fun afterTheBlockadeItIsNotBlockedAnymore() {
        assertEquals(-1L, ProjectController.remainingBlockadeMillis(0L, ten))
        assertEquals(-1L, ProjectController.remainingBlockadeMillis(0L, ten + 1))
    }

    @Test
    fun aStoredTimestampIsNeverReturnedAsTheRemainingTime() {
        // El fallo original: se devolvía la marca de tiempo tal cual (~1,7e12 ms).
        val now = 1_780_000_000_000L
        assertEquals(ten - 15_000L, ProjectController.remainingBlockadeMillis(now - 15_000L, now))
    }

    @Test
    fun aClockThatWentBackwardsNeverBlocksLongerThanTheDuration() {
        assertEquals(ten, ProjectController.remainingBlockadeMillis(10_000_000L, 0L))
    }
}
