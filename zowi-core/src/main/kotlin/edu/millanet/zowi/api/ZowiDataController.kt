package edu.millanet.zowi.api

import io.reactivex.Single

interface ZowiDataController {
    fun getBatteryLevel(): Single<Float>
    fun getDistanceLevel(): Single<Int>
    fun getNoiseLevel(): Single<Int>
    fun getZowiAppId(): Single<String>
    fun getZowiName(): Single<String>
    fun waitForBatteryLevelReception(): Single<Float>
    fun waitForDistanceLevelReception(): Single<Int>
    fun waitForNoiseLevelReception(): Single<Int>
    fun waitForZowiAppIdReception(): Single<String>

    /**
     * Como [waitForZowiAppIdReception], pero ignora el id que ya estuviera en memoria: espera
     * uno NUEVO. Hay que llamarlo antes de empezar a leer del robot. Sirve para comprobar que
     * tras instalar un programa el robot ha arrancado y se identifica.
     */
    fun waitForNewZowiAppId(): Single<String>
    fun waitForZowiNameReception(): Single<String>
}
