package edu.millanet.zowi.protocol

/**
 * Un mensaje robot -> app ya interpretado.
 *
 * Forma con marco (firmware actual), `legacy == false`:
 *  - `&&A%%`       -> cmd 'A', value "", hasValue false (ack de recepción)
 *  - `&&F%%`       -> cmd 'F', value "", hasValue false (ack final)
 *  - `&&E Zowi%%`  -> cmd 'E', value "Zowi", hasValue true (nombre)
 *
 * Forma antigua por líneas (firmware viejo), `legacy == true`:
 *  - `N Rebecowi`  -> cmd 'N', value "Rebecowi" (nombre)
 *  - `U App_v2`    -> cmd 'U', value "App_v2" (id del programa)
 *  - `B 85.0`      -> cmd 'B', value "85.0" (batería)
 *
 * Las letras se solapan entre ambas formas con distinto significado: una 'N' antigua es el
 * nombre y una 'N' con marco es el nivel de ruido (igual que en el firmware).
 */
data class RobotMessage(
    val cmd: Char,
    val value: String = "",
    val hasValue: Boolean = false,
    val legacy: Boolean = false
) {
    /** Texto que se entrega al resto de la app: "A", "F", "E Zowi"; las líneas antiguas, tal cual. */
    fun toPayload(): String = when {
        legacy -> "$cmd $value"
        hasValue -> "$cmd $value"
        else -> cmd.toString()
    }
}

/**
 * Inverso del `ZowiSerialCommand` del firmware. Port del `MessageParser` de ZowiDesktop
 * (`src/core/src/message_parser.cpp`), con los mismos casos de prueba.
 *
 * Se le pasan los trozos tal como llegan del Bluetooth ([feed]); las tramas completas pasan
 * a ser [RobotMessage] y las incompletas se conservan hasta que llegue su terminador, así
 * que el corte entre dos lecturas nunca parte un mensaje.
 *
 *  - Tramas con marco: `&&...%%`, aunque no lleven salto de línea (`&&A%%&&F%%`).
 *  - Líneas antiguas: todo hasta '\n' (se tolera un '\r' antes).
 *  - Espacios y saltos de línea entre mensajes se ignoran; una línea que no parece
 *    `<cmd> <valor>` se descarta.
 *  - Válvula de seguridad: si se acumulan más de [MAX_PENDING_CHARS] sin terminador (flujo roto),
 *    se descarta el búfer.
 *
 * No es seguro entre hilos: úsese desde uno solo (o sincronizando por fuera).
 */
class MessageParser {
    private val buffer = StringBuilder()
    private val pending = ArrayList<RobotMessage>()

    fun feed(chunk: String) {
        buffer.append(chunk)
        extract()
    }

    /** Devuelve los mensajes interpretados hasta ahora (en orden de llegada) y los vacía. */
    fun drain(): List<RobotMessage> {
        val out = ArrayList(pending)
        pending.clear()
        return out
    }

    /** Verdadero si no hay mensajes esperando ni una trama a medias. */
    fun idle(): Boolean = buffer.isEmpty() && pending.isEmpty()

    /** Descarta la trama a medias y los mensajes pendientes (al (re)conectar). */
    fun reset() {
        buffer.setLength(0)
        pending.clear()
    }

    private fun extract() {
        while (true) {
            var start = 0
            while (start < buffer.length && buffer[start] in WHITESPACE) start++
            if (start == buffer.length) {
                buffer.setLength(0)
                break
            }
            if (start > 0) buffer.delete(0, start)

            if (buffer.startsWith(PREFIX)) {
                val end = buffer.indexOf(TERMINATOR)
                if (end < 0) break // trama incompleta: esperar
                parseRobotToken(buffer.substring(0, end))?.let { pending.add(it) }
                buffer.delete(0, end + TERMINATOR.length)
                continue
            }

            val nl = buffer.indexOf("\n")
            if (nl < 0) break // línea incompleta: esperar
            parseRobotToken(buffer.substring(0, nl))?.let { pending.add(it) }
            buffer.delete(0, nl + 1)
        }

        // Flujo roto o basura que nunca termina: descartar para resincronizar en la siguiente trama.
        if (buffer.length > MAX_PENDING_CHARS) buffer.setLength(0)
    }

    companion object {
        const val PREFIX = "&&"
        const val TERMINATOR = "%%"
        const val MAX_PENDING_CHARS = 4096
        private val WHITESPACE = charArrayOf(' ', '\t', '\r', '\n')

        /**
         * Interpreta un token ya delimitado: el cuerpo de una trama `&&<cmd>[ <valor>]` (sin el
         * terminador) o una línea antigua `<cmd> <valor>`. Devuelve null si no está bien formado.
         */
        @JvmStatic
        fun parseRobotToken(token: String): RobotMessage? {
            val t = token.filter { it != '\r' && it != '\n' }

            if (t.length >= 3 && t.startsWith(PREFIX)) {
                val cmd = t[2]
                return if (t.length > 3 && t[3] == ' ') {
                    RobotMessage(cmd, t.substring(4), hasValue = true, legacy = false)
                } else {
                    RobotMessage(cmd, "", hasValue = false, legacy = false)
                }
            }

            if (t.length > 2 && t[1] == ' ') {
                return RobotMessage(t[0], t.substring(2), hasValue = true, legacy = true)
            }
            return null
        }
    }
}
