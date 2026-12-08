package edu.millanet.zowi.usecases

import edu.millanet.zowi.api.BTConnectionController
import edu.millanet.zowi.models.commands.StopCommand
import edu.millanet.zowi.protocol.WireEncoder
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify

/** La costura de F1.3: lo que sale al robot es lo que diga el codificador inyectado. */
class SendCommandToZowiInteractorTest {

    @Test
    fun usesTheKotlinEncodingByDefault() {
        val bt = mock(BTConnectionController::class.java)
        SendCommandToZowiInteractorImpl(bt).sendCommandToZowi(StopCommand()).blockingAwait()
        verify(bt).sendMessage("S\r\n")
    }

    @Test
    fun sendsWhatTheInjectedEncoderSays() {
        val bt = mock(BTConnectionController::class.java)
        SendCommandToZowiInteractorImpl(bt, WireEncoder { "S\r" }).sendCommandToZowi(StopCommand()).blockingAwait()
        verify(bt).sendMessage("S\r")
    }
}
