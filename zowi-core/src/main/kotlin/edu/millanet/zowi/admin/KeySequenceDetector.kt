package edu.millanet.zowi.admin

/**
 * Reconoce secuencias de teclas (por ejemplo, las flechas del mando de una Smart TV). Se le pasa cada tecla
 * pulsada con [feed] y devuelve el nombre de la secuencia que acaba de completarse, o null. Las teclas que no
 * forman parte de ninguna secuencia no la rompen si llegan entre medias solo cuando son [ignoredKeys]; las
 * demás la reinician. Tiene un tiempo máximo entre teclas.
 */
class KeySequenceDetector(
    private val sequences: Map<String, List<Int>>,
    private val maxGapMs: Long = 1500,
    private val ignoredKeys: Set<Int> = emptySet(),
) {
    private val buffer = ArrayDeque<Int>()
    private var lastMs = Long.MIN_VALUE
    private val longest = sequences.values.maxOfOrNull { it.size } ?: 0

    fun feed(key: Int, nowMs: Long): String? {
        if (key in ignoredKeys) return null
        if (lastMs != Long.MIN_VALUE && nowMs - lastMs > maxGapMs) buffer.clear()
        lastMs = nowMs
        buffer.addLast(key)
        while (buffer.size > longest) buffer.removeFirst()
        for ((name, seq) in sequences) {
            if (buffer.size >= seq.size && buffer.toList().takeLast(seq.size) == seq) {
                buffer.clear()
                return name
            }
        }
        return null
    }

    fun reset() { buffer.clear(); lastMs = Long.MIN_VALUE }
}
