package com.bq.zowi.presenters.splash;

import com.bq.zowi.presenters.BasePresenter;
import com.bq.zowi.views.splash.SplashView;
import com.bq.zowi.wireframes.splash.SplashWireframe;

/* JADX INFO: loaded from: classes.dex */
public interface SplashPresenter extends BasePresenter<SplashView, SplashWireframe> {
    void initialize();
    void onContinueClicked();

    /** Nombre del Zowi registrado, o null si no hay ninguno (la splash muestra entonces "ZOWI"). */
    String getRegisteredRobotName();
}
