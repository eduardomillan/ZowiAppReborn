package edu.millanet.zowi.adapters

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothSocket
import android.content.Context
import edu.millanet.zowi.api.BTConnectionController
import edu.millanet.zowi.api.DeviceHandle
import edu.millanet.zowi.protocol.MessageParser
import edu.millanet.zowi.protocol.Stk500Uploader
import edu.millanet.zowi.utils.Grove
import io.reactivex.Observable
import io.reactivex.Single
import io.reactivex.subjects.BehaviorSubject
import io.reactivex.subjects.PublishSubject
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

class AndroidBtConnectionController(
    private val context: Context,
    private val btAdapter: BluetoothAdapter
) : BTConnectionController {

    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805f9b34fb")
    }

    private var socket: BluetoothSocket? = null
    private var connected = false
    @Volatile private var sendingHex = false
    private val connectionSubject = BehaviorSubject.createDefault(0)
    private val messageSubject = PublishSubject.create<String>()
    private var readerThread: Thread? = null

    @Suppress("UNCHECKED_CAST")
    override fun connect(device: DeviceHandle, duplex: Boolean): Single<Unit> {
        return Single.fromCallable {
            val btDevice = btAdapter.getRemoteDevice(device.address)
            // Con el discovery activo connect() es lento o falla.
            btAdapter.cancelDiscovery()
            // El módulo del robot solo admite una conexión: cerrar la anterior si seguía abierta.
            try {
                socket?.close()
            } catch (e: IOException) {
                Grove.d(e, "Error closing previous socket")
            }
            val sppSocket = btDevice.createRfcommSocketToServiceRecord(SPP_UUID)
            sppSocket.connect()

            socket = sppSocket
            connected = true
            connectionSubject.onNext(2)

            if (duplex) {
                startReading()
            }

            Grove.d("Connected to ${device.address}")
            Unit
        }
    }

    override fun enabledReadingIncomingData() {
        startReading()
    }

    override fun getBTInputStream(): InputStream {
        return socket?.inputStream ?: throw IllegalStateException("Not connected")
    }

    override fun getBTOutputStream(): OutputStream {
        return socket?.outputStream ?: throw IllegalStateException("Not connected")
    }

    override fun getConnectionStatusObservable(): Observable<Int> = connectionSubject

    override fun getReceivedMessageObservable(): Observable<String> = messageSubject

    override fun isConnected(): Boolean = connected

    override fun isSendingHexToZowi(): Boolean = sendingHex

    /**
     * Programa el robot por STK500v1 / Optiboot (igual que ZowiDesktop). El robot debe estar ya
     * en su bootloader: lo deja así la conexión nueva sin lector (`duplex = false`), porque el
     * pin STATE del módulo Bluetooth lo resetea al abrirse la conexión. La marca de "instalando"
     * la gestiona quien llama ([setFirmwareInstallInProgress]).
     */
    override fun sendHexToZowi(inputStream: InputStream): Observable<Int> {
        return Observable.create { emitter ->
            try {
                val hex = inputStream.readBytes()
                val uploader = Stk500Uploader(getBTInputStream(), getBTOutputStream())
                uploader.upload(hex) { percent ->
                    if (!emitter.isDisposed) emitter.onNext(percent.coerceAtMost(99))
                }
                emitter.onNext(100)
                emitter.onComplete()
            } catch (e: Exception) {
                Grove.d(e, "Firmware upload failed")
                if (!emitter.isDisposed) emitter.onError(e)
            }
        }
    }

    override fun setFirmwareInstallInProgress(inProgress: Boolean) {
        sendingHex = inProgress
    }

    override fun sendMessage(message: String) {
        val output = getBTOutputStream()
        output.write(message.toByteArray())
        output.flush()
    }

    override fun stopConnection() {
        readerThread?.interrupt()
        readerThread = null
        try {
            socket?.close()
        } catch (e: IOException) {
            Grove.d(e, "Error closing socket")
        }
        socket = null
        connected = false
        connectionSubject.onNext(0)
    }

    private fun startReading() {
        if (readerThread?.isAlive == true) return

        readerThread = Thread {
            try {
                val input = getBTInputStream()
                val buffer = ByteArray(1024)
                // Mismo parser que ZowiDesktop: tramas "&&...%%" y líneas antiguas, aunque lleguen partidas.
                val parser = MessageParser()

                while (!Thread.currentThread().isInterrupted && connected) {
                    val bytesRead = input.read(buffer)
                    if (bytesRead > 0) {
                        parser.feed(String(buffer, 0, bytesRead))
                        for (message in parser.drain()) {
                            messageSubject.onNext(message.toPayload())
                        }
                    }
                }
            } catch (e: Exception) {
                if (connected) {
                    Grove.d(e, "BT read error")
                }
            }
        }.apply {
            isDaemon = true
            name = "zowi-bt-reader"
            start()
        }
    }
}
