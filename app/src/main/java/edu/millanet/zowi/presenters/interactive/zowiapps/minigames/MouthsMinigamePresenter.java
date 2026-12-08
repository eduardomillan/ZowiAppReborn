package edu.millanet.zowi.presenters.interactive.zowiapps.minigames;

import edu.millanet.zowi.views.interactive.zowiapps.minigames.MouthsMiniGameView;
import edu.millanet.zowi.wireframes.zowiapps.minigames.MinigameBaseWireframe;

/* JADX INFO: loaded from: classes.dex */
public interface MouthsMinigamePresenter extends MinigameBasePresenter<MouthsMiniGameView, MinigameBaseWireframe> {
    void checkLedMouth(String str);

    @Override // edu.millanet.zowi.presenters.interactive.zowiapps.minigames.MinigameBasePresenter
    void playButtonPressed();
}
