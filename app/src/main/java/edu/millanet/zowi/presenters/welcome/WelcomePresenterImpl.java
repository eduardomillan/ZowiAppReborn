package edu.millanet.zowi.presenters.welcome;

import edu.millanet.zowi.presenters.BasePresenterImpl;
import edu.millanet.zowi.views.welcome.WelcomeView;
import edu.millanet.zowi.wireframes.welcome.WelcomeWireframe;

/* JADX INFO: loaded from: classes.dex */
public class WelcomePresenterImpl extends BasePresenterImpl<WelcomeView, WelcomeWireframe> implements WelcomePresenter {
    @Override // edu.millanet.zowi.presenters.welcome.WelcomePresenter
    public void startWizard() {
        getWireframe().showWizard();
    }
}
