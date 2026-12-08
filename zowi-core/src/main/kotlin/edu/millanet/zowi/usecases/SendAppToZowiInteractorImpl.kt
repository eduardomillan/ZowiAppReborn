package edu.millanet.zowi.usecases

import edu.millanet.zowi.api.AssetController
import edu.millanet.zowi.api.BTConnectionController
import edu.millanet.zowi.api.KitonNetworkController
import edu.millanet.zowi.api.SessionController
import edu.millanet.zowi.api.ZowiDataController
import edu.millanet.zowi.utils.Grove
import io.reactivex.Completable
import io.reactivex.Observable
import io.reactivex.Single
import io.reactivex.schedulers.Schedulers
import java.util.concurrent.TimeUnit

class SendAppToZowiInteractorImpl(
    private val connectToZowiInteractor: ConnectToZowiInteractor,
    private val btConnectionController: BTConnectionController,
    private val assetController: AssetController,
    private val sessionController: SessionController,
    private val zowiDataController: ZowiDataController,
    private val kitonNetworkController: KitonNetworkController,
    private val reconnectPauseMs: Long = RECONNECT_PAUSE_MS,
    private val announceWaitMs: Long = ANNOUNCE_WAIT_MS,
    private val askWaitMs: Long = ASK_WAIT_MS
) : SendAppToZowiInteractor {

    /**
     * Secuencia (la misma que ZowiDesktop para Bluetooth):
     *  1. marcar "instalando" y soltar la conexión actual (así nadie la reabre);
     *  2. esperar [RECONNECT_PAUSE_MS] y abrir una conexión NUEVA sin lector: el pin STATE del
     *     módulo Bluetooth resetea al robot al conectarse y lo deja en su bootloader (~1 s);
     *  3. subir el programa por STK500v1;
     *  4. leer otra vez del robot y esperar a que se identifique con un id NUEVO (el programa
     *     recién instalado ha arrancado). Si no lo anuncia solo, se le pregunta.
     */
    override fun sendAppToZowi(appHexPath: String): Observable<Int> {
        val activeZowiAddress = sessionController.loadActiveZowiDeviceAddress() ?: ""
        return getHexInputStream(appHexPath)
            .flatMapObservable { hexInputStream ->
                Completable.fromAction {
                    btConnectionController.setFirmwareInstallInProgress(true)
                    btConnectionController.stopConnection()
                }
                    .delay(reconnectPauseMs, TimeUnit.MILLISECONDS)
                    .andThen(Completable.defer { connectToZowiInteractor.connectToZowi(activeZowiAddress, false) })
                    .andThen(Observable.just(0))
                    .concatWith(
                        Observable.defer { btConnectionController.sendHexToZowi(hexInputStream) }
                            .subscribeOn(Schedulers.io())
                    )
                    .concatWith(Observable.defer { waitForNewProgram(activeZowiAddress) })
            }
            .doFinally { btConnectionController.setFirmwareInstallInProgress(false) }
    }

    private fun waitForNewProgram(activeZowiAddress: String): Observable<Int> {
        // Antes de leer: así no se confunde con el id del programa anterior.
        val announced = zowiDataController.waitForNewZowiAppId()
        btConnectionController.enabledReadingIncomingData()
        Grove.d("Send HEX to Zowi process complete. Waiting for the new ZowiAppId.")
        return announced
            .timeout(announceWaitMs, TimeUnit.MILLISECONDS, Single.defer {
                Grove.d("The new program did not announce itself. Asking for its ZowiAppId.")
                zowiDataController.getZowiAppId()
                    .timeout(askWaitMs, TimeUnit.MILLISECONDS, Single.create<String> { emitter ->
                        Grove.d("No installed ZowiAppId received after sending HEX to Zowi.")
                        sendHitToKiton(activeZowiAddress, null)
                        emitter.onError(IllegalStateException("No FW ID is returned from Zowi after programming."))
                    })
            })
            .toObservable()
            .flatMap { installedZowiAppId ->
                Grove.d("A valid ZowiAppId received after sending HEX to Zowi: $installedZowiAppId. Success!")
                sendHitToKiton(activeZowiAddress, installedZowiAppId)
                Observable.just(100)
            }
    }

    private fun getHexInputStream(hexPath: String): Single<java.io.InputStream> {
        return Single.create { emitter ->
            try {
                val inputStream = assetController.openAsset(hexPath)
                emitter.onSuccess(inputStream)
            } catch (e: Exception) {
                e.printStackTrace()
                emitter.onError(e)
            }
        }
    }

    private fun sendHitToKiton(activeZowiAddress: String, zowiAppId: String?) {
        kitonNetworkController.sendIsAliveToKiton(activeZowiAddress, zowiAppId)
            .subscribeOn(Schedulers.io())
            .subscribe(
                { Grove.d("Kiton answered: $it") },
                { Grove.d(it, "Kiton isAlive error") }
            )
    }

    companion object {
        const val RECONNECT_PAUSE_MS = 800L
        const val ANNOUNCE_WAIT_MS = 3000L
        const val ASK_WAIT_MS = 6000L
    }
}
