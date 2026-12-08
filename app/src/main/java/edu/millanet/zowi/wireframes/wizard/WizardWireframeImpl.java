package edu.millanet.zowi.wireframes.wizard;

import android.content.Intent;
import androidx.fragment.app.FragmentActivity;
import edu.millanet.zowi.views.interactive.home.HomeViewActivity;
import edu.millanet.zowi.wireframes.BaseWireframeImpl;

/* JADX INFO: loaded from: classes.dex */
public class WizardWireframeImpl extends BaseWireframeImpl implements WizardWireframe {
    public WizardWireframeImpl(FragmentActivity activity) {
        super(activity);
    }

    private void presentHome() {
        Intent i = new Intent(this.activity, (Class<?>) HomeViewActivity.class);
        i.setFlags(603979776);
        this.activity.startActivity(i);
        this.activity.finish();
    }

    @Override // edu.millanet.zowi.wireframes.wizard.WizardWireframe
    public void presentWizardCompleteView() {
        presentHome();
    }
}
