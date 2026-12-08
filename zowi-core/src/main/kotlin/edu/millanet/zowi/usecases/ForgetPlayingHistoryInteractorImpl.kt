package edu.millanet.zowi.usecases

import edu.millanet.zowi.api.AchievementsController
import edu.millanet.zowi.api.AppController
import edu.millanet.zowi.api.GameController
import edu.millanet.zowi.api.ProjectController
import edu.millanet.zowi.api.RankingController
import io.reactivex.Completable

class ForgetPlayingHistoryInteractorImpl(
    private val projectController: ProjectController,
    private val appController: AppController,
    private val gameController: GameController,
    private val rankingController: RankingController,
    private val achievementsController: AchievementsController
) : ForgetPlayingHistoryInteractor {

    override fun forgetPlayingHistory(): Completable {
        return projectController.resetAllProjects()
            .ignoreElement()
            .andThen(appController.resetAppLogs().ignoreElement())
            .andThen(gameController.resetGamesProgress().ignoreElement())
            .andThen(rankingController.resetAllRankings().ignoreElement())
            .andThen(Completable.fromAction {
                achievementsController.resetAchievementsList()
            })
    }
}
