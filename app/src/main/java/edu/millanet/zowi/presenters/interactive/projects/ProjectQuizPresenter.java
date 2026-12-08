package edu.millanet.zowi.presenters.interactive.projects;

import edu.millanet.zowi.presenters.interactive.InteractiveBasePresenter;
import edu.millanet.zowi.views.interactive.projects.ProjectQuizView;
import edu.millanet.zowi.wireframes.projects.ProjectQuizWireframe;

/* JADX INFO: loaded from: classes.dex */
public interface ProjectQuizPresenter extends InteractiveBasePresenter<ProjectQuizView, ProjectQuizWireframe> {
    void achievementContinueButtonClicked();

    void homeButtonPressed();

    void loadProjectQuiz(String str);

    void projectCompleted(String str);

    void quizFailure(String str);
}
