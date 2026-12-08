package edu.millanet.zowi.injector;

import android.bluetooth.BluetoothAdapter;
import android.content.SharedPreferences;
import androidx.fragment.app.FragmentActivity;
import edu.millanet.zowi.R;
import edu.millanet.zowi.ZowiApplication;
import edu.millanet.zowi.adapters.CoreAdapterProvider;
import edu.millanet.zowi.adapters.CoreInteractorProvider;
import edu.millanet.zowi.api.AchievementsController;
import edu.millanet.zowi.api.AppController;
import edu.millanet.zowi.api.BTConnectionController;
import edu.millanet.zowi.api.GameController;
import edu.millanet.zowi.api.ProjectController;
import edu.millanet.zowi.api.RankingController;
import edu.millanet.zowi.api.SessionController;
import edu.millanet.zowi.crashreporting.BugsnagCustomErrorReporter;
import edu.millanet.zowi.crashreporting.CustomErrorReporter;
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
import edu.millanet.zowi.wireframes.achievements.AchievementsWireframe;
import edu.millanet.zowi.wireframes.achievements.AchievementsWireframeImpl;
import edu.millanet.zowi.wireframes.home.HomeWireframe;
import edu.millanet.zowi.wireframes.home.HomeWireframeImpl;
import edu.millanet.zowi.wireframes.pad.PadWireframe;
import edu.millanet.zowi.wireframes.pad.PadWireframeImpl;
import edu.millanet.zowi.wireframes.projects.ProjectQuizWireframe;
import edu.millanet.zowi.wireframes.projects.ProjectQuizWireframeImpl;
import edu.millanet.zowi.wireframes.projects.ProjectWireframe;
import edu.millanet.zowi.wireframes.projects.ProjectWireframeImpl;
import edu.millanet.zowi.wireframes.settings.CalibrationWireframe;
import edu.millanet.zowi.wireframes.settings.CalibrationWireframeImpl;
import edu.millanet.zowi.wireframes.settings.SettingsWireframe;
import edu.millanet.zowi.wireframes.settings.SettingsWireframeImpl;
import edu.millanet.zowi.wireframes.splash.SplashWireframe;
import edu.millanet.zowi.wireframes.splash.SplashWireframeImpl;
import edu.millanet.zowi.wireframes.timeline.TimelineWireframe;
import edu.millanet.zowi.wireframes.timeline.TimelineWireframeImpl;
import edu.millanet.zowi.wireframes.welcome.WelcomeWireframe;
import edu.millanet.zowi.wireframes.welcome.WelcomeWireframeImpl;
import edu.millanet.zowi.wireframes.wizard.WizardWireframe;
import edu.millanet.zowi.wireframes.wizard.WizardWireframeImpl;
import edu.millanet.zowi.wireframes.zowiapps.MouthsEditorWireframeImpl;
import edu.millanet.zowi.wireframes.zowiapps.minigames.MinigameBaseWireframe;
import edu.millanet.zowi.wireframes.zowiapps.minigames.MinigameBaseWireframeImpl;
import io.reactivex.Scheduler;
import io.reactivex.android.schedulers.AndroidSchedulers;
import org.jetbrains.annotations.NotNull;

public class AndroidDependencyInjector extends DependencyInjector {
    private static final String ZOWI_SHARED_PREFS_NAME = "zowiSharedPrefsName";
    protected static AndroidDependencyInjector instance;
    private ZowiApplication application;
    private CoreAdapterProvider coreProvider;
    private CoreInteractorProvider coreInteractorProvider;

    protected AndroidDependencyInjector() {
    }

    public AndroidDependencyInjector setApplication(ZowiApplication application) {
        this.application = application;
        return this;
    }

    public ZowiApplication provideApplication() {
        return this.application;
    }

    public static AndroidDependencyInjector getInstance() {
        if (instance == null) {
            instance = new AndroidDependencyInjector();
        }
        return instance;
    }

    @Override
    public void init() {
        CustomErrorReporter reporter = provideErrorReporter();
        reporter.init();
        reporter.setReleaseStage("RELEASE");

        coreProvider = new CoreAdapterProvider(
            application.getApplicationContext(),
            provideSharedPreferences(),
            application.getAssets(),
            BluetoothAdapter.getDefaultAdapter(),
            application.getString(R.string.zowi_default_name)
        );

        coreInteractorProvider = new CoreInteractorProvider(coreProvider, provideFactoryFirmwareVersion());
    }

    public CoreAdapterProvider provideCoreProvider() {
        return coreProvider;
    }

    @Override
    public void shutdown() {
    }

    @Override
    public Scheduler provideUiScheduler() {
        return AndroidSchedulers.mainThread();
    }

    public SharedPreferences provideSharedPreferences() {
        return this.application.getSharedPreferences(ZOWI_SHARED_PREFS_NAME, 0);
    }

    @Override
    public String provideFactoryFirmwarePath() {
        return this.application.getString(R.string.factory_firmware_asset_path);
    }

    @Override
    public int provideFactoryFirmwareVersion() {
        return edu.millanet.zowi.utils.ResourceResolver.getIntegerByResourceId("factory_firmware_version", this.application);
    }

    // ---- Core controllers ----

    @Override
    public SessionController provideSessionController() {
        return coreProvider.getSessionController();
    }

    @Override
    public BTConnectionController provideBTConnectionController() {
        return coreProvider.getBtConnectionController();
    }

    @Override
    public GameController provideGameController() {
        return coreProvider.getGameController();
    }

    @Override
    public GameController provideTimelineGameController() {
        return provideGameController();
    }

    @Override
    public AchievementsController provideAchievementsController() {
        return coreProvider.getAchievementsController();
    }

    @Override
    public AchievementsController provideAchievementsStore() {
        return coreProvider.getAchievementsStore();
    }

    @Override
    public AppController provideAppController() {
        return coreProvider.getAppController();
    }

    @Override
    public ProjectController provideProjectController() {
        return coreProvider.getProjectController();
    }

    @Override
    public RankingController provideRankingController() {
        return coreProvider.getRankingController();
    }

    // ---- Core interactors ----

    @Override
    public FindZowisInteractor provideFindZowisInteractor() {
        return coreInteractorProvider.getFindZowisInteractor();
    }

    @Override
    public ConnectToZowiInteractor provideConnectToZowiInteractor() {
        return coreInteractorProvider.getConnectToZowiInteractor();
    }

    @Override
    public SendCommandToZowiInteractor provideSendCommandToZowiInteractor() {
        return coreInteractorProvider.getSendCommandToZowiInteractor();
    }

    @Override
    public SendAppToZowiInteractor provideSendAppToZowiInteractor() {
        return coreInteractorProvider.getSendAppToZowiInteractor();
    }

    @Override
    public CheckInstalledZowiAppInteractor provideCheckInstalledZowiAppInteractor() {
        return coreInteractorProvider.getCheckInstalledZowiAppInteractor();
    }

    @Override
    public CheckAchievementAndUnlockItInteractor provideCheckAchievementAndUnlockItInteractor() {
        return coreInteractorProvider.getCheckAchievementAndUnlockItInteractor();
    }

    @Override
    public ChangeZowiNameInteractor provideChangeZowiNameInteractor() {
        return coreInteractorProvider.getChangeZowiNameInteractor();
    }

    @Override
    public MeasureZowiBatteryLevelInteractor provideMeasureZowiBatteryLevelInteractor() {
        return coreInteractorProvider.getMeasureZowiBatteryLevelInteractor();
    }

    @Override
    public ForgetZowiInteractor provideForgetZowiInteractor() {
        return coreInteractorProvider.getForgetZowiInteractor();
    }

    @Override
    public ForgetPlayingHistoryInteractor provideForgetPlayingHistoryInteractor() {
        return coreInteractorProvider.getForgetPlayingHistoryInteractor();
    }

    // ---- Wireframe providers ----

    public ProjectWireframe provideProjectWireframe(FragmentActivity activity) {
        return new ProjectWireframeImpl(activity);
    }

    public ProjectQuizWireframe provideProjectQuizWireframe(FragmentActivity activity) {
        return new ProjectQuizWireframeImpl(activity);
    }

    public SplashWireframe provideSplashWireframe(FragmentActivity activity) {
        return new SplashWireframeImpl(activity);
    }

    public WelcomeWireframe provideWelcomeWireframe(FragmentActivity activity) {
        return new WelcomeWireframeImpl(activity);
    }

    public WizardWireframe provideWizardWireframe(FragmentActivity activity) {
        return new WizardWireframeImpl(activity);
    }

    public HomeWireframe provideHomeWireframe(FragmentActivity activity) {
        return new HomeWireframeImpl(activity);
    }

    public PadWireframe providePadWireframe(FragmentActivity activity) {
        return new PadWireframeImpl(activity);
    }

    public TimelineWireframe provideTimelineWireframe(FragmentActivity activity) {
        return new TimelineWireframeImpl(activity);
    }

    public MinigameBaseWireframe provideMinigameWireframe(FragmentActivity activity) {
        return new MinigameBaseWireframeImpl(activity);
    }

    public MouthsEditorWireframeImpl provideMouthsEditorWireframe(FragmentActivity activity) {
        return new MouthsEditorWireframeImpl(activity);
    }

    public AchievementsWireframe provideAchievementsWireframe(FragmentActivity activity) {
        return new AchievementsWireframeImpl(activity);
    }

    public SettingsWireframe provideSettingsWireframe(FragmentActivity activity) {
        return new SettingsWireframeImpl(activity);
    }

    public CalibrationWireframe provideCalibrationWireframe(FragmentActivity activity) {
        return new CalibrationWireframeImpl(activity);
    }

    @Override
    public CustomErrorReporter provideErrorReporter() {
        return new BugsnagCustomErrorReporter(provideApplication(), provideApplication().getString(R.string.bugsnag_api_key), null);
    }
}
