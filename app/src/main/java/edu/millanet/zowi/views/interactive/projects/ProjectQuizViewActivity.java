package edu.millanet.zowi.views.interactive.projects;

import android.os.Bundle;
import android.os.CountDownTimer;
import androidx.core.content.ContextCompat;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import edu.millanet.zowi.R;
import edu.millanet.zowi.components.QuizView;
import edu.millanet.zowi.components.makerboxdialogs.MakerBoxDialogAchievement;
import edu.millanet.zowi.components.makerboxdialogs.MakerBoxDialogFailure;
import edu.millanet.zowi.components.makerboxdialogs.MakerBoxDialogSuccess;
import edu.millanet.zowi.api.ProjectController;
import edu.millanet.zowi.injector.AndroidDependencyInjector;
import edu.millanet.zowi.models.viewmodels.AchievementViewModel;
import edu.millanet.zowi.models.viewmodels.ProjectViewModel;
import edu.millanet.zowi.presenters.interactive.projects.ProjectQuizPresenter;
import edu.millanet.zowi.utils.AnimationUtils;
import edu.millanet.zowi.utils.ResourceResolver;
import edu.millanet.zowi.views.interactive.InteractiveBaseActivity;
import edu.millanet.zowi.wireframes.projects.ProjectQuizWireframe;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;

/* JADX INFO: loaded from: classes.dex */
public class ProjectQuizViewActivity extends InteractiveBaseActivity<ProjectQuizPresenter> implements ProjectQuizView, QuizView.QuizEventListener {
    private MakerBoxDialogAchievement achievementLayout;
    private MakerBoxDialogFailure failureLayout;
    private CountDownTimer failureCountdown;
    private ProgressBar progressBar;
    private TextView progressTextView;
    private ImageView projectCompletedImageView;
    private String projectId;
    private QuizView quizView;
    private MakerBoxDialogSuccess successWithoutAchievementLayout;

    @Override // edu.millanet.zowi.views.interactive.InteractiveBaseActivity, edu.millanet.zowi.views.BaseActivity, androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setResolvedContentView("activity_project_quiz_view", R.layout.activity_project_quiz_view);
        this.projectId = getIntent().getStringExtra(ProjectViewActivity.PROJECT_ID_EXTRA);
        this.quizView = (QuizView) findViewById(R.id.activity_project_quiz_view_component);
        this.projectCompletedImageView = (ImageView) findViewById(R.id.activity_project_quiz_completed_imageview);
        this.progressBar = (ProgressBar) findViewById(R.id.activity_project_quiz_progressbar);
        this.progressTextView = (TextView) findViewById(R.id.activity_project_quiz_progress_textview);
        View progressBarContainer = findViewById(R.id.activity_project_quiz_progressbar_makerbox);
        progressBarContainer.setVisibility(getResources().getBoolean(R.bool.show_quiz_progress_bar) ? 0 : 8);
        this.quizView.setQuizEventListener(this);
        Button homeButton = (Button) findViewById(R.id.activity_project_quiz_home_button);
        homeButton.setOnClickListener(new View.OnClickListener() { // from class: edu.millanet.zowi.views.interactive.projects.ProjectQuizViewActivity.1
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                ((ProjectQuizPresenter) ProjectQuizViewActivity.this.getPresenter()).homeButtonPressed();
            }
        });
        this.achievementLayout = (MakerBoxDialogAchievement) findViewById(R.id.minigame_achievement_layout);
        this.successWithoutAchievementLayout = (MakerBoxDialogSuccess) findViewById(R.id.project_success_without_achievement_layout);
        this.failureLayout = (MakerBoxDialogFailure) findViewById(R.id.project_failure_layout);
    }

    @Override // edu.millanet.zowi.views.interactive.InteractiveBaseActivity, edu.millanet.zowi.views.BaseActivity, androidx.appcompat.app.AppCompatActivity, android.app.Activity
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        ((ProjectQuizPresenter) getPresenter()).loadProjectQuiz(this.projectId);
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // edu.millanet.zowi.views.BaseActivity
    public ProjectQuizPresenter resolvePresenter() {
        ProjectQuizPresenter presenter = AndroidDependencyInjector.getInstance().provideProjectQuizPresenter();
        ProjectQuizWireframe wireframe = AndroidDependencyInjector.getInstance().provideProjectQuizWireframe(this);
        presenter.bindViewAndWireframe(this, wireframe);
        return presenter;
    }

    @Override // edu.millanet.zowi.views.interactive.projects.ProjectQuizView
    public void paintProjectQuiz(ProjectViewModel project) {
        if (project.isComplete) {
            this.projectCompletedImageView.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.project_done_icon));
        } else {
            this.projectCompletedImageView.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.project_not_done_icon));
        }
        this.quizView.configureQuizQuestions(project.testQuestions);
        this.progressBar.setProgress(0);
        this.progressTextView.setText("0 / " + project.testQuestions.size());
    }

    @Override // edu.millanet.zowi.views.interactive.projects.ProjectQuizView
    public void showProjectQuizLoadingError() {
        this.eduBar.show(R.string.projects_loading_error);
    }

    @Override // edu.millanet.zowi.views.interactive.InteractiveBaseActivity, edu.millanet.zowi.views.interactive.InteractiveBaseView
    public void showAchievementUnlock(AchievementViewModel achievement) {
        this.achievementLayout.setAchievementTitle(ResourceResolver.getStringByResourceId(achievement.getTitleResourceId(), getResources(), getPackageName()));
        this.achievementLayout.setAchievementDescription(ResourceResolver.getStringByResourceId(achievement.getDescriptionResourceId(), getResources(), getPackageName()));
        this.achievementLayout.setAchievementDrawable(ResourceResolver.getDrawableByResourceId(achievement.getBadgeImageResourceId(), this));
        this.achievementLayout.setOnContinueButtonClickedListener(new View.OnClickListener() { // from class: edu.millanet.zowi.views.interactive.projects.ProjectQuizViewActivity.2
            @Override // android.view.View.OnClickListener
            public void onClick(View v) {
                ProjectQuizViewActivity.this.achievementLayout.setVisibility(8);
                ((ProjectQuizPresenter) ProjectQuizViewActivity.this.getPresenter()).achievementContinueButtonClicked();
            }
        });
        this.achievementLayout.setVisibility(0);
    }

    @Override // edu.millanet.zowi.views.interactive.projects.ProjectQuizView
    public void showFailureFeedback() {
        this.failureLayout.setFailureDescriptionText(getString(R.string.projects_dialog_failure_description));
        this.failureLayout.setFailureMainText(getString(R.string.projects_dialog_failure_wrong_answer));
        startFailureCountdown(ProjectController.PROJECT_QUIZ_BLOCKADE_MILLIS_ON_FAILURE);
        this.failureLayout.setOnContinueButtonClickedListener(new View.OnClickListener() { // from class: edu.millanet.zowi.views.interactive.projects.ProjectQuizViewActivity.3
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                ProjectQuizViewActivity.super.onBackPressed();
            }
        });
        this.failureLayout.setVisibility(0);
    }

    /** Cuenta atrás visible hasta poder reintentar el quiz. */
    private void startFailureCountdown(long millis) {
        if (this.failureCountdown != null) {
            this.failureCountdown.cancel();
        }
        this.failureCountdown = new CountDownTimer(millis, 1000L) {
            @Override
            public void onTick(long left) {
                String time = new SimpleDateFormat("mm:ss").format(new Date(left));
                ProjectQuizViewActivity.this.failureLayout.setFailureContentText(ProjectQuizViewActivity.this.getString(R.string.projects_quiz_blocked, new Object[]{time}));
            }

            @Override
            public void onFinish() {
                ProjectQuizViewActivity.this.failureLayout.setFailureContentText("");
            }
        }.start();
    }

    @Override
    protected void onDestroy() {
        if (this.failureCountdown != null) {
            this.failureCountdown.cancel();
        }
        super.onDestroy();
    }

    @Override // edu.millanet.zowi.views.interactive.projects.ProjectQuizView
    public void showQuizCompleteWithoutAchievement() {
        this.successWithoutAchievementLayout.setSuccessDescriptionText(getString(R.string.projects_dialog_success_congratulations_description));
        this.successWithoutAchievementLayout.setSuccessMainText(getString(R.string.makerbox_dialog_success_congratulations));
        this.successWithoutAchievementLayout.setOnContinueButtonClickedListener(new View.OnClickListener() { // from class: edu.millanet.zowi.views.interactive.projects.ProjectQuizViewActivity.4
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                ((ProjectQuizPresenter) ProjectQuizViewActivity.this.getPresenter()).achievementContinueButtonClicked();
            }
        });
        this.successWithoutAchievementLayout.setVisibility(0);
    }

    @Override // edu.millanet.zowi.components.QuizView.QuizEventListener
    public void onSuccess(int successQuestionIndex, int totalQuestions) {
        AnimationUtils.animateProgressBarToProgress(this.progressBar, (successQuestionIndex * 100) / totalQuestions);
        this.progressTextView.setText(successQuestionIndex + " / " + totalQuestions);
    }

    @Override // edu.millanet.zowi.components.QuizView.QuizEventListener
    public void onCorrectAnswer(final Runnable proceed) {
        this.successWithoutAchievementLayout.setSuccessDescriptionText(getString(R.string.projects_dialog_failure_description));
        this.successWithoutAchievementLayout.setSuccessMainText(getString(R.string.projects_dialog_correct_answer));
        this.successWithoutAchievementLayout.setOnContinueButtonClickedListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                ProjectQuizViewActivity.this.successWithoutAchievementLayout.setVisibility(View.GONE);
                proceed.run();
            }
        });
        this.successWithoutAchievementLayout.setVisibility(View.VISIBLE);
    }

    @Override // edu.millanet.zowi.components.QuizView.QuizEventListener
    public void onError(int errorQuestionIndex, int totalQuestions) {
        ((ProjectQuizPresenter) getPresenter()).quizFailure(this.projectId);
    }

    @Override // edu.millanet.zowi.components.QuizView.QuizEventListener
    public void onQuizComplete() {
        this.projectCompletedImageView.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.project_done_icon));
        ((ProjectQuizPresenter) getPresenter()).projectCompleted(this.projectId);
    }
}
