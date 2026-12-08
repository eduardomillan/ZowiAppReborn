package com.bq.zowi.views.welcome;

import android.os.Bundle;
import android.view.View;
import com.bq.zowi.R;
import com.bq.zowi.injector.AndroidDependencyInjector;
import com.bq.zowi.presenters.welcome.WelcomePresenter;
import com.bq.zowi.views.BaseActivity;
import com.bq.zowi.wireframes.welcome.WelcomeWireframe;

/* JADX INFO: loaded from: classes.dex */
public class WelcomeViewActivity extends BaseActivity<WelcomePresenter> implements WelcomeView {
    @Override // com.bq.zowi.views.BaseActivity, androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setResolvedContentView("activity_welcome_view", R.layout.activity_welcome_view);
        View startWizardButton = findResolvedView("welcome_start_wizard_button", R.id.welcome_start_wizard_button);
        if (startWizardButton != null) {
            startWizardButton.setOnClickListener(new View.OnClickListener() { // from class: com.bq.zowi.views.welcome.WelcomeViewActivity.1
                @Override // android.view.View.OnClickListener
                public void onClick(View view) {
                    ((WelcomePresenter) WelcomeViewActivity.this.getPresenter()).startWizard();
                }
            });
        }
        View knowMoreButton = findResolvedView("welcome_know_more_button", R.id.welcome_know_more_button);
        com.bq.zowi.utils.TvFocus.makeFocusable(knowMoreButton);
        com.bq.zowi.utils.TvFocus.focusWhenReady(startWizardButton);
        if (knowMoreButton != null) {
            knowMoreButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    openKnowMore();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // com.bq.zowi.views.BaseActivity
    public WelcomePresenter resolvePresenter() {
        WelcomePresenter presenter = AndroidDependencyInjector.getInstance().provideWelcomePresenter();
        WelcomeWireframe wireframe = AndroidDependencyInjector.getInstance().provideWelcomeWireframe(this);
        presenter.bindViewAndWireframe(this, wireframe);
        return presenter;
    }

    @Override // com.bq.zowi.views.BaseActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
    }

    /** «Saber más»: abre la web configurada en {@code know_more} (app_config.properties). */
    private void openKnowMore() {
        String url = com.bq.zowi.utils.AppConfig.get(this, "know_more");
        if (url == null || url.isEmpty()) {
            return;
        }
        try {
            startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)));
        } catch (android.content.ActivityNotFoundException e) {
            com.bq.zowi.utils.ToastUtils.showNonOverlappingToast(this, R.string.welcome_know_more_unavailable, 1);
        }
    }
}
