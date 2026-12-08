package edu.millanet.zowi.presenters.interactive.settings;

import edu.millanet.zowi.presenters.interactive.InteractiveBasePresenter;
import edu.millanet.zowi.views.interactive.settings.SettingsView;
import edu.millanet.zowi.wireframes.settings.SettingsWireframe;

/* JADX INFO: loaded from: classes.dex */
public interface SettingsPresenter extends InteractiveBasePresenter<SettingsView, SettingsWireframe> {
    void calibrateZowi();

    void changeZowiName(String str);

    void forgetPlayingHistory();

    void forgetZowi();

    void homeButtonPressed();

    void lookForAppUpdates();

    void manageLowBatteryWhenCalibratingForInstallingFirmware();

    void visitHospital();

    void changeLanguage();
}
