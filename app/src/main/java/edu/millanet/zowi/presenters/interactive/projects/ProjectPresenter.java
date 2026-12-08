package edu.millanet.zowi.presenters.interactive.projects;

import edu.millanet.zowi.presenters.interactive.InteractiveBasePresenter;
import edu.millanet.zowi.views.interactive.projects.ProjectView;
import edu.millanet.zowi.wireframes.projects.ProjectWireframe;

/* JADX INFO: loaded from: classes.dex */
public interface ProjectPresenter extends InteractiveBasePresenter<ProjectView, ProjectWireframe> {
    void checkProjectCompleteness(String str);

    void checkProjectQuizBlocked(String str);

    void homeButtonPressed();

    void loadProject(String str);

    void loadProjectHexToZowi(String str);

    void loadProjectQuiz(String str);

    void manageLowBatteryForInstallingProjectFirmware(String str);
}
