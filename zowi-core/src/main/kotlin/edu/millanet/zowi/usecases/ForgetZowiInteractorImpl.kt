package edu.millanet.zowi.usecases

import edu.millanet.zowi.api.BTConnectionController
import edu.millanet.zowi.api.SessionController
import io.reactivex.Completable

class ForgetZowiInteractorImpl(
    private val changeZowiNameInteractor: ChangeZowiNameInteractor,
    private val sessionController: SessionController,
    private val connectionController: BTConnectionController
) : ForgetZowiInteractor {

    override fun forgetZowi(): Completable {
        return changeZowiNameInteractor.resetZowiNameToFactory()
            // Si el robot está apagado o desconectado, olvidarlo debe funcionar igualmente.
            .onErrorComplete()
            .andThen(Completable.fromAction {
                sessionController.resetActiveZowi()
                connectionController.stopConnection()
            })
    }
}
