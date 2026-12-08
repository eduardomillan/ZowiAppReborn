package edu.millanet.zowi.wireframes.welcome;

import android.content.Intent;
import androidx.fragment.app.FragmentActivity;
import edu.millanet.zowi.views.wizard.WizardViewActivity;
import edu.millanet.zowi.wireframes.BaseWireframeImpl;

/* JADX INFO: loaded from: classes.dex */
public class WelcomeWireframeImpl extends BaseWireframeImpl implements WelcomeWireframe {
    public WelcomeWireframeImpl(FragmentActivity activity) {
        super(activity);
    }

    @Override // edu.millanet.zowi.wireframes.welcome.WelcomeWireframe
    public void showWizard() {
        Intent i = new Intent(this.activity, (Class<?>) WizardViewActivity.class);
        i.setFlags(603979776);
        this.activity.startActivity(i);
        this.activity.finish();
    }
}
