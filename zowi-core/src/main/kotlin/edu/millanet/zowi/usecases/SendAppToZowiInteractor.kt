package edu.millanet.zowi.usecases

import io.reactivex.Observable

interface SendAppToZowiInteractor {
    fun sendAppToZowi(appHexPath: String): Observable<Int>
}
