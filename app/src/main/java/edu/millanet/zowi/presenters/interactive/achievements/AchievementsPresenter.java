package edu.millanet.zowi.presenters.interactive.achievements;

import edu.millanet.zowi.presenters.interactive.InteractiveBasePresenter;
import edu.millanet.zowi.views.interactive.achievements.AchievementsView;
import edu.millanet.zowi.wireframes.achievements.AchievementsWireframe;

/* JADX INFO: loaded from: classes.dex */
public interface AchievementsPresenter extends InteractiveBasePresenter<AchievementsView, AchievementsWireframe> {
    void easterEggCombinationPressed();

    void homeButtonPressed();

    void loadAchievements();
}
