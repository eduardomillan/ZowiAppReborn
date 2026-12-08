package edu.millanet.zowi.utils

import edu.millanet.zowi.api.Log

/**
 * Platform-agnostic logging facade. Delegates to [edu.millanet.zowi.api.Log.delegate].
 * This is the Kotlin equivalent of the Java Grove class.
 */
object Grove {
    @JvmStatic fun d(message: String, vararg args: Any) = Log.d(message, *args)
    @JvmStatic fun d(t: Throwable, message: String, vararg args: Any) = Log.d(t, message, *args)
    @JvmStatic fun e(message: String, vararg args: Any) = Log.e(message, *args)
    @JvmStatic fun e(t: Throwable, message: String, vararg args: Any) = Log.e(t, message, *args)
    @JvmStatic fun i(message: String, vararg args: Any) = Log.i(message, *args)
    @JvmStatic fun w(message: String, vararg args: Any) = Log.w(message, *args)
}
