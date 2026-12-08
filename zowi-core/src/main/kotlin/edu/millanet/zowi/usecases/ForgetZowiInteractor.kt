package edu.millanet.zowi.usecases

import io.reactivex.Completable

interface ForgetZowiInteractor {
    fun forgetZowi(): Completable
}
