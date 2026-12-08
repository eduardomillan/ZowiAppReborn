package edu.millanet.zowi.usecases

import edu.millanet.zowi.api.BTConnectionController
import edu.millanet.zowi.models.commands.Command
import edu.millanet.zowi.utils.Grove
import io.reactivex.Completable

class SendCommandToZowiInteractorImpl(
    private val btConnectionController: BTConnectionController
) : SendCommandToZowiInteractor {

    override fun sendCommandToZowi(command: Command): Completable {
        return Completable.fromAction {
            btConnectionController.sendMessage(command.getCommandValue())
            Grove.d("Message sent: ${command.getCommandValue()}")
        }
    }
}
