package edu.millanet.zowi.usecases

import edu.millanet.zowi.api.BTConnectionController
import edu.millanet.zowi.models.commands.Command
import edu.millanet.zowi.protocol.WireEncoder
import edu.millanet.zowi.utils.Grove
import io.reactivex.Completable

class SendCommandToZowiInteractorImpl @JvmOverloads constructor(
    private val btConnectionController: BTConnectionController,
    private val encoder: WireEncoder = WireEncoder.KOTLIN
) : SendCommandToZowiInteractor {

    override fun sendCommandToZowi(command: Command): Completable {
        return Completable.fromAction {
            val wire = encoder.encode(command)
            btConnectionController.sendMessage(wire)
            Grove.d("Message sent: ${wire.trim()}")
        }
    }
}
