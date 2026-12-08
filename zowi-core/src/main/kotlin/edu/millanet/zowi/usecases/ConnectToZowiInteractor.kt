package edu.millanet.zowi.usecases

import edu.millanet.zowi.models.ConnectionSuccessData
import io.reactivex.Completable
import io.reactivex.Maybe

interface ConnectToZowiInteractor {
    fun connectToZowi(deviceAddress: String, duplex: Boolean): Completable
    fun connectToZowiAndRetrieveData(deviceAddress: String): Maybe<ConnectionSuccessData>
    /** false si el usuario olvidó el Zowi en los ajustes Bluetooth del sistema. */
    fun isZowiStillPaired(deviceAddress: String): Boolean = true
    fun disconnectFromZowi(deviceAddress: String): Completable
}
