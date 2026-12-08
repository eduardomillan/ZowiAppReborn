package edu.millanet.zowi.api

import io.reactivex.Single

interface SessionController {
    fun loadActiveZowiDeviceAddress(): String?
    fun loadActiveZowiName(): String
    fun loadDefaultZowiName(): String
    fun hasDismissedWizard(): Boolean
    /** El usuario desconectó el robot a mano: no reconectar solo al cambiar de pantalla. Solo en memoria. */
    fun isManuallyDisconnected(): Boolean = false
    fun setManuallyDisconnected(disconnected: Boolean) {}
    fun resetActiveZowi()
    fun saveActiveZowiDeviceAddress(address: String)
    fun saveActiveZowiName(name: String)
    fun saveWizardDismissed(dismissed: Boolean)
}
