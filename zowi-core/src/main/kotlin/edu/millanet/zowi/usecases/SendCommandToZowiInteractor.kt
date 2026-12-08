package edu.millanet.zowi.usecases

import edu.millanet.zowi.models.commands.Command
import io.reactivex.Completable

interface SendCommandToZowiInteractor {
    fun sendCommandToZowi(command: Command): Completable
}
