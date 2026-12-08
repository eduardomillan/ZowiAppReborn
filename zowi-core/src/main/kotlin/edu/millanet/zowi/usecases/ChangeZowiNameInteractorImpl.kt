package edu.millanet.zowi.usecases

import edu.millanet.zowi.models.ZowiName
import edu.millanet.zowi.models.commands.NameSetCommand
import io.reactivex.Completable

class ChangeZowiNameInteractorImpl(
    private val sendCommandToZowiInteractor: SendCommandToZowiInteractor
) : ChangeZowiNameInteractor {

    override fun changeZowiName(name: String): Completable {
        return sendCommandToZowiInteractor.sendCommandToZowi(NameSetCommand(name))
    }

    override fun resetZowiNameToFactory(): Completable {
        return sendCommandToZowiInteractor.sendCommandToZowi(NameSetCommand(ZowiName.getFactoryName()))
    }
}
