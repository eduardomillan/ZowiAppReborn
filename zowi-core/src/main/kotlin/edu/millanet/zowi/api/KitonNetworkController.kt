package edu.millanet.zowi.api

import edu.millanet.zowi.models.networkModels.KitonIsAliveResponseNetworkModel
import io.reactivex.Single

interface KitonNetworkController {
    fun sendIsAliveToKiton(macAddress: String, zowiAppId: String?): Single<KitonIsAliveResponseNetworkModel>
}
