package edu.millanet.zowi.presenters.interactive.settings;

import edu.millanet.zowi.api.BTConnectionController;
import edu.millanet.zowi.api.SessionController;
import edu.millanet.zowi.presenters.interactive.InteractiveBasePresenterImpl;
import edu.millanet.zowi.usecases.ChangeZowiNameInteractor;
import edu.millanet.zowi.usecases.CheckInstalledZowiAppInteractor;
import edu.millanet.zowi.usecases.ConnectToZowiInteractor;
import edu.millanet.zowi.usecases.ForgetPlayingHistoryInteractor;
import edu.millanet.zowi.usecases.ForgetZowiInteractor;
import edu.millanet.zowi.usecases.MeasureZowiBatteryLevelInteractor;
import edu.millanet.zowi.usecases.SendAppToZowiInteractor;
import edu.millanet.zowi.utils.Grove;
import edu.millanet.zowi.utils.NameValidator;
import edu.millanet.zowi.views.interactive.settings.SettingsView;
import edu.millanet.zowi.wireframes.settings.SettingsWireframe;
import io.reactivex.Scheduler;
import io.reactivex.schedulers.Schedulers;

public class SettingsPresenterImpl extends InteractiveBasePresenterImpl<SettingsView, SettingsWireframe> implements SettingsPresenter {
    private final ChangeZowiNameInteractor changeZowiNameInteractor;
    private final String factoryFirmwarePath;
    private final ForgetPlayingHistoryInteractor forgetPlayingHistoryInteractor;
    private final ForgetZowiInteractor forgetZowiInteractor;
    private final SendAppToZowiInteractor sendAppToZowiInteractor;
    private final SessionController sessionController;
    private final Scheduler uiScheduler;

    public SettingsPresenterImpl(String factoryFirmwarePath, SendAppToZowiInteractor sendAppToZowiInteractor, ChangeZowiNameInteractor changeZowiNameInteractor, ForgetZowiInteractor forgetZowiInteractor, ForgetPlayingHistoryInteractor forgetPlayingHistoryInteractor, SessionController sessionController, BTConnectionController connectionController, ConnectToZowiInteractor connectToZowiInteractor, MeasureZowiBatteryLevelInteractor measureZowiBatteryLevelInteractor, CheckInstalledZowiAppInteractor checkInstalledZowiAppInteractor, Scheduler uiScheduler) {
        super(sessionController, connectionController, connectToZowiInteractor, measureZowiBatteryLevelInteractor, checkInstalledZowiAppInteractor, sendAppToZowiInteractor, factoryFirmwarePath, uiScheduler);
        this.factoryFirmwarePath = factoryFirmwarePath;
        this.sessionController = sessionController;
        this.forgetZowiInteractor = forgetZowiInteractor;
        this.forgetPlayingHistoryInteractor = forgetPlayingHistoryInteractor;
        this.sendAppToZowiInteractor = sendAppToZowiInteractor;
        this.changeZowiNameInteractor = changeZowiNameInteractor;
        this.uiScheduler = uiScheduler;
    }

    @Override
    public void homeButtonPressed() {
        ((SettingsWireframe) getWireframe()).presentHome();
    }

    @Override
    public void changeZowiName(String newZowiName) {
        final String nameToSave;
        if (newZowiName.length() == 0) {
            nameToSave = this.sessionController.loadDefaultZowiName();
        } else {
            if (!NameValidator.isNameValid(newZowiName)) {
                ((SettingsView) getView()).showInvalidNameError();
                return;
            }
            nameToSave = newZowiName;
        }
        this.disposables.add(this.changeZowiNameInteractor.changeZowiName(nameToSave).subscribeOn(Schedulers.io()).observeOn(this.uiScheduler).subscribe(
            () -> {
                SettingsPresenterImpl.this.sessionController.saveActiveZowiName(nameToSave);
                ((SettingsView) SettingsPresenterImpl.this.getView()).showNameChangeSuccess();
                ((SettingsView) SettingsPresenterImpl.this.getView()).showZowiName(nameToSave);
            },
            error -> ((SettingsView) SettingsPresenterImpl.this.getView()).showNameChangeError()
        ));
    }

    @Override
    public void lookForAppUpdates() {
        ((SettingsWireframe) getWireframe()).openGooglePlayToCheckUpdates();
    }

    @Override
    public void forgetPlayingHistory() {
        this.disposables.add(this.forgetPlayingHistoryInteractor.forgetPlayingHistory().subscribeOn(Schedulers.io()).observeOn(this.uiScheduler).subscribe(
            () -> ((SettingsView) SettingsPresenterImpl.this.getView()).showForgetPlayingHistorySuccess(),
            error -> ((SettingsView) SettingsPresenterImpl.this.getView()).showForgetPlayingHistoryError()
        ));
    }

    @Override
    public void forgetZowi() {
        this.disposables.add(this.forgetZowiInteractor.forgetZowi().subscribeOn(Schedulers.io()).observeOn(this.uiScheduler).subscribe(
            () -> {
                ((SettingsView) SettingsPresenterImpl.this.getView()).showForgetZowiSuccess();
                // Sin Zowi registrado: volver a la pantalla de bienvenida.
                SettingsPresenterImpl.this.launchWelcomeAfterForgetting();
            },
            error -> ((SettingsView) SettingsPresenterImpl.this.getView()).showForgetZowiError()
        ));
    }

    @Override
    public void calibrateZowi() {
        ((SettingsWireframe) getWireframe()).presentCalibrationView();
    }

    @Override
    public void changeLanguage() {
        ((SettingsWireframe) getWireframe()).presentLanguage();
    }

    @Override
    public void visitHospital() {
        ((SettingsWireframe) getWireframe()).openHospitalWeb();
    }

    @Override
    public void manageLowBatteryWhenCalibratingForInstallingFirmware() {
        if (this.connectionController.isConnected()) {
            this.disposables.add(this.measureZowiBatteryLevelInteractor.measureAndManageZowiBatteryLevel().subscribeOn(Schedulers.io()).observeOn(this.uiScheduler).subscribe(
                isBatteryLevelOverThreshold -> {
                    if (isBatteryLevelOverThreshold.booleanValue()) {
                        Grove.d("Battery level is OK", new Object[0]);
                        ((SettingsView) SettingsPresenterImpl.this.getView()).showRestoringInfoWhenCalibratingAlteredZowi();
                    } else {
                        Grove.d("Battery level is too low!", new Object[0]);
                        ((SettingsView) SettingsPresenterImpl.this.getView()).showLowBatteryForInstallingFirmwareDialog(SettingsPresenterImpl.this.sessionController.loadActiveZowiName(), false);
                    }
                },
                error -> Grove.d("BATTERY_LEVEL RETRIEVAL ERROR!!! " + error.getMessage(), new Object[0])
            ));
        }
    }
}
