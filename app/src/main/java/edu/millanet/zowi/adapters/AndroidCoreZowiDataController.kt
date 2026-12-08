package edu.millanet.zowi.adapters

import edu.millanet.zowi.api.BTConnectionController
import edu.millanet.zowi.api.ZowiDataController
import edu.millanet.zowi.utils.Grove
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

    /**
     * Los subjects guardan el último valor (para quien se suscribe tarde, p. ej. tras conectar).
     * Pero una petición explícita debe devolver la RESPUESTA a esa petición, no el valor viejo:
     * si ya hay valor se salta ese y se espera el siguiente (decidido antes de enviar la petición).
     */
    private fun <T : Any> request(subject: BehaviorSubject<T>, message: String): Single<T> {
        val alreadyHasValue = subject.hasValue()
        connectionController.sendMessage(message)
        return subject.skip(if (alreadyHasValue) 1 else 0).firstOrError()
    }

    override fun getBatteryLevel(): Single<Float> = request(batterySubject, "B\r\n")

    override fun getDistanceLevel(): Single<Int> = request(distanceSubject, "D\r\n")

    override fun getNoiseLevel(): Single<Int> = request(noiseSubject, "N\r\n")

    override fun getZowiAppId(): Single<String> = request(appIdSubject, "I\r\n")

    override fun getZowiName(): Single<String> = request(nameSubject, "E\r\n")

    override fun waitForBatteryLevelReception(): Single<Float> = batterySubject.firstOrError()
    override fun waitForDistanceLevelReception(): Single<Int> = distanceSubject.firstOrError()
    override fun waitForNoiseLevelReception(): Single<Int> = noiseSubject.firstOrError()
    override fun waitForZowiAppIdReception(): Single<String> = appIdSubject.firstOrError()
    override fun waitForNewZowiAppId(): Single<String> =
        appIdSubject.skip(if (appIdSubject.hasValue()) 1 else 0).firstOrError()
    override fun waitForZowiNameReception(): Single<String> = nameSubject.firstOrError()

    fun dispose() {
        disposable?.dispose()
    }
}
