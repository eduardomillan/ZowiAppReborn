package edu.millanet.zowi.presenters.interactive.zowiapps;

import edu.millanet.zowi.presenters.interactive.InteractiveBasePresenter;
import edu.millanet.zowi.views.interactive.zowiapps.MouthsEditorView;
import edu.millanet.zowi.wireframes.zowiapps.MouthsEditorWireframe;

/* JADX INFO: loaded from: classes.dex */
public interface MouthsEditorPresenter extends InteractiveBasePresenter<MouthsEditorView, MouthsEditorWireframe> {
    void helpButtonPressed();

    void homeButtonPressed();

    void sendLedMouth(String str);
}
