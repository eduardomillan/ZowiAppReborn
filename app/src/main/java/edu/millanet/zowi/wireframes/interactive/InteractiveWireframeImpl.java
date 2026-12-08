package edu.millanet.zowi.wireframes.interactive;

import android.content.Intent;
import androidx.fragment.app.FragmentActivity;
import edu.millanet.zowi.views.welcome.WelcomeViewActivity;
import edu.millanet.zowi.views.wizard.WizardViewActivity;
import edu.millanet.zowi.wireframes.BaseWireframeImpl;

/* JADX INFO: loaded from: classes.dex */
public class InteractiveWireframeImpl extends BaseWireframeImpl implements InteractiveWireframe {
    public InteractiveWireframeImpl(FragmentActivity activity) {
        super(activity);
    }

    @Override // edu.millanet.zowi.wireframes.interactive.InteractiveWireframe
    public void presentWizard() {
        Intent i = new Intent(this.activity, (Class<?>) WizardViewActivity.class);
        i.setFlags(603979776);
        this.activity.startActivity(i);
        this.activity.finish();
    }

    @Override // edu.millanet.zowi.wireframes.interactive.InteractiveWireframe
    public void presentWelcome() {
        Intent i = new Intent(this.activity, (Class<?>) WelcomeViewActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        this.activity.startActivity(i);
        this.activity.finish();
    }
}
