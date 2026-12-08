package edu.millanet.zowi.presenters.interactive.home;

import edu.millanet.zowi.presenters.interactive.InteractiveBasePresenter;
import edu.millanet.zowi.views.interactive.home.HomeView;
import edu.millanet.zowi.wireframes.home.HomeWireframe;

/* JADX INFO: loaded from: classes.dex */
public interface HomePresenter extends InteractiveBasePresenter<HomeView, HomeWireframe> {
    void loadAchievements();

    void loadGamepad();

    void loadMouthsEditor();

    void loadMouthsMinigame();

    void loadProject(String str);

    void loadSettings();

    void loadTimeline();

    void loadZowiRunnerMinigame();

    void loadZowiSaysMinigame();

    void logAppStarted();
}
