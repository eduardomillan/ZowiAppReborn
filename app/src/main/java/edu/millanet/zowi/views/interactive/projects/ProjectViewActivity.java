package edu.millanet.zowi.views.interactive.projects;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import edu.millanet.zowi.R;
import edu.millanet.zowi.components.makerboxdialogs.MakerBoxButton;
import edu.millanet.zowi.components.makerboxdialogs.MakerBoxDialog;
import edu.millanet.zowi.injector.AndroidDependencyInjector;
import edu.millanet.zowi.models.viewmodels.ProjectViewModel;
import edu.millanet.zowi.presenters.interactive.projects.ProjectPresenter;
import edu.millanet.zowi.utils.AnimationUtils;
import edu.millanet.zowi.utils.ResourceResolver;
import edu.millanet.zowi.views.interactive.InteractiveBaseActivity;
import edu.millanet.zowi.wireframes.projects.ProjectWireframe;
import java.text.SimpleDateFormat;
import java.util.Date;

/* JADX INFO: loaded from: classes.dex */
public class ProjectViewActivity extends InteractiveBaseActivity<ProjectPresenter> implements ProjectView {
    public static final String PROJECT_ID_EXTRA = "project_id_extra";
    private CountDownTimer blockedQuizCountdownTimer;
    private TextView descriptionTextView;
    private ProgressBar hexInstallationProgressBar;
    private TextView installHexButtonTextView;
    private TextView installHexDescriptionTextView;
    private MakerBoxDialog installHexMakerbox;
    private TextView installingHexDescriptionTextView;
    private boolean isQuizBlocked = false;
    private TextView linkTextView;
    private ImageView projectCompletedImageView;
    private String projectId;
    private ImageView projectImageView;
    private View projectReprogramLayout;
    private TextView quizBlockedTextView;
    private MakerBoxButton runTestButton;
    private TextView titleTextView;

    @Override // edu.millanet.zowi.views.interactive.InteractiveBaseActivity, edu.millanet.zowi.views.BaseActivity, androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setResolvedContentView("activity_project_view", R.layout.activity_project_view);
        this.projectId = getIntent().getStringExtra(PROJECT_ID_EXTRA);
        this.projectCompletedImageView = (ImageView) findViewById(R.id.activity_project_completed_imageview);
        this.installHexMakerbox = (MakerBoxDialog) findViewById(R.id.activity_project_install_hex_layout);
        this.hexInstallationProgressBar = (ProgressBar) findViewById(R.id.activity_project_install_hex_progressbar);
        this.titleTextView = (TextView) findViewById(R.id.activity_project_title_textview);
        this.descriptionTextView = (TextView) findViewById(R.id.activity_project_description_textview);
        this.linkTextView = (TextView) findViewById(R.id.activity_project_link_textview);
        this.projectImageView = (ImageView) findViewById(R.id.activity_project_image);
        this.projectReprogramLayout = findViewById(R.id.activity_project_reprogram_layout);
        this.installHexDescriptionTextView = (TextView) findViewById(R.id.activity_project_install_hex_description);
        this.installHexButtonTextView = (TextView) findViewById(R.id.activity_project_install_hex_button_textview);
        this.installingHexDescriptionTextView = (TextView) findViewById(R.id.activity_project_installing_hex_description_textview);
        this.runTestButton = (MakerBoxButton) findViewById(R.id.activity_project_run_test_button);
        this.runTestButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ((ProjectPresenter) ProjectViewActivity.this.getPresenter()).loadProjectQuiz(ProjectViewActivity.this.projectId);
            }
        });
        this.quizBlockedTextView = (TextView) findViewById(R.id.activity_project_quiz_blocked_textview);
        ImageButton homeButton = (ImageButton) findViewById(R.id.activity_project_home_button);
        homeButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ((ProjectPresenter) ProjectViewActivity.this.getPresenter()).homeButtonPressed();
            }
        });
        this.zowiDependantViews = new View[]{this.installHexButtonTextView};
    }

    @Override // edu.millanet.zowi.views.interactive.InteractiveBaseActivity, edu.millanet.zowi.views.BaseActivity, androidx.appcompat.app.AppCompatActivity, android.app.Activity
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        ((ProjectPresenter) getPresenter()).loadProject(this.projectId);
    }

    @Override // edu.millanet.zowi.views.interactive.InteractiveBaseActivity, edu.millanet.zowi.views.BaseActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        ((ProjectPresenter) getPresenter()).checkProjectCompleteness(this.projectId);
        ((ProjectPresenter) getPresenter()).checkProjectQuizBlocked(this.projectId);
    }

    @Override // edu.millanet.zowi.views.BaseActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onPause() {
        super.onPause();
        if (this.blockedQuizCountdownTimer != null) {
            this.blockedQuizCountdownTimer.cancel();
            this.blockedQuizCountdownTimer = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // edu.millanet.zowi.views.BaseActivity
    public ProjectPresenter resolvePresenter() {
        ProjectPresenter presenter = AndroidDependencyInjector.getInstance().provideProjectPresenter();
        ProjectWireframe wireframe = AndroidDependencyInjector.getInstance().provideProjectWireframe(this);
        presenter.bindViewAndWireframe(this, wireframe);
        return presenter;
    }

    @Override // edu.millanet.zowi.views.interactive.projects.ProjectView
    public void paintProject(final ProjectViewModel project, String zowiName) {
        String resolvedTitle = ResourceResolver.getStringByResourceId(project.titleResourceId, getResources(), getPackageName());
        String resolvedDescription = ResourceResolver.getStringByResourceId(project.learningDescriptionResourceId, getResources(), getPackageName());
        paintProjectCompleteness(project.isComplete);
        this.installHexDescriptionTextView.setText(getString(R.string.projects_reprogram_description, new Object[]{zowiName}));
        this.titleTextView.setText(resolvedTitle);
        this.descriptionTextView.setText(resolvedDescription);
        this.linkTextView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent i = new Intent("android.intent.action.VIEW");
                i.setData(Uri.parse(ResourceResolver.getStringByResourceId(project.projectUrlResourceId, ProjectViewActivity.this.getResources(), ProjectViewActivity.this.getPackageName())));
                ProjectViewActivity.this.startActivity(i);
            }
        });
        this.projectImageView.setImageDrawable(ResourceResolver.getDrawableByResourceId(project.imageResourceId, getApplicationContext()));
        if (project.projectHex != null) {
            this.projectReprogramLayout.setVisibility(View.VISIBLE);
            this.installHexButtonTextView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    ((ProjectPresenter) ProjectViewActivity.this.getPresenter()).manageLowBatteryForInstallingProjectFirmware(project.projectHex);
                }
            });
        } else {
            this.projectReprogramLayout.setVisibility(View.GONE);
        }
        this.installingHexDescriptionTextView.setText(getString(R.string.projects_reprogramming_progress_dialog_description, new Object[]{zowiName}));
    }

    @Override // edu.millanet.zowi.views.interactive.projects.ProjectView
    public void showProjectLoadingError() {
        this.eduBar.show(R.string.projects_loading_error);
    }

    @Override // edu.millanet.zowi.views.interactive.projects.ProjectView
    public void paintProjectCompleteness(boolean isComplete) {
        if (isComplete) {
            this.projectCompletedImageView.setImageDrawable(ResourceResolver.getDrawableByResourceId("project_done_icon", this));
        } else {
            this.projectCompletedImageView.setImageDrawable(ResourceResolver.getDrawableByResourceId("project_not_done_icon", this));
        }
    }

    @Override // edu.millanet.zowi.views.interactive.projects.ProjectView
    public void paintProjectQuizBlocked(boolean isProjectQuizBlocked, long blockadePendingMillis) {
        if (this.blockedQuizCountdownTimer != null) {
            this.blockedQuizCountdownTimer.cancel();
            this.blockedQuizCountdownTimer = null;
        }
        if (!isProjectQuizBlocked) {
            this.isQuizBlocked = false;
            this.quizBlockedTextView.setVisibility(View.GONE);
            this.runTestButton.setEnabled(true);
            return;
        }
        this.isQuizBlocked = true;
        this.runTestButton.setEnabled(false);
        this.quizBlockedTextView.setVisibility(View.VISIBLE);
        this.blockedQuizCountdownTimer = new CountDownTimer(blockadePendingMillis, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                String formatted = new SimpleDateFormat("mm:ss").format(new Date(millisUntilFinished));
                ProjectViewActivity.this.quizBlockedTextView.setText(ProjectViewActivity.this.getString(R.string.projects_quiz_blocked, new Object[]{formatted}));
            }

            @Override
            public void onFinish() {
                ProjectViewActivity.this.isQuizBlocked = false;
                ProjectViewActivity.this.quizBlockedTextView.setVisibility(View.GONE);
                ProjectViewActivity.this.runTestButton.setEnabled(true);
            }
        }.start();
    }

    @Override // edu.millanet.zowi.views.interactive.projects.ProjectView
    public void showHexLoadingProgress() {
        this.installHexMakerbox.setVisibility(0);
    }

    @Override // edu.millanet.zowi.views.interactive.projects.ProjectView
    public void hideHexLoadingProgress() {
        this.installHexMakerbox.setVisibility(8);
        AnimationUtils.animateProgressBarToProgress(this.hexInstallationProgressBar, 0);
    }

    @Override // edu.millanet.zowi.views.interactive.projects.ProjectView
    public void setHexLoadingProgressValue(int progressValue) {
        AnimationUtils.animateProgressBarToProgress(this.hexInstallationProgressBar, progressValue);
    }

    @Override // edu.millanet.zowi.views.interactive.projects.ProjectView
    public void showHexLoadingSuccess(String zowiName) {
        this.firmwareInstallationSuccessDescriptionTextView.setText(getString(R.string.reprogram_fw_success_dialog_description, new Object[]{zowiName}));
        this.firmwareInstallationSuccessContinueButton.setText(getString(R.string.reprogram_fw_success_dialog_button));
        this.firmwareInstalationSuccessDialog.setVisibility(0);
        ((ProjectPresenter) getPresenter()).checkAndManageZowiAppInstalled();
    }

    @Override // edu.millanet.zowi.views.interactive.projects.ProjectView
    public void showHexLoadingError(String zowiName, boolean zowiStillConnected, final String projectHex) {
        if (zowiStillConnected) {
            this.firmwareInstallationErrorTitleTextView.setText(getString(R.string.firmware_installation_success_dialog_error_still_connected_title));
            this.firmwareInstallationErrorDescriptionTextView.setText(getString(R.string.reprogram_fw_error_still_connected_description, new Object[]{zowiName}));
        } else {
            this.firmwareInstallationErrorTitleTextView.setText(getString(R.string.firmware_installation_success_dialog_error_not_connected_title, new Object[]{zowiName}));
            this.firmwareInstallationErrorDescriptionTextView.setText(getString(R.string.reprogram_fw_error_not_connected_description, new Object[]{zowiName}));
        }
        this.firmwareInstallationErrorRetryButton.setText(getString(R.string.reprogram_fw_retry_button));
        this.firmwareInstallationErrorRetryButton.setOnClickListener(new View.OnClickListener() { // from class: edu.millanet.zowi.views.interactive.projects.ProjectViewActivity.6
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                ProjectViewActivity.this.firmwareInstalationErrorDialog.setVisibility(8);
                ((ProjectPresenter) ProjectViewActivity.this.getPresenter()).manageLowBatteryForInstallingProjectFirmware(projectHex);
            }
        });
        this.firmwareInstalationErrorDialog.setVisibility(0);
    }

    @Override // edu.millanet.zowi.views.interactive.projects.ProjectView
    public void updateNotificationOnProjectHextInstallationSuccess() {
        updateNotificationOnFwInstallationSuccess();
        this.isAltered = true;
        updateStatusBar();
    }

    @Override // edu.millanet.zowi.views.interactive.projects.ProjectView
    public void showLowBatteryForInstallingProjectFirmwareDialog(String zowiName, final String projectHex) {
        this.lowBatteryForInstallingFwTitle.setText(getString(R.string.low_battery_when_installing_fw_dialog_title, new Object[]{zowiName}));
        this.lowBatteryForInstallingFwDescription.setText(getString(R.string.low_battery_when_installing_fw_reprogram_dialog_description, new Object[]{zowiName}));
        this.lowBatteryForInstallingFwButtonOk.setText(R.string.calibration_warning_continue_button);
        this.lowBatteryForInstallingFwButtonOk.setOnClickListener(new View.OnClickListener() { // from class: edu.millanet.zowi.views.interactive.projects.ProjectViewActivity.7
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                ProjectViewActivity.this.lowBatteryForInstallingFwDialog.setVisibility(8);
                ((ProjectPresenter) ProjectViewActivity.this.getPresenter()).loadProjectHexToZowi(projectHex);
            }
        });
        this.lowBatteryForInstallingFwButtonCancel.setText(R.string.calibration_warning_cancel_button);
        this.lowBatteryForInstallingFwButtonCancel.setOnClickListener(new View.OnClickListener() { // from class: edu.millanet.zowi.views.interactive.projects.ProjectViewActivity.8
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                ProjectViewActivity.this.lowBatteryForInstallingFwDialog.setVisibility(8);
            }
        });
        this.lowBatteryForInstallingFwDialog.setVisibility(0);
    }
}
