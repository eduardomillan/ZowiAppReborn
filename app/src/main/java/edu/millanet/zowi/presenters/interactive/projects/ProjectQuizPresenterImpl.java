package edu.millanet.zowi.presenters.interactive.projects;

import kotlin.Unit;
import edu.millanet.zowi.api.BTConnectionController;
import edu.millanet.zowi.api.ProjectController;
import edu.millanet.zowi.api.SessionController;
import edu.millanet.zowi.models.Achievement;
import edu.millanet.zowi.models.Project;
import edu.millanet.zowi.models.viewmodels.AchievementViewModel;
import edu.millanet.zowi.models.viewmodels.ProjectViewModel;
import edu.millanet.zowi.presenters.interactive.InteractiveBasePresenterImpl;
import edu.millanet.zowi.usecases.CheckAchievementAndUnlockItInteractor;
import edu.millanet.zowi.usecases.CheckInstalledZowiAppInteractor;
import edu.millanet.zowi.usecases.ConnectToZowiInteractor;
import edu.millanet.zowi.usecases.MeasureZowiBatteryLevelInteractor;
import edu.millanet.zowi.usecases.SendAppToZowiInteractor;
import edu.millanet.zowi.utils.Grove;
import edu.millanet.zowi.views.interactive.projects.ProjectQuizView;
import edu.millanet.zowi.wireframes.projects.ProjectQuizWireframe;
import io.reactivex.Scheduler;
import io.reactivex.Maybe;
import io.reactivex.Single;
import io.reactivex.functions.Function;
import io.reactivex.schedulers.Schedulers;

public class ProjectQuizPresenterImpl extends InteractiveBasePresenterImpl<ProjectQuizView, ProjectQuizWireframe> implements ProjectQuizPresenter {
    private final CheckAchievementAndUnlockItInteractor achievementsInteractor;
    private final ProjectController projectController;
    private final Scheduler uiScheduler;

    public ProjectQuizPresenterImpl(SessionController sessionController, BTConnectionController connectionController, ConnectToZowiInteractor connectToZowiInteractor, ProjectController projectController, MeasureZowiBatteryLevelInteractor measureZowiBatteryLevelInteractor, CheckInstalledZowiAppInteractor checkInstalledZowiAppInteractor, SendAppToZowiInteractor sendAppToZowiInteractor, String factoryFirmwarePath, CheckAchievementAndUnlockItInteractor achievementsInteractor, Scheduler uiScheduler) {
        super(sessionController, connectionController, connectToZowiInteractor, measureZowiBatteryLevelInteractor, checkInstalledZowiAppInteractor, sendAppToZowiInteractor, factoryFirmwarePath, uiScheduler);
        this.projectController = projectController;
        this.achievementsInteractor = achievementsInteractor;
        this.uiScheduler = uiScheduler;
    }

    @Override
    public void loadProjectQuiz(String projectId) {
        this.disposables.add(this.projectController.getProject(projectId).subscribeOn(Schedulers.io()).observeOn(this.uiScheduler).subscribe(
            project -> ((ProjectQuizView) ProjectQuizPresenterImpl.this.getView()).paintProjectQuiz(ProjectViewModel.projectViewModelFromProject(project)),
            error -> ((ProjectQuizView) ProjectQuizPresenterImpl.this.getView()).showProjectQuizLoadingError()
        ));
    }

    @Override
    public void homeButtonPressed() {
        ((ProjectQuizWireframe) getWireframe()).presentHome();
    }

    @Override
    public void projectCompleted(final String projectId) {
        this.disposables.add(this.projectController.setProjectCompleted(projectId).flatMap(new Function<Unit, Single<Project>>() {
            @Override
            public Single<Project> apply(Unit aVoid) {
                return ProjectQuizPresenterImpl.this.projectController.getProject(projectId);
            }
        }).flatMapMaybe(new Function<Project, Maybe<Achievement>>() {
            @Override
            public Maybe<Achievement> apply(Project project) {
                return ProjectQuizPresenterImpl.this.achievementsInteractor.checkAchievementAndUnlockIt(Achievement.Id.valueOf(project.achievementId));
            }
        }).subscribeOn(Schedulers.io()).observeOn(this.uiScheduler).subscribe(
            achievement -> {
                ((ProjectQuizView) ProjectQuizPresenterImpl.this.getView()).showAchievementUnlock(new AchievementViewModel(achievement.id, achievement.unlocked));
            },
            error -> Grove.e(error, "PROJECT COMPLETED ERROR", new Object[0]),
            () -> ((ProjectQuizView) ProjectQuizPresenterImpl.this.getView()).showQuizCompleteWithoutAchievement()
        ));
    }

    @Override
    public void quizFailure(String projectId) {
        this.disposables.add(this.projectController.blockProjectQuiz(projectId).subscribeOn(Schedulers.io()).observeOn(this.uiScheduler).subscribe(
            v -> ((ProjectQuizView) ProjectQuizPresenterImpl.this.getView()).showFailureFeedback(),
            error -> ((ProjectQuizView) ProjectQuizPresenterImpl.this.getView()).showFailureFeedback()
        ));
    }

    @Override
    public void achievementContinueButtonClicked() {
        ((ProjectQuizWireframe) getWireframe()).presentHome();
    }
}
