package edu.millanet.zowi.admin

import edu.millanet.zowi.api.AchievementsController
import edu.millanet.zowi.api.ProjectController
import edu.millanet.zowi.models.Achievement
import edu.millanet.zowi.models.Project
import io.reactivex.Single
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeAchievements : AchievementsController {
    var list = arrayListOf(Achievement("crusaito", "movement", false), Achievement("swing", "movement", true))
    var unlocked = mutableListOf<Achievement.Id>()
    override fun getAchievement(id: Achievement.Id) = Single.just(list.first { it.id == id.name })
    override fun getAchievementsList() = Single.just(ArrayList(list))
    override fun resetAchievementsList() {}
    override fun unlockAchievement(id: Achievement.Id): Single<Achievement> { unlocked += id; return getAchievement(id) }
    override fun unlockAllAchievements(): Single<Unit> = Single.just(Unit)
}

private class FakeProjects : ProjectController {
    var blocked = mutableListOf<String>()
    override fun blockProjectQuiz(projectId: String): Single<Unit> { blocked += projectId; return Single.just(Unit) }
    override fun getProject(projectId: String): Single<Project> = Single.error(UnsupportedOperationException())
    override fun getProjectIsCompleted(projectId: String) = Single.just(false)
    override fun isProjectQuizBlocked(projectId: String) = Single.just(5000L)
    override fun resetAllProjects() = Single.just(Unit)
    override fun setProjectCompleted(projectId: String) = Single.just(Unit)
}

class AdminSwitchesTest {

    @Test
    fun byDefaultEverythingIsAsStored() {
        val s = AdminSwitches()
        val c = SwitchableAchievementsController(FakeAchievements(), s)
        assertEquals(listOf(false, true), c.getAchievementsList().blockingGet().map { it.unlocked })
        assertFalse(c.getAchievement(Achievement.Id.crusaito).blockingGet().unlocked)
        assertFalse(s.contentOpen)
    }

    @Test
    fun lockOffOpensContentButAchievementsAreStillWon() {
        val s = AdminSwitches().apply { toggleLockContent() }
        val store = FakeAchievements()
        val c = SwitchableAchievementsController(store, s)
        assertTrue(c.getAchievementsList().blockingGet().all { it.unlocked })
        // quien gana logros sigue viendo el estado real
        assertFalse(c.getAchievement(Achievement.Id.crusaito).blockingGet().unlocked)
        // y el almacén no se ha tocado
        assertFalse(store.list[0].unlocked)
    }

    @Test
    fun layerOffOpensContentAndNothingIsWon() {
        val s = AdminSwitches().apply { toggleLayer() }
        val c = SwitchableAchievementsController(FakeAchievements(), s)
        assertTrue(c.getAchievementsList().blockingGet().all { it.unlocked })
        assertTrue("aparece ganado: no se registra ni se avisa", c.getAchievement(Achievement.Id.crusaito).blockingGet().unlocked)
    }

    @Test
    fun switchingBackRestoresTheRealState() {
        val s = AdminSwitches()
        val c = SwitchableAchievementsController(FakeAchievements(), s)
        s.toggleLayer(); s.toggleLayer()
        assertFalse(c.getAchievementsList().blockingGet()[0].unlocked)
    }

    @Test
    fun quizWaitOffNeitherBlocksNorReportsBlocked() {
        val s = AdminSwitches()
        val store = FakeProjects()
        val p = SwitchableProjectController(store, s)
        assertEquals(5000L, p.isProjectQuizBlocked("move").blockingGet())
        assertFalse(s.toggleQuizWait())
        assertEquals(-1L, p.isProjectQuizBlocked("move").blockingGet())
        p.blockProjectQuiz("move").blockingGet()
        assertTrue(store.blocked.isEmpty())
    }
}

class KeySequenceDetectorTest {
    private val up = 19; private val down = 20; private val left = 21; private val right = 22; private val ok = 23
    private val d = KeySequenceDetector(
        mapOf("admin" to listOf(up, up, down, down, left, right, left, right),
              "corners" to listOf(down, left, up, right, up, left)),
        maxGapMs = 1000, ignoredKeys = setOf(ok))

    private fun type(keys: List<Int>, start: Long = 0, step: Long = 100): String? {
        var r: String? = null
        keys.forEachIndexed { i, k -> d.feed(k, start + i * step)?.let { r = it } }
        return r
    }

    @Test
    fun recognisesEachSequence() {
        assertEquals("admin", type(listOf(up, up, down, down, left, right, left, right)))
        assertEquals("corners", type(listOf(down, left, up, right, up, left), start = 10_000))
    }

    @Test
    fun extraKeysBeforeDoNotMatter() {
        assertEquals("corners", type(listOf(right, right, down, left, up, right, up, left)))
    }

    @Test
    fun tooSlowStartsAgain() {
        assertNull(type(listOf(up, up, down, down, left, right, left, right), step = 2000))
    }

    @Test
    fun ignoredKeysDoNotBreakIt() {
        assertEquals("corners", type(listOf(down, ok, left, up, right, ok, up, left)))
    }
}
