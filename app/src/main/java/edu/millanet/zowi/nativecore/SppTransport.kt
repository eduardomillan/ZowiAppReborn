package edu.millanet.zowi.nativecore

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import java.io.IOException
import java.util.UUID

/**
 * Bluetooth Classic SPP (RFCOMM, UUID 00001101-...) para el robot: la implementación Android de
 * `zowi::BluetoothApi` (decisión de arquitectura 3 del plan: el Bluetooth se queda en el lado Android).
 *
 * Los permisos (`BLUETOOTH_CONNECT`/`BLUETOOTH_SCAN` o ubicación) los pide la actividad con
 * `BluetoothPermissions`; aquí solo se comprueban. Los datos viajan como bytes en Latin-1.
 *
 * Estado: compila; **no está probado con un robot real** (el criterio de salida de F1.2 lo exige).
 */
@SuppressLint("MissingPermission")
class SppTransport(private val context: Context) : Transport {

    /** Avisos hacia quien posee el enlace; se llaman desde hilos de Bluetooth. */
    interface Events {
        fun onDeviceFound(name: String, address: String, rssi: Int) {}
        fun onScanFinished() {}
        fun onData(data: String) {}
        fun onConnectionChanged(connected: Boolean) {}
        fun onError(message: String) {}
    }

    @Volatile var events: Events? = null

    private val adapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var socket: BluetoothSocket? = null
    @Volatile private var error = ""
    @Volatile private var lastAddress: String? = null
    @Volatile private var autoReconnect = false
    @Volatile private var reconnectMs = 3000
    @Volatile private var userDisconnect = false
    private var receiverRegistered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            when (intent.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val d: BluetoothDevice = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE) ?: return
                    val rssi = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE).toInt()
                    events?.onDeviceFound(d.name ?: "", d.address, rssi)
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> events?.onScanFinished()
            }
        }
    }

    override fun initialize(): Boolean = adapter != null
    override fun isAdapterAvailable(): Boolean = adapter != null

    override fun startDiscovery() {
        val a = adapter ?: return
        if (!receiverRegistered) {
            context.registerReceiver(receiver, IntentFilter().apply {
                addAction(BluetoothDevice.ACTION_FOUND)
                addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            })
            receiverRegistered = true
        }
        if (a.isDiscovering) a.cancelDiscovery()
        if (!a.startDiscovery()) fail("No se pudo empezar la búsqueda")
    }

    override fun stopDiscovery() {
        adapter?.takeIf { it.isDiscovering }?.cancelDiscovery()
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(receiver) }
            receiverRegistered = false
        }
    }

    override fun connect(address: String): Boolean {
        val a = adapter ?: return false
        if (!BluetoothAdapter.checkBluetoothAddress(address)) { fail("Dirección no válida"); return false }
        lastAddress = address
        userDisconnect = false
        Thread({ open(a.getRemoteDevice(address)) }, "zowi-spp-connect").start()
        return true
    }

    private fun open(device: BluetoothDevice) {
        try {
            adapter?.cancelDiscovery()
            val s = device.createRfcommSocketToServiceRecord(SPP_UUID)
            s.connect()
            socket = s
            events?.onConnectionChanged(true)
            read(s)
        } catch (e: IOException) {
            fail("No fue posible conectar: ${e.message}")
            close()
            events?.onConnectionChanged(false)
            scheduleReconnect()
        }
    }

    private fun read(s: BluetoothSocket) {
        val buf = ByteArray(256)
        try {
            while (true) {
                val n = s.inputStream.read(buf)
                if (n < 0) break
                events?.onData(String(buf, 0, n, Charsets.ISO_8859_1))
            }
        } catch (_: IOException) {
            // el socket se cerró o se perdió el enlace
        }
        if (socket === s) {
            close()
            events?.onConnectionChanged(false)
            if (!userDisconnect) fail("Se perdió la conexión con el dispositivo")
            scheduleReconnect()
        }
    }

    private fun scheduleReconnect() {
        val addr = lastAddress ?: return
        if (autoReconnect && !userDisconnect) main.postDelayed({ if (!isConnected()) connect(addr) }, reconnectMs.toLong())
    }

    override fun disconnect() {
        userDisconnect = true
        val was = socket != null
        close()
        if (was) events?.onConnectionChanged(false)
    }

    private fun close() {
        val s = socket
        socket = null
        runCatching { s?.close() }
    }

    override fun send(data: String): Boolean {
        val s = socket ?: return false
        return try {
            synchronized(s) { s.outputStream.write(data.toByteArray(Charsets.ISO_8859_1)); s.outputStream.flush() }
            true
        } catch (e: IOException) {
            fail("No se pudo enviar: ${e.message}")
            false
        }
    }

    override fun isConnected(): Boolean = socket?.isConnected == true
    override fun lastError(): String = error

    override fun setAutoReconnect(enabled: Boolean, intervalMs: Int) {
        autoReconnect = enabled
        reconnectMs = intervalMs
    }

    override fun unpair(address: String) {
        val a = adapter ?: return
        val ok = runCatching {
            val d = a.getRemoteDevice(address)
            d.javaClass.getMethod("removeBond").invoke(d) as Boolean
        }.getOrDefault(false)
        if (!ok) fail("No se pudo olvidar el dispositivo")
    }

    private fun fail(message: String) {
        error = message
        events?.onError(message)
    }

    private companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }
}
