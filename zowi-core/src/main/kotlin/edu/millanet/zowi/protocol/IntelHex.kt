package edu.millanet.zowi.protocol

import java.io.IOException

/** Trozo contiguo de memoria flash: dirección en bytes y datos. */
class FlashChunk(val address: Int, val data: ByteArray)

/**
 * Lector de ficheros Intel HEX (port de `parseIntelHex` / `buildFlashPages` de ZowiDesktop,
 * `src/firmware/src/stk500v1.cpp`). Verifica el checksum de cada registro de datos y conserva
 * las direcciones reales, partiendo en las lagunas para escribir cada trozo en su sitio.
 */
object IntelHex {

    class FormatException(message: String) : IOException(message)

    private class Record(val address: Int, val data: ByteArray)

    /** Devuelve los datos del fichero troceados en páginas de como máximo [pageSize] bytes. */
    @JvmStatic
    fun pages(hex: ByteArray, pageSize: Int = 128): List<FlashChunk> =
        buildPages(parse(String(hex, Charsets.US_ASCII)), pageSize)

    private fun nibble(c: Char): Int = when (c) {
        in '0'..'9' -> c - '0'
        in 'a'..'f' -> c - 'a' + 10
        in 'A'..'F' -> c - 'A' + 10
        else -> -1
    }

    private fun byteAt(line: String, pos: Int): Int {
        if (pos + 2 > line.length) return -1
        val hi = nibble(line[pos])
        val lo = nibble(line[pos + 1])
        return if (hi < 0 || lo < 0) -1 else (hi shl 4) or lo
    }

    private fun parse(text: String): List<Record> {
        val records = ArrayList<Record>()
        var linearBase = 0
        var segmentBase = 0

        for (raw in text.lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty() || line[0] != ':') continue

            val count = byteAt(line, 1)
            val addrHi = byteAt(line, 3)
            val addrLo = byteAt(line, 5)
            val type = byteAt(line, 7)
            if (count < 0 || addrHi < 0 || addrLo < 0 || type < 0) {
                throw FormatException("Línea HEX mal formada: $line")
            }
            val address = ((addrHi shl 8) or addrLo) + linearBase + segmentBase

            when (type) {
                0 -> {
                    val data = ByteArray(count)
                    var sum = count + addrHi + addrLo + type
                    for (i in 0 until count) {
                        val v = byteAt(line, 9 + i * 2)
                        if (v < 0) throw FormatException("Datos HEX mal formados: $line")
                        data[i] = v.toByte()
                        sum += v
                    }
                    val checksum = byteAt(line, 9 + count * 2)
                    if (checksum < 0 || ((sum + checksum) and 0xFF) != 0) {
                        throw FormatException("Checksum HEX incorrecto: $line")
                    }
                    records.add(Record(address, data))
                }
                1 -> return records // fin de fichero
                2 -> {
                    val hi = byteAt(line, 9)
                    val lo = byteAt(line, 11)
                    if (hi < 0 || lo < 0) throw FormatException("Registro HEX 02 mal formado: $line")
                    segmentBase = ((hi shl 8) or lo) * 16
                }
                4 -> {
                    val hi = byteAt(line, 9)
                    val lo = byteAt(line, 11)
                    if (hi < 0 || lo < 0) throw FormatException("Registro HEX 04 mal formado: $line")
                    linearBase = ((hi shl 8) or lo) shl 16
                }
                // 3 y 5 (dirección de arranque): se ignoran
            }
        }
        return records
    }

    private fun buildPages(records: List<Record>, pageSize: Int): List<FlashChunk> {
        val pages = ArrayList<FlashChunk>()
        var current = java.io.ByteArrayOutputStream()
        var currentAddress = 0

        fun flush() {
            if (current.size() > 0) pages.add(FlashChunk(currentAddress, current.toByteArray()))
            current = java.io.ByteArrayOutputStream()
        }

        for (record in records) {
            if (record.data.isEmpty()) continue
            var offset = 0
            while (offset < record.data.size) {
                val address = record.address + offset
                if (current.size() == 0) {
                    currentAddress = address
                } else if (address != currentAddress + current.size()) {
                    flush()
                    currentAddress = address
                }
                var room = pageSize - current.size()
                if (room == 0) {
                    flush()
                    currentAddress = address
                    room = pageSize
                }
                val take = minOf(record.data.size - offset, room)
                current.write(record.data, offset, take)
                offset += take
            }
        }
        flush()
        return pages
    }
}
