package edu.millanet.zowi.presenters.welcome;

import edu.millanet.zowi.presenters.BasePresenter;
import edu.millanet.zowi.views.welcome.WelcomeView;
import edu.millanet.zowi.wireframes.welcome.WelcomeWireframe;

/* JADX INFO: loaded from: classes.dex */
public interface WelcomePresenter extends BasePresenter<WelcomeView, WelcomeWireframe> {
    void startWizard();
}
