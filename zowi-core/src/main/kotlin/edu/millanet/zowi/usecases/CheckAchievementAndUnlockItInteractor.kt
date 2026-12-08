package edu.millanet.zowi.usecases

import edu.millanet.zowi.models.Achievement
import io.reactivex.Maybe

interface CheckAchievementAndUnlockItInteractor {
    fun checkAchievementAndUnlockIt(achievementId: Achievement.Id): Maybe<Achievement>
}
