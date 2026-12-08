package edu.millanet.zowi.views.interactive.projects;

import edu.millanet.zowi.models.viewmodels.AchievementViewModel;
import edu.millanet.zowi.models.viewmodels.ProjectViewModel;
import edu.millanet.zowi.views.interactive.InteractiveBaseView;

/* JADX INFO: loaded from: classes.dex */
public interface ProjectQuizView extends InteractiveBaseView {
    void paintProjectQuiz(ProjectViewModel projectViewModel);

    @Override // edu.millanet.zowi.views.interactive.InteractiveBaseView
    void showAchievementUnlock(AchievementViewModel achievementViewModel);

    void showFailureFeedback();

    void showProjectQuizLoadingError();

    void showQuizCompleteWithoutAchievement();
}
