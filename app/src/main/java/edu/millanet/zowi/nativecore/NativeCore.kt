package edu.millanet.zowi.nativecore

/**
 * Puerta al núcleo C++ de ZowiDesktop (`native/ZowiDesktop/src/core`) por JNI.
 *
 * Prueba de concepto de la etapa F1.1 de `.local/MIGRATION_PLAN.md`: solo dos funciones del
 * núcleo. No lleva lógica: cada llamada se traduce tal cual a C++ (ver `native/jni/zowi_jni.cpp`).
 */
object NativeCore {
    init {
        System.loadLibrary("zowi_jni")
    }

    /** `zowi::makeCommand`: "<cmd> [args]\r". */
    external fun makeCommand(cmd: Char, args: String): String

    /** `zowi::commandMouth`: orden para dibujar una boca (matriz de 5×6 bits en un número). */
    external fun commandMouth(matrix: Long): String

    /** Compilador y estándar de C++ con los que se compiló la biblioteca. */
    external fun buildInfo(): String

    /** Kotlin -> UTF-8 -> Kotlin, por las conversiones de la capa JNI (solo para tests). */
    external fun utf8RoundTrip(text: String): String

    // --- `zowi::robot_commands` (F1.3). Funciones puras: se pueden llamar desde cualquier hilo.
    // Devuelven el texto del cable, o null si el núcleo no tiene esa orden. ---

    /** Movimiento por el nombre de la función de Desktop sin «command» (`WalkForward`, `Swing`...). */
    external fun movement(name: String, speedMs: Int): String?
    /** Gesto: 0 = Happy ... 12 = Fail. */
    external fun gesture(index: Int): String?
    /** Boca por su `zowi::MouthId` (0 = Zero ... 30 = Angry). */
    external fun mouthById(id: Int): String?
    /** Boca dibujada: "0101..." (hasta 32 dígitos). */
    external fun mouthFromBinary(bits: String): String?
    external fun stop(): String?
    external fun tone(hz: Int, ms: Int): String?
    external fun setTrims(yl: Int, yr: Int, rl: Int, rr: Int): String?
    external fun servoAt(yl: Int, yr: Int, rl: Int, rr: Int): String?
}
