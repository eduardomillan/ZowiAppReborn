package com.bq.zowi.usecases

import com.bq.zowi.api.DeviceHandle
import io.reactivex.Single

interface FindZowisInteractor {
    fun findZowis(): Single<DeviceHandle>

    /**
     * Busca durante unos segundos y devuelve TODOS los Zowi (emparejados y cercanos), sin
     * repetidos, para que el usuario elija. Falla con NoSuchElementException si no hay ninguno.
     */
    fun findAllZowis(): Single<List<DeviceHandle>>
    fun stopFindingZowis()
}
