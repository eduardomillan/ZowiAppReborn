package edu.millanet.zowi.admin

import edu.millanet.zowi.api.ProjectController
import edu.millanet.zowi.models.Project
import io.reactivex.Single

/** [ProjectController] que respeta [AdminSwitches.quizWait]: apagado, ningún cuestionario está ni queda bloqueado. */
class SwitchableProjectController(
    private val delegate: ProjectController,
    private val switches: AdminSwitches = AdminSwitches.current,
) : ProjectController {

    override fun blockProjectQuiz(projectId: String): Single<Unit> =
        if (switches.quizWait) delegate.blockProjectQuiz(projectId) else Single.just(Unit)

    override fun isProjectQuizBlocked(projectId: String): Single<Long> =
        if (switches.quizWait) delegate.isProjectQuizBlocked(projectId) else Single.just(-1L)

    override fun getProject(projectId: String): Single<Project> = delegate.getProject(projectId)
    override fun getProjectIsCompleted(projectId: String): Single<Boolean> = delegate.getProjectIsCompleted(projectId)
    override fun resetAllProjects(): Single<Unit> = delegate.resetAllProjects()
    override fun setProjectCompleted(projectId: String): Single<Unit> = delegate.setProjectCompleted(projectId)
}
