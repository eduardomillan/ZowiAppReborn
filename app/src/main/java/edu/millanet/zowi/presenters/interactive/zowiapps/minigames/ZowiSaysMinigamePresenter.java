package edu.millanet.zowi.presenters.interactive.zowiapps.minigames;

import edu.millanet.zowi.views.interactive.zowiapps.minigames.ZowiSaysMinigameView;
import edu.millanet.zowi.wireframes.zowiapps.minigames.MinigameBaseWireframe;

/* JADX INFO: loaded from: classes.dex */
public interface ZowiSaysMinigamePresenter extends MinigameBasePresenter<ZowiSaysMinigameView, MinigameBaseWireframe> {
    void bottomLeftActionPressed();

    void bottomRightActionPressed();

    void topLeftActionPressed();

    void topRightActionPressed();
}
