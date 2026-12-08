package edu.millanet.zowi.presenters.splash;

import edu.millanet.zowi.api.SessionController;
import edu.millanet.zowi.presenters.BasePresenterImpl;
import edu.millanet.zowi.views.splash.SplashView;
import edu.millanet.zowi.wireframes.splash.SplashWireframe;

public class SplashPresenterImpl extends BasePresenterImpl<SplashView, SplashWireframe> implements SplashPresenter {
    private SessionController sessionController;

    public SplashPresenterImpl(SessionController sessionController) {
        this.sessionController = sessionController;
    }

    @Override
    public void initialize() {
    }

    @Override
    public String getRegisteredRobotName() {
        String address = this.sessionController.loadActiveZowiDeviceAddress();
        String name = this.sessionController.loadActiveZowiName();
        if (address == null || address.isEmpty() || name == null || name.isEmpty()
                || edu.millanet.zowi.models.ZowiName.isFactoryName(name)) {
            return null;
        }
        return name;
    }

    @Override
    public void onContinueClicked() {
        boolean isActiveSession = this.sessionController.loadActiveZowiDeviceAddress() != null || this.sessionController.hasDismissedWizard();
        getWireframe().dismissSplash(isActiveSession);
    }
}
