package edu.millanet.zowi.usecases

import edu.millanet.zowi.api.AssetController
import edu.millanet.zowi.api.BTConnectionController
import edu.millanet.zowi.api.KitonNetworkController
import edu.millanet.zowi.api.SessionController
import edu.millanet.zowi.api.ZowiDataController
import io.reactivex.Completable
import io.reactivex.Observable
import io.reactivex.Single
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.InOrder
import org.mockito.Mockito.inOrder
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import edu.millanet.zowi.models.networkModels.KitonIsAliveResponseNetworkModel
import java.io.ByteArrayInputStream

/** Orden de la secuencia de instalación de un programa en el robot (ver SendAppToZowiInteractorImpl). */
class SendAppToZowiInteractorTest {

    private val connect = mock(ConnectToZowiInteractor::class.java)
    private val bt = mock(BTConnectionController::class.java)
    private val assets = mock(AssetController::class.java)
    private val session = mock(SessionController::class.java)
    private val data = mock(ZowiDataController::class.java)
    private val kiton = object : KitonNetworkController {
        override fun sendIsAliveToKiton(macAddress: String, zowiAppId: String?) =
            Single.never<KitonIsAliveResponseNetworkModel>()
    }
    private val address = "AA:BB:CC:DD:EE:FF"
    private val hexStream = ByteArrayInputStream(ByteArray(4))

    private fun interactor(announceMs: Long = 100, askMs: Long = 100) =
        SendAppToZowiInteractorImpl(connect, bt, assets, session, data, kiton, 5, announceMs, askMs)

    private fun prepare(upload: Observable<Int>) {
        `when`(session.loadActiveZowiDeviceAddress()).thenReturn(address)
        `when`(assets.openAsset("fw.hex")).thenReturn(hexStream)
        `when`(connect.connectToZowi(address, false)).thenReturn(Completable.complete())
        `when`(bt.sendHexToZowi(hexStream)).thenReturn(upload)
    }

    @Test
    fun releasesTheConnectionReconnectsWithoutReaderUploadsAndWaitsForTheNewProgram() {
        prepare(Observable.just(40, 99, 100))
        `when`(data.waitForNewZowiAppId()).thenReturn(Single.just("ZOWI_BASE_v2"))

        val values = interactor().sendAppToZowi("fw.hex").toList().blockingGet()

        assertEquals(100, values.last())
        val order: InOrder = inOrder(bt, connect, data)
        order.verify(bt).setFirmwareInstallInProgress(true)
        order.verify(bt).stopConnection()
        order.verify(connect).connectToZowi(address, false)
        order.verify(bt).sendHexToZowi(hexStream)
        order.verify(data).waitForNewZowiAppId()
        order.verify(bt).enabledReadingIncomingData()
        verify(bt).setFirmwareInstallInProgress(false)
    }

    @Test
    fun asksTheRobotWhenTheNewProgramDoesNotAnnounceItself() {
        prepare(Observable.just(100))
        `when`(data.waitForNewZowiAppId()).thenReturn(Single.never())
        `when`(data.getZowiAppId()).thenReturn(Single.just("ZOWI_Alarm_v2"))

        val values = interactor().sendAppToZowi("fw.hex").toList().blockingGet()

        assertEquals(100, values.last())
        verify(data).getZowiAppId()
    }

    @Test
    fun failsWhenTheRobotNeverIdentifiesItselfAndStillReleasesTheInstallFlag() {
        prepare(Observable.just(100))
        `when`(data.waitForNewZowiAppId()).thenReturn(Single.never())
        `when`(data.getZowiAppId()).thenReturn(Single.never())

        val result = runCatching { interactor().sendAppToZowi("fw.hex").toList().blockingGet() }.exceptionOrNull()

        assertTrue(result.toString(), result is IllegalStateException || result?.cause is IllegalStateException)
        verify(bt).setFirmwareInstallInProgress(false)
    }

    @Test
    fun failsAndReleasesTheFlagWhenTheUploadFails() {
        prepare(Observable.error(java.io.IOException("sin bootloader")))

        val error = runCatching {
            interactor().sendAppToZowi("fw.hex").toList().blockingGet()
        }.exceptionOrNull()

        assertTrue(error.toString(), error is java.io.IOException || error?.cause is java.io.IOException)
        verify(bt).setFirmwareInstallInProgress(false)
        verify(data, never()).waitForNewZowiAppId()
        verify(bt, never()).enabledReadingIncomingData()
    }
}
