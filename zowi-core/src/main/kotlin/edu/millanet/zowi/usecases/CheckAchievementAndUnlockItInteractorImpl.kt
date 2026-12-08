package edu.millanet.zowi.usecases

import edu.millanet.zowi.api.AchievementsController
import edu.millanet.zowi.models.Achievement
import edu.millanet.zowi.models.commands.AnimationCommand
import edu.millanet.zowi.models.commands.Command
import io.reactivex.Maybe

class CheckAchievementAndUnlockItInteractorImpl(
    private val achievementsController: AchievementsController,
    private val sendCommandToZowiInteractor: SendCommandToZowiInteractor
) : CheckAchievementAndUnlockItInteractor {

    override fun checkAchievementAndUnlockIt(achievementId: Achievement.Id): Maybe<Achievement> {
        return achievementsController.getAchievement(achievementId)
            .flatMapMaybe { achievement ->
                if (achievement.unlocked) {
                    Maybe.empty<Achievement>()
                } else {
                    sendCommandToZowiInteractor.sendCommandToZowi(
                        AnimationCommand(Command.Action.VICTORY)
                    ).subscribe(object : io.reactivex.CompletableObserver {
                        override fun onSubscribe(d: io.reactivex.disposables.Disposable) {}
                        override fun onComplete() {}
                        override fun onError(e: Throwable) {
                            edu.millanet.zowi.utils.Grove.d("Send COMMAND to Zowi ERROR! ${e.message}")
                        }
                    })
                    achievementsController.unlockAchievement(achievementId).toMaybe()
                }
            }
    }
}
