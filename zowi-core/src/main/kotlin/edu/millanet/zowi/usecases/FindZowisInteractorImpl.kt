package edu.millanet.zowi.usecases

import edu.millanet.zowi.api.BTAdapterController
import edu.millanet.zowi.api.DeviceHandle
import edu.millanet.zowi.utils.Grove
import io.reactivex.Observable
import io.reactivex.Single
import java.util.concurrent.TimeUnit

class FindZowisInteractorImpl(
    private val btAdapterController: BTAdapterController
) : FindZowisInteractor {

    override fun findZowis(): Single<DeviceHandle> {
        return btAdapterController.enableBluetooth()
            .flatMapObservable { btAdapterController.startBTDiscovery() }
            .filter { device ->
                if (device.address.isEmpty()) return@filter false
                val deviceName = device.name
                val deviceAddress = device.address
                Grove.d("Device found! name=$deviceName address=$deviceAddress")
                isZowi(device)
            }
            .firstOrError()
    }

    override fun findAllZowis(): Single<List<DeviceHandle>> {
        val bonded = Observable.fromIterable(btAdapterController.getBondedDevices())
        return btAdapterController.enableBluetooth()
            .flatMapObservable {
                val nearby = btAdapterController.startBTDiscovery()
                    .filter { it.address.isNotEmpty() && isZowi(it) }
                    // Tras el primer Zowi seguimos escuchando unos segundos por si hay más.
                    .publish { shared ->
                        shared.takeUntil(shared.take(1).delay(GRACE_SECONDS, TimeUnit.SECONDS))
                    }
                Observable.concat(bonded.filter { isZowi(it) }, nearby)
            }
            .distinct { it.address }
            .toList()
            .map { list ->
                if (list.isEmpty()) throw NoSuchElementException("No Zowi found")
                list
            }
    }

    private fun isZowi(device: DeviceHandle): Boolean {
        val isZowiName = device.name?.startsWith("Zowi", ignoreCase = true) == true
        val isZowiMac = device.address.startsWith("B4:9D:0B:3")
        return isZowiName || isZowiMac
    }

    private companion object {
        const val GRACE_SECONDS = 4L
    }

    override fun stopFindingZowis() {
        btAdapterController.stopBTDiscovery()
    }
}
