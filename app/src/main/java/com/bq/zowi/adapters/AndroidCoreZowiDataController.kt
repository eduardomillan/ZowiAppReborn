package com.bq.zowi.adapters

import com.bq.zowi.api.BTConnectionController
import com.bq.zowi.api.ZowiDataController
import com.bq.zowi.utils.Grove
import io.reactivex.Single
import io.reactivex.disposables.Disposable
import io.reactivex.subjects.BehaviorSubject

class AndroidCoreZowiDataController(
    private val connectionController: BTConnectionController
) : ZowiDataController {

    private val nameSubject = BehaviorSubject.create<String>()
    private val appIdSubject = BehaviorSubject.create<String>()
    private val batterySubject = BehaviorSubject.create<Float>()
    private val distanceSubject = BehaviorSubject.create<Int>()
    private val noiseSubject = BehaviorSubject.create<Int>()

    private var disposable: Disposable? = null

    private companion object {
        val FRAME = Regex("&&([^%&]+)%%")
    }

    init {
        disposable = connectionController.getReceivedMessageObservable()
            .subscribe { message -> parseMessage(message) }
    }

    /**
     * Protocolo original del Zowi: cada respuesta es "&&<letra> <valor>%%" (el marco puede
     * faltar). Letras: B batería, D distancia, E nombre, I id del programa instalado, N ruido.
     */
    private fun parseMessage(message: String) {
        Grove.d("Received from Zowi: $message")
        val framed = FRAME.findAll(message).map { it.groupValues[1] }.toList()
        for (body in if (framed.isEmpty()) listOf(message.trim()) else framed) {
            try {
                parseBody(body)
            } catch (e: Exception) {
                Grove.d(e, "Failed to parse message: $body")
            }
        }
    }

    private fun parseBody(body: String) {
        if (body.length < 2) return
        val value = body.substring(1).trim()
        if (value.isEmpty()) return
        when (body[0]) {
            'E' -> nameSubject.onNext(value)
            'I' -> appIdSubject.onNext(value)
            'B' -> value.toFloatOrNull()?.let { batterySubject.onNext(it) }
            'D' -> value.toIntOrNull()?.let { distanceSubject.onNext(it) }
            'N' -> value.toIntOrNull()?.let { noiseSubject.onNext(it) }
        }
    }

    override fun getBatteryLevel(): Single<Float> {
        connectionController.sendMessage("B\r\n")
        return batterySubject.firstOrError()
    }

    override fun getDistanceLevel(): Single<Int> {
        connectionController.sendMessage("D\r\n")
        return distanceSubject.firstOrError()
    }

    override fun getNoiseLevel(): Single<Int> {
        connectionController.sendMessage("N\r\n")
        return noiseSubject.firstOrError()
    }

    override fun getZowiAppId(): Single<String> {
        connectionController.sendMessage("I\r\n")
        return appIdSubject.firstOrError()
    }

    override fun getZowiName(): Single<String> {
        connectionController.sendMessage("E\r\n")
        return nameSubject.firstOrError()
    }

    override fun waitForBatteryLevelReception(): Single<Float> = batterySubject.firstOrError()
    override fun waitForDistanceLevelReception(): Single<Int> = distanceSubject.firstOrError()
    override fun waitForNoiseLevelReception(): Single<Int> = noiseSubject.firstOrError()
    override fun waitForZowiAppIdReception(): Single<String> = appIdSubject.firstOrError()
    override fun waitForZowiNameReception(): Single<String> = nameSubject.firstOrError()

    fun dispose() {
        disposable?.dispose()
    }
}
