package edu.millanet.zowi.presenters.interactive.home;

import kotlin.Unit;
import edu.millanet.zowi.api.AchievementsController;
import edu.millanet.zowi.api.AppController;
import edu.millanet.zowi.api.BTConnectionController;
import edu.millanet.zowi.api.SessionController;
import edu.millanet.zowi.models.Achievement;
import edu.millanet.zowi.models.viewmodels.AchievementViewModel;
import edu.millanet.zowi.presenters.interactive.InteractiveBasePresenterImpl;
import edu.millanet.zowi.usecases.CheckAchievementAndUnlockItInteractor;
import edu.millanet.zowi.usecases.CheckInstalledZowiAppInteractor;
import edu.millanet.zowi.usecases.ConnectToZowiInteractor;
import edu.millanet.zowi.usecases.MeasureZowiBatteryLevelInteractor;
import edu.millanet.zowi.usecases.SendAppToZowiInteractor;
import edu.millanet.zowi.utils.Grove;
import edu.millanet.zowi.views.interactive.home.HomeView;
import edu.millanet.zowi.wireframes.home.HomeWireframe;
import io.reactivex.Scheduler;
import io.reactivex.Maybe;
import io.reactivex.Single;
import io.reactivex.functions.Function;
import io.reactivex.schedulers.Schedulers;
import java.util.ArrayList;

public class HomePresenterImpl extends InteractiveBasePresenterImpl<HomeView, HomeWireframe> implements HomePresenter {
    private static final int APP_ACHIEVEMENT_MIN_DAYS_OF_USE = 4;
    private static final Achievement.Id APP_DAYS_OF_USE_ACHIEVEMENT = Achievement.Id.fart;
    private static final Achievement.Id APP_SECOND_USAGE_ACHIEVEMENT = Achievement.Id.crusaito;
    private final AchievementsController achievementsController;
    private final CheckAchievementAndUnlockItInteractor achievementsInteractor;
    private final AppController appController;

    public HomePresenterImpl(SessionController sessionController, BTConnectionController connectionController, ConnectToZowiInteractor connectToZowiInteractor, MeasureZowiBatteryLevelInteractor measureZowiBatteryLevelInteractor, CheckInstalledZowiAppInteractor checkInstalledZowiAppInteractor, SendAppToZowiInteractor sendAppToZowiInteractor, String factoryFirmwarePath, AppController appController, CheckAchievementAndUnlockItInteractor achievementsInteractor, AchievementsController achievementsController, Scheduler uiScheduler) {
        super(sessionController, connectionController, connectToZowiInteractor, measureZowiBatteryLevelInteractor, checkInstalledZowiAppInteractor, sendAppToZowiInteractor, factoryFirmwarePath, uiScheduler);
        this.appController = appController;
        this.achievementsInteractor = achievementsInteractor;
        this.achievementsController = achievementsController;
    }

    @Override
    public void manageConnection() {
        super.manageConnection();
        this.disposables.add(this.achievementsController.getAchievementsList().subscribeOn(Schedulers.io()).observeOn(this.uiScheduler).subscribe(
            achievementsList -> {
                for (Achievement achievement : achievementsList) {
                    if (achievement.id.equals(Achievement.Id.mouths_editor.toString())) {
                        ((HomeView) HomePresenterImpl.this.getView()).setUnlockStatusMouthsEditor(achievement.unlocked);
                    }
                }
            },
            error -> Grove.e(error, "CONFIGURE ENABLED ACTIONS ERROR!!!", new Object[0])
        ));
    }

    @Override
    public void loadProject(String projectId) {
        ((HomeWireframe) getWireframe()).presentProject(projectId);
    }

    @Override
    public void loadTimeline() {
        ((HomeWireframe) getWireframe()).presentTimelineView();
    }

    @Override
    public void loadGamepad() {
        ((HomeWireframe) getWireframe()).presentPadView();
    }

    @Override
    public void loadZowiSaysMinigame() {
        ((HomeWireframe) getWireframe()).presentZowiSaysMinigameView();
    }

    @Override
    public void loadMouthsMinigame() {
        ((HomeWireframe) getWireframe()).presentMouthsMinigameView();
    }

    @Override
    public void loadMouthsEditor() {
        ((HomeWireframe) getWireframe()).presentMouthsEditorView();
    }

    @Override
    public void loadZowiRunnerMinigame() {
        ((HomeWireframe) getWireframe()).presentZowiRunnerMinigameView();
    }

    @Override
    public void loadSettings() {
        ((HomeWireframe) getWireframe()).presentSettings();
    }

    @Override
    public void loadAchievements() {
        ((HomeWireframe) getWireframe()).presentAchievements();
    }

    @Override
    public void logAppStarted() {
        this.disposables.add(this.appController.isFirstUsage().subscribeOn(Schedulers.io()).observeOn(this.uiScheduler).flatMapMaybe(new Function<Boolean, Maybe<Achievement>>() {
            @Override
            public Maybe<Achievement> apply(Boolean isFirstUsage) {
                if (!isFirstUsage.booleanValue()) {
                    return HomePresenterImpl.this.achievementsInteractor.checkAchievementAndUnlockIt(HomePresenterImpl.APP_SECOND_USAGE_ACHIEVEMENT);
                }
                return Maybe.empty();
            }
        }).map(new Function<Achievement, Unit>() {
            @Override
            public Unit apply(Achievement achievement) {
                ((HomeView) HomePresenterImpl.this.getView()).showAchievementUnlock(new AchievementViewModel(achievement.id, achievement.unlocked));
                return Unit.INSTANCE;
            }
        }).toSingle(Unit.INSTANCE).flatMap(new Function<Unit, Single<Unit>>() {
            @Override
            public Single<Unit> apply(Unit aVoid) {
                return HomePresenterImpl.this.appController.logAppStarted();
            }
        }).flatMap(new Function<Unit, Single<Integer>>() {
            @Override
            public Single<Integer> apply(Unit aVoid) {
                return HomePresenterImpl.this.appController.getDaysOfUse();
            }
        }).flatMapMaybe(new Function<Integer, Maybe<Achievement>>() {
            @Override
            public Maybe<Achievement> apply(Integer daysOfUse) {
                if (daysOfUse.intValue() >= 4) {
                    return HomePresenterImpl.this.achievementsInteractor.checkAchievementAndUnlockIt(HomePresenterImpl.APP_DAYS_OF_USE_ACHIEVEMENT);
                }
                return Maybe.empty();
            }
        }).subscribe(
            achievement -> {
                if (achievement != null) {
                    ((HomeView) HomePresenterImpl.this.getView()).showAchievementUnlock(new AchievementViewModel(achievement.id, achievement.unlocked));
                }
            },
            error -> Grove.e(error, "Failed loading time-based achievement.", new Object[0])
        ));
    }
}
