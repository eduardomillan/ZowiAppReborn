package edu.millanet.zowi.presenters.splash;

import edu.millanet.zowi.presenters.BasePresenter;
import edu.millanet.zowi.views.splash.SplashView;
import edu.millanet.zowi.wireframes.splash.SplashWireframe;

/* JADX INFO: loaded from: classes.dex */
public interface SplashPresenter extends BasePresenter<SplashView, SplashWireframe> {
    void initialize();
    void onContinueClicked();

    /** Nombre del Zowi registrado, o null si no hay ninguno (la splash muestra entonces "ZOWI"). */
    String getRegisteredRobotName();
}
