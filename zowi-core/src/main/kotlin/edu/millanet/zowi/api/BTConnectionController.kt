package edu.millanet.zowi.api

import io.reactivex.Observable
import io.reactivex.Single
import java.io.InputStream
import java.io.OutputStream

interface BTConnectionController {
    fun connect(device: DeviceHandle, duplex: Boolean): Single<Unit>
    fun enabledReadingIncomingData()
    fun getBTInputStream(): InputStream
    fun getBTOutputStream(): OutputStream
    fun getConnectionStatusObservable(): Observable<Int>
    fun getReceivedMessageObservable(): Observable<String>
    fun isConnected(): Boolean
    fun isSendingHexToZowi(): Boolean

    /**
     * Marca que se está instalando un programa en el robot. Mientras dure, los presenters no
     * reconectan ni piden datos (ver [isSendingHexToZowi]). Debe ponerse a true ANTES de cerrar la
     * conexión para que nadie la reabra, y a false al terminar (con éxito o con error).
     */
    fun setFirmwareInstallInProgress(inProgress: Boolean)

    fun sendHexToZowi(inputStream: InputStream): Observable<Int>
    fun sendMessage(message: String)
    fun stopConnection()
}
