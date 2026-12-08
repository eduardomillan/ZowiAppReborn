package edu.millanet.zowi.presenters.interactive.settings;

import edu.millanet.zowi.api.BTConnectionController;
import edu.millanet.zowi.api.SessionController;
import edu.millanet.zowi.models.commands.AnimationCommand;
import edu.millanet.zowi.models.commands.CalibrationCommand;
import edu.millanet.zowi.models.commands.Command;
import edu.millanet.zowi.presenters.interactive.InteractiveBasePresenterImpl;
import edu.millanet.zowi.subscribers.CommandSingleSubscriber;
import edu.millanet.zowi.usecases.CheckInstalledZowiAppInteractor;
import edu.millanet.zowi.usecases.ConnectToZowiInteractor;
import edu.millanet.zowi.usecases.MeasureZowiBatteryLevelInteractor;
import edu.millanet.zowi.usecases.SendAppToZowiInteractor;
import edu.millanet.zowi.usecases.SendCommandToZowiInteractor;
import edu.millanet.zowi.views.interactive.settings.CalibrationView;
import edu.millanet.zowi.wireframes.settings.CalibrationWireframe;
import io.reactivex.Scheduler;
import io.reactivex.Single;
import io.reactivex.functions.Function;
import java.util.Date;

public class CalibrationPresenterImpl extends InteractiveBasePresenterImpl<CalibrationView, CalibrationWireframe> implements CalibrationPresenter {
    private static final long MIN_TIME_BETWEEN_CALIBRATION_CHANGES = 200;
    private final int BASE_GRADE;
    private final int MAX_TRIM;
    private final int MIN_TRIM;
    private long lastCalibrationChangeTime;
    private SendCommandToZowiInteractor sendCommandToZowiInteractor;
    private int trimLeftFootRL;
    private int trimLeftLegYL;
    private int trimRightFootRR;
    private int trimRightLegYR;

    public CalibrationPresenterImpl(SessionController sessionController, BTConnectionController connectionController, ConnectToZowiInteractor connectToZowiInteractor, MeasureZowiBatteryLevelInteractor measureZowiBatteryLevelInteractor, CheckInstalledZowiAppInteractor checkInstalledZowiAppInteractor, SendAppToZowiInteractor sendAppToZowiInteractor, String factoryFirmwarePath, Scheduler uiScheduler, SendCommandToZowiInteractor sendCommandToZowiInteractor) {
        super(sessionController, connectionController, connectToZowiInteractor, measureZowiBatteryLevelInteractor, checkInstalledZowiAppInteractor, sendAppToZowiInteractor, factoryFirmwarePath, uiScheduler);
        this.BASE_GRADE = 90;
        this.trimLeftLegYL = 0;
        this.trimRightLegYR = 0;
        this.trimLeftFootRL = 0;
        this.trimRightFootRR = 0;
        this.MAX_TRIM = 30;
        this.MIN_TRIM = -30;
        this.lastCalibrationChangeTime = -1L;
        this.sendCommandToZowiInteractor = sendCommandToZowiInteractor;
    }

    @Override
    public void warningCancelButtonPressed() {
        ((CalibrationWireframe) getWireframe()).presentHome();
    }

    @Override
    public void warningContinueButtonPressed() {
        this.sendCommandToZowiInteractor.sendCommandToZowi(new CalibrationCommand(CalibrationCommand.CALIBRATE_TRIM, 0, 0, 0, 0)).andThen(this.sendCommandToZowiInteractor.sendCommandToZowi(new CalibrationCommand(CalibrationCommand.CALIBRATE_GRADES, 90, 90, 90, 90))).subscribe(
            () -> ((CalibrationView) CalibrationPresenterImpl.this.getView()).showLegsCalibration(),
            error -> { }
        );
    }

    @Override
    public void calibrationParametersChanged() {
        this.sendCommandToZowiInteractor.sendCommandToZowi(new CalibrationCommand(CalibrationCommand.CALIBRATE_GRADES, this.trimLeftLegYL + 90, this.trimRightLegYR + 90, this.trimLeftFootRL + 90, this.trimRightFootRR + 90)).subscribe(new CommandSingleSubscriber());
    }

    @Override
    public void legsCalibrationContinueButtonPressed() {
    }

    @Override
    public void feetCalibrationContinueButtonPressed() {
    }

    @Override
    public void checkCalibrationTestMovementButtonPressed() {
        this.sendCommandToZowiInteractor.sendCommandToZowi(new CalibrationCommand(CalibrationCommand.CALIBRATE_TRIM, this.trimLeftLegYL, this.trimRightLegYR, this.trimLeftFootRL, this.trimRightFootRR)).andThen(this.sendCommandToZowiInteractor.sendCommandToZowi(new AnimationCommand(Command.Action.VICTORY))).subscribe(new CommandSingleSubscriber());
    }

    @Override
    public void calibrationConfirmedButtonPressed() {
        this.sendCommandToZowiInteractor.sendCommandToZowi(new CalibrationCommand(CalibrationCommand.CALIBRATE_TRIM, this.trimLeftLegYL, this.trimRightLegYR, this.trimLeftFootRL, this.trimRightFootRR)).subscribe(
            () -> {
                ((CalibrationWireframe) CalibrationPresenterImpl.this.getWireframe()).presentHome();
                CalibrationPresenterImpl.this.sendCommandToZowiInteractor.sendCommandToZowi(new AnimationCommand(Command.Action.VICTORY)).subscribe(new CommandSingleSubscriber());
            },
            error -> { }
        );
    }

    @Override
    public void legsCalibrationLeftIncreaseButtonPressed() {
        if (this.trimLeftLegYL < 30) {
            this.trimLeftLegYL++;
            ((CalibrationView) getView()).showLeftLegTrimValue(this.trimLeftLegYL);
            if (!isCalibrationChangeBlocked()) {
                calibrationParametersChanged();
            }
        }
    }

    @Override
    public void legsCalibrationLeftDecreaseButtonPressed() {
        if (this.trimLeftLegYL > -30) {
            this.trimLeftLegYL--;
            ((CalibrationView) getView()).showLeftLegTrimValue(this.trimLeftLegYL);
            if (!isCalibrationChangeBlocked()) {
                calibrationParametersChanged();
            }
        }
    }

    @Override
    public void legsCalibrationRightIncreaseButtonPressed() {
        if (this.trimRightLegYR < 30) {
            this.trimRightLegYR++;
            ((CalibrationView) getView()).showRightLegTrimValue(this.trimRightLegYR);
            if (!isCalibrationChangeBlocked()) {
                calibrationParametersChanged();
            }
        }
    }

    @Override
    public void legsCalibrationRightDecreaseButtonPressed() {
        if (this.trimRightLegYR > -30) {
            this.trimRightLegYR--;
            ((CalibrationView) getView()).showRightLegTrimValue(this.trimRightLegYR);
            if (!isCalibrationChangeBlocked()) {
                calibrationParametersChanged();
            }
        }
    }

    @Override
    public void feetCalibrationLeftIncreaseButtonPressed() {
        if (this.trimLeftFootRL < 30) {
            this.trimLeftFootRL++;
            ((CalibrationView) getView()).showLeftFootTrimValue(this.trimLeftFootRL);
            if (!isCalibrationChangeBlocked()) {
                calibrationParametersChanged();
            }
        }
    }

    @Override
    public void feetCalibrationLeftDecreaseButtonPressed() {
        if (this.trimLeftFootRL > -30) {
            this.trimLeftFootRL--;
            ((CalibrationView) getView()).showLeftFootTrimValue(this.trimLeftFootRL);
            if (!isCalibrationChangeBlocked()) {
                calibrationParametersChanged();
            }
        }
    }

    @Override
    public void feetCalibrationRightIncreaseButtonPressed() {
        if (this.trimRightFootRR < 30) {
            this.trimRightFootRR++;
            ((CalibrationView) getView()).showRightFootTrimValue(this.trimRightFootRR);
            if (!isCalibrationChangeBlocked()) {
                calibrationParametersChanged();
            }
        }
    }

    @Override
    public void feetCalibrationRightDecreaseButtonPressed() {
        if (this.trimRightFootRR > -30) {
            this.trimRightFootRR--;
            ((CalibrationView) getView()).showRightFootTrimValue(this.trimRightFootRR);
            if (!isCalibrationChangeBlocked()) {
                calibrationParametersChanged();
            }
        }
    }

    private boolean isCalibrationChangeBlocked() {
        long currentTime = new Date().getTime();
        if (this.lastCalibrationChangeTime != -1 && currentTime - this.lastCalibrationChangeTime <= MIN_TIME_BETWEEN_CALIBRATION_CHANGES) {
            return true;
        }
        this.lastCalibrationChangeTime = currentTime;
        return false;
    }
}
