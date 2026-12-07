package com.bq.zowi.wireframes.settings;

import com.bq.zowi.wireframes.interactive.InteractiveWireframe;

/* JADX INFO: loaded from: classes.dex */
public interface SettingsWireframe extends InteractiveWireframe {
    void openGooglePlayToCheckUpdates();

    void openHospitalWeb();

    void presentCalibrationView();

    void presentHome();

    /** Vuelve a la pantalla inicial (splash) para elegir otro idioma, como en ZowiDesktop. */
    void presentLanguage();
}
