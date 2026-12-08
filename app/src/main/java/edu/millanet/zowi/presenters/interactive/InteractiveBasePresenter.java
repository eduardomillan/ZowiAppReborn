package edu.millanet.zowi.presenters.interactive;

import edu.millanet.zowi.presenters.BasePresenter;
import edu.millanet.zowi.views.interactive.InteractiveBaseView;

/* JADX INFO: loaded from: classes.dex */
public interface InteractiveBasePresenter<V extends InteractiveBaseView, W> extends BasePresenter<V, W> {
    void checkAndManageZowiAppInstalled();

    void installFactoryFirmware(boolean z);

    void launchWizard();

    void manageConnection();

    /** Conecta a mano (botón de la barra de estado), incluso tras una desconexión manual. */
    void connectZowi();

    /** Desconecta a mano y no reconecta solo hasta que el usuario lo pida. */
    void disconnectZowi();

    void manageLowBatteryForInstallingFirmware(boolean z);

    void manageLowBatteryForInstallingFirmware(boolean z, boolean z2);

    void manageLowBatteryForInstallingFirmware(boolean z, boolean z2, float f);

    void manageZowiName();

    void measureAndManageBatteryLevel();
}
