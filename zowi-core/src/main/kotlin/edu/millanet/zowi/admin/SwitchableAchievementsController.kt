package edu.millanet.zowi.admin

import edu.millanet.zowi.api.AchievementsController
import edu.millanet.zowi.models.Achievement
import io.reactivex.Single

/**
 * [AchievementsController] que respeta los [AdminSwitches]. Lo usan las pantallas que **bloquean** contenido
 * y las que **ganan** logros; la pantalla de Logros usa el almacén real para enseñar lo que de verdad se ha
 * ganado.
 */
class SwitchableAchievementsController(
    private val delegate: AchievementsController,
    private val switches: AdminSwitches = AdminSwitches.current,
) : AchievementsController {

    /** Lo usan las comprobaciones de bloqueo: con el contenido abierto, todo aparece desbloqueado. */
    override fun getAchievementsList(): Single<ArrayList<Achievement>> =
        if (switches.contentOpen) delegate.getAchievementsList().map { list -> ArrayList(list.map { it.copy(unlocked = true) }) }
        else delegate.getAchievementsList()

    /**
     * Lo usa quien gana logros (`CheckAchievementAndUnlockItInteractor`): con la capa apagada aparece ya
     * ganado, así que no se registra, no se avisa y el robot no lo celebra. Con solo el bloqueo apagado se
     * siguen ganando.
     */
    override fun getAchievement(id: Achievement.Id): Single<Achievement> =
        if (!switches.layerEnabled) delegate.getAchievement(id).map { it.copy(unlocked = true) }
        else delegate.getAchievement(id)

    override fun resetAchievementsList() = delegate.resetAchievementsList()
    override fun unlockAchievement(id: Achievement.Id): Single<Achievement> = delegate.unlockAchievement(id)
    override fun unlockAllAchievements(): Single<Unit> = delegate.unlockAllAchievements()
}
