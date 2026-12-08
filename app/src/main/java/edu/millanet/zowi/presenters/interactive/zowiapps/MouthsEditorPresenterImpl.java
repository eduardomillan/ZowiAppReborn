package edu.millanet.zowi.presenters.interactive.zowiapps;

import edu.millanet.zowi.api.BTConnectionController;
import edu.millanet.zowi.api.SessionController;
import edu.millanet.zowi.models.commands.LedCommand;
import edu.millanet.zowi.presenters.interactive.InteractiveBasePresenterImpl;
import edu.millanet.zowi.subscribers.CommandSingleSubscriber;
import edu.millanet.zowi.usecases.CheckInstalledZowiAppInteractor;
import edu.millanet.zowi.usecases.ConnectToZowiInteractor;
import edu.millanet.zowi.usecases.MeasureZowiBatteryLevelInteractor;
import edu.millanet.zowi.usecases.SendAppToZowiInteractor;
import edu.millanet.zowi.usecases.SendCommandToZowiInteractor;
import edu.millanet.zowi.views.interactive.zowiapps.MouthsEditorView;
import edu.millanet.zowi.wireframes.zowiapps.MouthsEditorWireframe;
import io.reactivex.Scheduler;

public class MouthsEditorPresenterImpl extends InteractiveBasePresenterImpl<MouthsEditorView, MouthsEditorWireframe> implements MouthsEditorPresenter {
    private SendCommandToZowiInteractor sendCommandToZowiInteractor;

    public MouthsEditorPresenterImpl(SessionController sessionController, BTConnectionController connectionController, ConnectToZowiInteractor connectToZowiInteractor, MeasureZowiBatteryLevelInteractor measureZowiBatteryLevelInteractor, CheckInstalledZowiAppInteractor checkInstalledZowiAppInteractor, SendAppToZowiInteractor sendAppToZowiInteractor, SendCommandToZowiInteractor sendCommandToZowiInteractor, String factoryFirmwarePath, Scheduler uiScheduler) {
        super(sessionController, connectionController, connectToZowiInteractor, measureZowiBatteryLevelInteractor, checkInstalledZowiAppInteractor, sendAppToZowiInteractor, factoryFirmwarePath, uiScheduler);
        this.sendCommandToZowiInteractor = sendCommandToZowiInteractor;
    }

    @Override
    public void homeButtonPressed() {
        ((MouthsEditorWireframe) getWireframe()).presentHome();
    }

    @Override
    public void helpButtonPressed() {
        ((MouthsEditorView) getView()).showHelp();
    }

    @Override
    public void sendLedMouth(String binaryMouthRepresentation) {
        this.sendCommandToZowiInteractor.sendCommandToZowi(new LedCommand(binaryMouthRepresentation)).subscribe(new CommandSingleSubscriber());
    }
}
