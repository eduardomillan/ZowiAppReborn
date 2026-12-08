package edu.millanet.zowi.protocol

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

class Stk500Exception(message: String) : IOException(message)

/**
 * Cargador STK500v1 / Optiboot: programa un fichero Intel HEX en la flash del robot.
 *
 * Es el flujo que sigue ZowiDesktop (`src/firmware/src/stk500v1.cpp`):
 * `STK_GET_SYNC` -> `STK_ENTER_PROGMODE` -> por cada página de 128 bytes `STK_LOAD_ADDRESS` +
 * `STK_PROG_PAGE` -> `STK_LEAVE_PROGMODE` (el bootloader arranca entonces el programa nuevo).
 *
 * El robot ya debe estar en su bootloader: el reset lo dispara el pin STATE del módulo Bluetooth
 * al abrirse la conexión SPP, por lo que la primera sincronización tiene que llegar enseguida
 * (el bootloader espera ~1 s). No envía ninguna secuencia de reset por software.
 *
 * Solo hace falta que [input] soporte `available()` (los sockets Bluetooth y los flujos en
 * tubería lo hacen); la lectura se hace por sondeo con tiempo máximo.
 */
class Stk500Uploader(
    private val input: InputStream,
    private val output: OutputStream,
    private val timeouts: Timeouts = Timeouts(),
    private val pageSize: Int = 128,
    private val sleep: (Long) -> Unit = { Thread.sleep(it) },
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    data class Timeouts(
        val syncMs: Long = 1500,
        val syncRetryDelayMs: Long = 100,
        val commandMs: Long = 1500,
        val pageMs: Long = 3000
    )

    /**
     * Programa [hex]. [onProgress] recibe el porcentaje (0-100) tras cada página.
     * @throws Stk500Exception si no sincroniza, no entra en modo programación o falla una página
     * @throws IntelHex.FormatException si el fichero HEX no es válido
     */
    fun upload(hex: ByteArray, onProgress: (Int) -> Unit = {}) {
        val pages = IntelHex.pages(hex, pageSize)
        if (pages.isEmpty()) throw Stk500Exception("El fichero HEX no tiene datos")
        val total = pages.sumOf { it.data.size }

        sync()
        enterProgramMode()

        var written = 0
        onProgress(0)
        for (page in pages) {
            programPage(page)
            written += page.data.size
            onProgress(if (total == 0) 100 else (100L * written / total).toInt())
        }

        // Si no contesta, el bootloader suele haber arrancado ya el programa: no es un error.
        for (attempt in 0 until 3) {
            if (command(byteArrayOf(STK_LEAVE_PROGMODE, CRC_EOP), timeouts.commandMs)) break
        }
    }

    private fun sync() {
        repeat(SYNC_ATTEMPTS) {
            if (command(byteArrayOf(STK_GET_SYNC, CRC_EOP), timeouts.syncMs)) {
                // Respuestas atrasadas de intentos anteriores desalinearían las siguientes.
                sleep(50)
                drain()
                return
            }
            sleep(timeouts.syncRetryDelayMs)
        }
        throw Stk500Exception("No se pudo sincronizar con el bootloader")
    }

    private fun enterProgramMode() {
        repeat(ENTER_PROGMODE_ATTEMPTS) {
            if (command(byteArrayOf(STK_ENTER_PROGMODE, CRC_EOP), timeouts.commandMs)) return
        }
        throw Stk500Exception("No se pudo entrar en modo programación")
    }

    private fun programPage(page: FlashChunk) {
        var lastError = ""
        repeat(PAGE_ATTEMPTS) {
            val wordAddress = page.address / 2
            val load = byteArrayOf(
                STK_LOAD_ADDRESS,
                (wordAddress and 0xFF).toByte(),
                ((wordAddress shr 8) and 0xFF).toByte(),
                CRC_EOP
            )
            if (!command(load, timeouts.commandMs)) {
                lastError = "no se pudo cargar la dirección 0x${page.address.toString(16)}"
                return@repeat
            }
            val body = ByteArray(page.data.size + 5)
            body[0] = STK_PROG_PAGE
            body[1] = ((page.data.size shr 8) and 0xFF).toByte()
            body[2] = (page.data.size and 0xFF).toByte()
            body[3] = MEMTYPE_FLASH
            System.arraycopy(page.data, 0, body, 4, page.data.size)
            body[body.size - 1] = CRC_EOP
            if (command(body, timeouts.pageMs)) return
            lastError = "falló la página en 0x${page.address.toString(16)}"
        }
        throw Stk500Exception("Error al programar: $lastError")
    }

    private fun command(bytes: ByteArray, timeoutMs: Long): Boolean {
        try {
            output.write(bytes)
            output.flush()
        } catch (e: IOException) {
            throw Stk500Exception("Error de escritura: ${e.message}")
        }
        return readReply(timeoutMs)
    }

    /** Espera INSYNC (0x14) seguido de OK (0x10), ignorando bytes sueltos antes del INSYNC. */
    private fun readReply(timeoutMs: Long): Boolean {
        val deadline = clock() + timeoutMs
        var gotSync = false
        val buffer = ByteArray(64)
        while (clock() < deadline) {
            val available = try {
                input.available()
            } catch (e: IOException) {
                throw Stk500Exception("Error de lectura: ${e.message}")
            }
            if (available <= 0) {
                sleep(2)
                continue
            }
            val read = try {
                input.read(buffer, 0, minOf(available, buffer.size))
            } catch (e: IOException) {
                throw Stk500Exception("Error de lectura: ${e.message}")
            }
            for (i in 0 until read) {
                val b = buffer[i]
                if (!gotSync) {
                    if (b == STK_INSYNC) gotSync = true
                } else {
                    return b == STK_OK
                }
            }
        }
        return false
    }

    private fun drain() {
        val buffer = ByteArray(64)
        while (try { input.available() } catch (e: IOException) { 0 } > 0) {
            input.read(buffer)
        }
    }

    companion object {
        const val STK_GET_SYNC: Byte = 0x30
        const val STK_ENTER_PROGMODE: Byte = 0x50
        const val STK_LEAVE_PROGMODE: Byte = 0x51
        const val STK_LOAD_ADDRESS: Byte = 0x55
        const val STK_PROG_PAGE: Byte = 0x64
        const val STK_INSYNC: Byte = 0x14
        const val STK_OK: Byte = 0x10
        const val CRC_EOP: Byte = 0x20
        const val MEMTYPE_FLASH: Byte = 'F'.code.toByte()

        private const val SYNC_ATTEMPTS = 10
        private const val ENTER_PROGMODE_ATTEMPTS = 5
        private const val PAGE_ATTEMPTS = 3
    }
}
