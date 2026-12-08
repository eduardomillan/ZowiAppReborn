package edu.millanet.zowi.api

import io.reactivex.Single

interface AppController {
    fun getDaysOfUse(): Single<Int>
    fun isFirstUsage(): Single<Boolean>
    fun logAppStarted(): Single<Unit>
    fun resetAppLogs(): Single<Unit>
}
