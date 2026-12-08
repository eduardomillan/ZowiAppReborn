package edu.millanet.zowi.api

import io.reactivex.Observable
import io.reactivex.Single

interface BTAdapterController {
    class BluetoothNotDisabledException : IllegalStateException()
    class BluetoothNotEnabledException : IllegalStateException()

    fun disableBluetooth(): Single<Unit>
    fun enableBluetooth(): Single<Unit>
    fun getRemoteDevice(address: String): DeviceHandle
    fun startBTDiscovery(): Observable<DeviceHandle>
    fun stopBTDiscovery()

    /** Dispositivos ya emparejados con el sistema (vacío si la plataforma no lo soporta). */
    fun getBondedDevices(): List<DeviceHandle> = emptyList()

    /**
     * Asegura que el dispositivo esté emparejado con el sistema. Devuelve el PIN que funcionó
     * (vacío si ya lo estaba o la plataforma no necesita emparejar). Falla si ningún PIN sirve.
     */
    /** false si el sistema ya no tiene emparejado ese dispositivo (p. ej. se "olvidó" en Ajustes). */
    fun isBonded(address: String): Boolean = true

    fun ensurePaired(address: String): Single<String> = Single.just("")
}
