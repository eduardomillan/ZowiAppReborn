package edu.millanet.zowi.injector;

import edu.millanet.zowi.api.AchievementsController;
import edu.millanet.zowi.api.AppController;
import edu.millanet.zowi.api.BTConnectionController;
import edu.millanet.zowi.api.GameController;
import edu.millanet.zowi.api.ProjectController;
import edu.millanet.zowi.api.RankingController;
import edu.millanet.zowi.api.SessionController;
import edu.millanet.zowi.crashreporting.CustomErrorReporter;
import edu.millanet.zowi.presenters.interactive.achievements.AchievementsPresenter;
import edu.millanet.zowi.presenters.interactive.achievements.AchievementsPresenterImpl;
import edu.millanet.zowi.presenters.interactive.home.HomePresenter;
import edu.millanet.zowi.presenters.interactive.home.HomePresenterImpl;
import edu.millanet.zowi.presenters.interactive.pad.PadPresenter;
import edu.millanet.zowi.presenters.interactive.pad.PadPresenterImpl;
import edu.millanet.zowi.presenters.interactive.projects.ProjectPresenter;
import edu.millanet.zowi.presenters.interactive.projects.ProjectPresenterImpl;
import edu.millanet.zowi.presenters.interactive.projects.ProjectQuizPresenter;
import edu.millanet.zowi.presenters.interactive.projects.ProjectQuizPresenterImpl;
import edu.millanet.zowi.presenters.interactive.settings.CalibrationPresenter;
import edu.millanet.zowi.presenters.interactive.settings.CalibrationPresenterImpl;
import edu.millanet.zowi.presenters.interactive.settings.SettingsPresenter;
import edu.millanet.zowi.presenters.interactive.settings.SettingsPresenterImpl;
import edu.millanet.zowi.presenters.interactive.timeline.TimelinePresenter;
import edu.millanet.zowi.presenters.interactive.timeline.TimelinePresenterImpl;
import edu.millanet.zowi.presenters.interactive.zowiapps.MouthsEditorPresenter;
import edu.millanet.zowi.presenters.interactive.zowiapps.MouthsEditorPresenterImpl;
import edu.millanet.zowi.presenters.interactive.zowiapps.minigames.MouthsMinigamePresenter;
import edu.millanet.zowi.presenters.interactive.zowiapps.minigames.MouthsMinigamePresenterImpl;
import edu.millanet.zowi.presenters.interactive.zowiapps.minigames.ZowiRunnerMinigamePresenter;
import edu.millanet.zowi.presenters.interactive.zowiapps.minigames.ZowiRunnerMinigamePresenterImpl;
import edu.millanet.zowi.presenters.interactive.zowiapps.minigames.ZowiSaysMinigamePresenter;
import edu.millanet.zowi.presenters.interactive.zowiapps.minigames.ZowiSaysMinigamePresenterImpl;
import edu.millanet.zowi.presenters.splash.SplashPresenter;
import edu.millanet.zowi.presenters.splash.SplashPresenterImpl;
import edu.millanet.zowi.presenters.welcome.WelcomePresenter;
import edu.millanet.zowi.presenters.welcome.WelcomePresenterImpl;
import edu.millanet.zowi.presenters.wizard.WizardPresenter;
import edu.millanet.zowi.presenters.wizard.WizardPresenterImpl;
import edu.millanet.zowi.usecases.ChangeZowiNameInteractor;
import edu.millanet.zowi.usecases.CheckAchievementAndUnlockItInteractor;
import edu.millanet.zowi.usecases.CheckInstalledZowiAppInteractor;
import edu.millanet.zowi.usecases.ConnectToZowiInteractor;
import edu.millanet.zowi.usecases.FindZowisInteractor;
import edu.millanet.zowi.usecases.ForgetPlayingHistoryInteractor;
import edu.millanet.zowi.usecases.ForgetZowiInteractor;
import edu.millanet.zowi.usecases.MeasureZowiBatteryLevelInteractor;
import edu.millanet.zowi.usecases.SendAppToZowiInteractor;
import edu.millanet.zowi.usecases.SendCommandToZowiInteractor;
import io.reactivex.Scheduler;

public abstract class DependencyInjector {
    public abstract void init();

    public abstract void shutdown();

    public abstract CustomErrorReporter provideErrorReporter();

    public abstract String provideFactoryFirmwarePath();

    public abstract int provideFactoryFirmwareVersion();

    public abstract Scheduler provideUiScheduler();

    public abstract SessionController provideSessionController();

    public abstract BTConnectionController provideBTConnectionController();

    public abstract GameController provideGameController();

    public abstract GameController provideTimelineGameController();

    public abstract AchievementsController provideAchievementsController();

    /** Los logros guardados, sin los interruptores de administración (solo la pantalla de Logros). */
    public abstract AchievementsController provideAchievementsStore();

    public abstract AppController provideAppController();

    public abstract ProjectController provideProjectController();

    public abstract RankingController provideRankingController();

    public abstract FindZowisInteractor provideFindZowisInteractor();

    public abstract ConnectToZowiInteractor provideConnectToZowiInteractor();

    public abstract SendCommandToZowiInteractor provideSendCommandToZowiInteractor();

    public abstract SendAppToZowiInteractor provideSendAppToZowiInteractor();

    public abstract CheckInstalledZowiAppInteractor provideCheckInstalledZowiAppInteractor();

    public abstract CheckAchievementAndUnlockItInteractor provideCheckAchievementAndUnlockItInteractor();

    public abstract ChangeZowiNameInteractor provideChangeZowiNameInteractor();

    public abstract MeasureZowiBatteryLevelInteractor provideMeasureZowiBatteryLevelInteractor();

    public abstract ForgetZowiInteractor provideForgetZowiInteractor();

    public abstract ForgetPlayingHistoryInteractor provideForgetPlayingHistoryInteractor();

    public SplashPresenter provideSplashPresenter() {
        return new SplashPresenterImpl(provideSessionController());
    }

    public WelcomePresenter provideWelcomePresenter() {
        return new WelcomePresenterImpl();
    }

    public WizardPresenter provideWizardPresenter() {
        return new WizardPresenterImpl(provideFindZowisInteractor(), provideConnectToZowiInteractor(), provideChangeZowiNameInteractor(), provideSessionController(), provideUiScheduler());
    }

    public HomePresenter provideHomePresenter() {
        return new HomePresenterImpl(provideSessionController(), provideBTConnectionController(), provideConnectToZowiInteractor(), provideMeasureZowiBatteryLevelInteractor(), provideCheckInstalledZowiAppInteractor(), provideSendAppToZowiInteractor(), provideFactoryFirmwarePath(), provideAppController(), provideCheckAchievementAndUnlockItInteractor(), provideAchievementsController(), provideUiScheduler());
    }

    public SettingsPresenter provideSettingsPresenter() {
        return new SettingsPresenterImpl(provideFactoryFirmwarePath(), provideSendAppToZowiInteractor(), provideChangeZowiNameInteractor(), provideForgetZowiInteractor(), provideForgetPlayingHistoryInteractor(), provideSessionController(), provideBTConnectionController(), provideConnectToZowiInteractor(), provideMeasureZowiBatteryLevelInteractor(), provideCheckInstalledZowiAppInteractor(), provideUiScheduler());
    }

    public CalibrationPresenter provideCalibrationPresenter() {
        return new CalibrationPresenterImpl(provideSessionController(), provideBTConnectionController(), provideConnectToZowiInteractor(), provideMeasureZowiBatteryLevelInteractor(), provideCheckInstalledZowiAppInteractor(), provideSendAppToZowiInteractor(), provideFactoryFirmwarePath(), provideUiScheduler(), provideSendCommandToZowiInteractor());
    }

    public AchievementsPresenter provideAchievementsPresenter() {
        return new AchievementsPresenterImpl(provideSessionController(), provideBTConnectionController(), provideConnectToZowiInteractor(), provideMeasureZowiBatteryLevelInteractor(), provideCheckInstalledZowiAppInteractor(), provideSendAppToZowiInteractor(), provideSendCommandToZowiInteractor(), provideFactoryFirmwarePath(), provideUiScheduler(), provideAchievementsStore());
    }

    public PadPresenter providePadPresenter() {
        return new PadPresenterImpl(provideSessionController(), provideGameController(), provideCheckAchievementAndUnlockItInteractor(), provideBTConnectionController(), provideConnectToZowiInteractor(), provideSendCommandToZowiInteractor(), provideMeasureZowiBatteryLevelInteractor(), provideCheckInstalledZowiAppInteractor(), provideSendAppToZowiInteractor(), provideAchievementsController(), provideFactoryFirmwarePath(), provideUiScheduler());
    }

    public TimelinePresenter provideTimelinePresenter() {
        return new TimelinePresenterImpl(provideSessionController(), provideBTConnectionController(), provideConnectToZowiInteractor(), provideTimelineGameController(), provideSendCommandToZowiInteractor(), provideMeasureZowiBatteryLevelInteractor(), provideCheckInstalledZowiAppInteractor(), provideSendAppToZowiInteractor(), provideFactoryFirmwarePath(), provideCheckAchievementAndUnlockItInteractor(), provideAchievementsController(), provideUiScheduler());
    }

    public ZowiSaysMinigamePresenter provideZowiSaysMinigamePresenter() {
        return new ZowiSaysMinigamePresenterImpl(provideSessionController(), provideBTConnectionController(), provideConnectToZowiInteractor(), provideSendCommandToZowiInteractor(), provideMeasureZowiBatteryLevelInteractor(), provideRankingController(), provideGameController(), provideCheckAchievementAndUnlockItInteractor(), provideCheckInstalledZowiAppInteractor(), provideSendAppToZowiInteractor(), provideFactoryFirmwarePath(), provideUiScheduler());
    }

    public MouthsMinigamePresenter provideMouthsMinigamePresenter() {
        return new MouthsMinigamePresenterImpl(provideSessionController(), provideBTConnectionController(), provideConnectToZowiInteractor(), provideSendCommandToZowiInteractor(), provideMeasureZowiBatteryLevelInteractor(), provideRankingController(), provideGameController(), provideCheckAchievementAndUnlockItInteractor(), provideCheckInstalledZowiAppInteractor(), provideSendAppToZowiInteractor(), provideFactoryFirmwarePath(), provideUiScheduler());
    }

    public MouthsEditorPresenter provideMouthsEditorPresenter() {
        return new MouthsEditorPresenterImpl(provideSessionController(), provideBTConnectionController(), provideConnectToZowiInteractor(), provideMeasureZowiBatteryLevelInteractor(), provideCheckInstalledZowiAppInteractor(), provideSendAppToZowiInteractor(), provideSendCommandToZowiInteractor(), provideFactoryFirmwarePath(), provideUiScheduler());
    }

    public ZowiRunnerMinigamePresenter provideZowiRunnerMinigamePresenter() {
        return new ZowiRunnerMinigamePresenterImpl(provideSessionController(), provideBTConnectionController(), provideConnectToZowiInteractor(), provideSendCommandToZowiInteractor(), provideMeasureZowiBatteryLevelInteractor(), provideCheckInstalledZowiAppInteractor(), provideSendAppToZowiInteractor(), provideFactoryFirmwarePath(), provideUiScheduler());
    }

    public ProjectPresenter provideProjectPresenter() {
        return new ProjectPresenterImpl(provideSessionController(), provideBTConnectionController(), provideConnectToZowiInteractor(), provideProjectController(), provideMeasureZowiBatteryLevelInteractor(), provideCheckInstalledZowiAppInteractor(), provideSendAppToZowiInteractor(), provideFactoryFirmwarePath(), provideUiScheduler());
    }

    public ProjectQuizPresenter provideProjectQuizPresenter() {
        return new ProjectQuizPresenterImpl(provideSessionController(), provideBTConnectionController(), provideConnectToZowiInteractor(), provideProjectController(), provideMeasureZowiBatteryLevelInteractor(), provideCheckInstalledZowiAppInteractor(), provideSendAppToZowiInteractor(), provideFactoryFirmwarePath(), provideCheckAchievementAndUnlockItInteractor(), provideUiScheduler());
    }
}
