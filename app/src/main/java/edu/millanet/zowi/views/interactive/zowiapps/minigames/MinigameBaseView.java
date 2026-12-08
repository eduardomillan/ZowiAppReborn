package edu.millanet.zowi.views.interactive.zowiapps.minigames;

import edu.millanet.zowi.models.viewmodels.AchievementViewModel;
import edu.millanet.zowi.models.viewmodels.RankingEntryViewModel;
import edu.millanet.zowi.views.interactive.InteractiveBaseView;
import java.util.ArrayList;

/* JADX INFO: loaded from: classes.dex */
public interface MinigameBaseView extends InteractiveBaseView {
    @Override // edu.millanet.zowi.views.interactive.InteractiveBaseView
    void showAchievementUnlock(AchievementViewModel achievementViewModel);

    void showHelp();

    void showPoinsEarned(int i, boolean z);

    void showRanking(ArrayList<RankingEntryViewModel> arrayList);
}
