package com.bq.zowi.adapters

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.Context
import com.bq.zowi.api.BTAdapterController
import com.bq.zowi.api.DeviceHandle
import io.reactivex.Observable
import io.reactivex.Single
import io.reactivex.android.schedulers.AndroidSchedulers

class AndroidBtAdapterController(
    private val context: Context,
    private val btAdapter: BluetoothAdapter
) : BTAdapterController {

    @Suppress("UNCHECKED_CAST")
    override fun disableBluetooth(): Single<Unit> {
        return Single.fromCallable {
            @Suppress("DEPRECATION")
            btAdapter.disable()
            Unit
        }.subscribeOn(AndroidSchedulers.mainThread())
    }

    @Suppress("UNCHECKED_CAST")
    override fun enableBluetooth(): Single<Unit> {
        return Single.fromCallable {
            if (!btAdapter.isEnabled()) {
                // Desde Android 13 enable() siempre devuelve false: la activación la
                // pide la Activity con ACTION_REQUEST_ENABLE. Esperamos a que se active.
                @Suppress("DEPRECATION")
                btAdapter.enable()
                var waited = 0
                while (!btAdapter.isEnabled() && waited < 15000) {
                    Thread.sleep(250)
                    waited += 250
                }
                if (!btAdapter.isEnabled()) {
                    throw IllegalStateException("Bluetooth is disabled")
                }
            }
            Unit
        }.subscribeOn(AndroidSchedulers.mainThread())
    }

    override fun getRemoteDevice(address: String): DeviceHandle {
        val device = btAdapter.getRemoteDevice(address)
        return DeviceHandle(name = safeName(device), address = device.address)
    }

    override fun startBTDiscovery(): Observable<DeviceHandle> {
        return Observable.create { emitter ->
            val receiver = object : android.content.BroadcastReceiver() {
                override fun onReceive(ctx: Context, intent: android.content.Intent) {
                    when (intent.action) {
                        BluetoothDevice.ACTION_FOUND -> {
                            val device = if (android.os.Build.VERSION.SDK_INT >= 33) {
                                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                            } else {
                                @Suppress("DEPRECATION")
                                intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE)
                            }
                            if (device != null) {
                                emitter.onNext(DeviceHandle(name = safeName(device), address = device.address))
                            }
                        }
                        BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                            emitter.onComplete()
                        }
                    }
                }
            }

            val filter = android.content.IntentFilter().apply {
                addAction(BluetoothDevice.ACTION_FOUND)
                addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            }
            context.registerReceiver(receiver, filter)
            btAdapter.startDiscovery()

            emitter.setCancellable {
                try {
                    context.unregisterReceiver(receiver)
                    btAdapter.cancelDiscovery()
                } catch (e: Exception) {
                    // receiver may already be unregistered
                }
            }
        }
    }

    override fun stopBTDiscovery() {
        try {
            btAdapter.cancelDiscovery()
        } catch (e: SecurityException) {
            // permiso BLUETOOTH_SCAN revocado
        }
    }

    // BluetoothDevice.getName() exige BLUETOOTH_CONNECT en Android 12+ y puede ser null.
    private fun safeName(device: BluetoothDevice): String {
        return try {
            device.name ?: ""
        } catch (e: SecurityException) {
            ""
        }
    }
}
