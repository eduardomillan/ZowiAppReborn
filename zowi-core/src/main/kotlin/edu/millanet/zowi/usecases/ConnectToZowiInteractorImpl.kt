package edu.millanet.zowi.usecases

import edu.millanet.zowi.api.BTAdapterController
import edu.millanet.zowi.api.BTConnectionController
import edu.millanet.zowi.api.KitonNetworkController
import edu.millanet.zowi.api.ZowiDataController
import edu.millanet.zowi.models.ConnectionSuccessData
import edu.millanet.zowi.rx.RetryWithDelay
import edu.millanet.zowi.utils.Grove
import io.reactivex.Completable
import io.reactivex.Maybe
import io.reactivex.Observable
import io.reactivex.Single
import io.reactivex.schedulers.Schedulers
import java.util.concurrent.TimeUnit

class ConnectToZowiInteractorImpl(
    private val btConnectionController: BTConnectionController,
    private val btAdapterController: BTAdapterController,
    private val zowiDataController: ZowiDataController,
    private val kitonNetworkController: KitonNetworkController
) : ConnectToZowiInteractor {

    override fun connectToZowiAndRetrieveData(deviceAddress: String): Maybe<ConnectionSuccessData> {
        return connectToZowi(deviceAddress, true)
            .andThen(
                Single.zip(
                    zowiDataController.waitForZowiNameReception(),
                    zowiDataController.waitForZowiAppIdReception(),
                    zowiDataController.waitForBatteryLevelReception()
                ) { name, appId, battery ->
                    ConnectionSuccessData(name, appId, battery)
                }
                // Conectado pero el robot no ha contestado a tiempo: Maybe vacío.
                .toMaybe()
                .timeout(3000L, TimeUnit.MILLISECONDS, Maybe.empty<ConnectionSuccessData>())
            )
            .doOnSuccess { data ->
                kitonNetworkController.sendIsAliveToKiton(deviceAddress, data.zowiAppId)
                    .subscribeOn(Schedulers.io())
                    .subscribe(
                        { Grove.d("Kiton answered: $it") },
                        { Grove.d(it, "Kiton isAlive error") }
                    )
            }
    }

    override fun connectToZowi(deviceAddress: String, duplex: Boolean): Completable {
        // El emparejamiento (PIN) se hace una sola vez y fuera de los reintentos de conexión.
        return btAdapterController.enableBluetooth()
            .flatMap { btAdapterController.ensurePaired(deviceAddress) }
            .flatMapCompletable { pin ->
                if (pin.isNotEmpty()) Grove.d("Paired with Zowi using PIN $pin")
                connectWithRetries(deviceAddress, duplex)
            }
    }

    private fun connectWithRetries(deviceAddress: String, duplex: Boolean): Completable {
        val alreadyTriedDisablingBluetooth = booleanArrayOf(false)
        return btAdapterController.enableBluetooth()
            .flatMap {
                Grove.d("Bluetooth enabled. Start connecting.")
                btConnectionController.connect(
                    btAdapterController.getRemoteDevice(deviceAddress),
                    duplex
                )
            }
            .toObservable()
            .retryWhen(RetryWithDelay(3, 1000))
            .retryWhen { observable ->
                observable.flatMap { throwable ->
                    if (!alreadyTriedDisablingBluetooth[0]) {
                        alreadyTriedDisablingBluetooth[0] = true
                        Grove.d(throwable, "ConnectToZowi error. Retried several times and still failing. Trying disabling and re-enabling bluetooth.")
                        btAdapterController.disableBluetooth().toObservable()
                    } else {
                        Grove.d(throwable, "Already tried disabling and re-enabling bluetooth. Nothing else to do. Just fail.")
                        Observable.error<Any>(throwable)
                    }
                }
            }
            .ignoreElements()
    }

    override fun isZowiStillPaired(deviceAddress: String): Boolean =
        btAdapterController.isBonded(deviceAddress)

    override fun disconnectFromZowi(deviceAddress: String): Completable {
        return Completable.fromAction {
            btConnectionController.stopConnection()
        }.andThen(Completable.timer(1000L, TimeUnit.MILLISECONDS))
    }
}
