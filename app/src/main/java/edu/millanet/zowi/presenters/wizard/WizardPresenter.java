package edu.millanet.zowi.presenters.wizard;

import edu.millanet.zowi.presenters.BasePresenter;
import edu.millanet.zowi.views.wizard.WizardView;
import edu.millanet.zowi.wireframes.wizard.WizardWireframe;

/* JADX INFO: loaded from: classes.dex */
public interface WizardPresenter extends BasePresenter<WizardView, WizardWireframe> {
    void changeZowiName(String str, String str2);

    void connectToZowi(String str);

    void dismissWizard();

    void findZowis();

    void wizardComplete(String str);
}
