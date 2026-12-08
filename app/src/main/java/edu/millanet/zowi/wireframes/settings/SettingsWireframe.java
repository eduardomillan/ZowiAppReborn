package edu.millanet.zowi.wireframes.settings;

import edu.millanet.zowi.wireframes.interactive.InteractiveWireframe;

/* JADX INFO: loaded from: classes.dex */
public interface SettingsWireframe extends InteractiveWireframe {
    void openGooglePlayToCheckUpdates();

    void openHospitalWeb();

    void presentCalibrationView();

    void presentHome();

    /** Vuelve a la pantalla inicial (splash) para elegir otro idioma, como en ZowiDesktop. */
    void presentLanguage();
}
