package com.bq.zowi.usecases

import com.bq.zowi.models.Achievement
import io.reactivex.Maybe

interface CheckAchievementAndUnlockItInteractor {
    fun checkAchievementAndUnlockIt(achievementId: Achievement.Id): Maybe<Achievement>
}
