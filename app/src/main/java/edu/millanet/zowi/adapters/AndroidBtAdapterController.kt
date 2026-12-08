package edu.millanet.zowi.adapters

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.Context
import edu.millanet.zowi.api.BTAdapterController
import edu.millanet.zowi.api.DeviceHandle
import edu.millanet.zowi.utils.Grove
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import io.reactivex.Observable
import io.reactivex.Single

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
        }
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
        }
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

    override fun isBonded(address: String): Boolean {
        return try {
            btAdapter.getRemoteDevice(address).bondState == BluetoothDevice.BOND_BONDED
        } catch (e: SecurityException) {
            true // sin permiso no podemos saberlo: no echamos al usuario del asistente
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    override fun getBondedDevices(): List<DeviceHandle> {
        return try {
            btAdapter.bondedDevices.map { DeviceHandle(name = safeName(it), address = it.address) }
        } catch (e: SecurityException) {
            emptyList()
        }
    }

    /**
     * Empareja con el Zowi sin pedir el PIN al usuario. La app inicia el emparejamiento
     * (createBond) y contesta ella misma a la petición de PIN del sistema con cada candidato,
     * empezando por el último que funcionó. Si todos fallan, lanza una excepción.
     */
    override fun ensurePaired(address: String): Single<String> {
        return Single.fromCallable {
            val device = btAdapter.getRemoteDevice(address)
            if (device.bondState == BluetoothDevice.BOND_BONDED) {
                return@fromCallable ""
            }
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val remembered = prefs.getString(PREF_PIN, null)
            val candidates = (listOfNotNull(remembered) + CANDIDATE_PINS).distinct()
            for (pin in candidates) {
                Grove.d("Pairing with $address, trying PIN $pin")
                if (tryPair(device, pin)) {
                    prefs.edit().putString(PREF_PIN, pin).apply()
                    return@fromCallable pin
                }
            }
            throw IllegalStateException("Pairing failed with every known PIN")
        }
    }

    private fun tryPair(device: BluetoothDevice, pin: String): Boolean {
        val finished = CountDownLatch(1)
        var bonded = false
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: android.content.Intent) {
                val dev = intent.getParcelableCompat(BluetoothDevice.EXTRA_DEVICE) ?: return
                if (dev.address != device.address) return
                when (intent.action) {
                    BluetoothDevice.ACTION_PAIRING_REQUEST -> {
                        val variant = intent.getIntExtra(BluetoothDevice.EXTRA_PAIRING_VARIANT, -1)
                        if (variant == BluetoothDevice.PAIRING_VARIANT_PIN) {
                            try {
                                dev.setPin(pin.toByteArray())
                                // Evita que el sistema muestre además su propio diálogo.
                                abortBroadcast()
                            } catch (e: SecurityException) {
                                Grove.d(e, "setPin denied")
                            }
                        }
                    }
                    BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                        when (intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, -1)) {
                            BluetoothDevice.BOND_BONDED -> { bonded = true; finished.countDown() }
                            BluetoothDevice.BOND_NONE -> finished.countDown()
                        }
                    }
                }
            }
        }
        val filter = android.content.IntentFilter().apply {
            priority = android.content.IntentFilter.SYSTEM_HIGH_PRIORITY
            addAction(BluetoothDevice.ACTION_PAIRING_REQUEST)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        }
        androidx.core.content.ContextCompat.registerReceiver(
            context, receiver, filter, androidx.core.content.ContextCompat.RECEIVER_EXPORTED)
        try {
            btAdapter.cancelDiscovery()
            if (!device.createBond()) {
                return device.bondState == BluetoothDevice.BOND_BONDED
            }
            finished.await(PAIRING_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            return bonded || device.bondState == BluetoothDevice.BOND_BONDED
        } finally {
            context.unregisterReceiver(receiver)
        }
    }

    private fun android.content.Intent.getParcelableCompat(name: String): BluetoothDevice? {
        return if (android.os.Build.VERSION.SDK_INT >= 33) {
            getParcelableExtra(name, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            getParcelableExtra(name)
        }
    }

    private companion object {
        const val PREFS = "zowi_bluetooth"
        const val PREF_PIN = "pairing_pin"
        const val PAIRING_TIMEOUT_SECONDS = 25L
        // PIN por defecto de los módulos HC-05/HC-06 que llevan los Zowi, y otros habituales.
        val CANDIDATE_PINS = listOf("1234", "0000", "1111", "4321")
    }
}
