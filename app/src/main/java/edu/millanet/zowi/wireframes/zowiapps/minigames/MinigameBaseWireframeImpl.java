package edu.millanet.zowi.wireframes.zowiapps.minigames;

import android.content.Intent;
import androidx.fragment.app.FragmentActivity;
import edu.millanet.zowi.views.interactive.home.HomeViewActivity;
import edu.millanet.zowi.wireframes.interactive.InteractiveWireframeImpl;

/* JADX INFO: loaded from: classes.dex */
public class MinigameBaseWireframeImpl extends InteractiveWireframeImpl implements MinigameBaseWireframe {
    public MinigameBaseWireframeImpl(FragmentActivity activity) {
        super(activity);
    }

    @Override // edu.millanet.zowi.wireframes.zowiapps.minigames.MinigameBaseWireframe
    public void presentHome() {
        Intent i = new Intent(this.activity, (Class<?>) HomeViewActivity.class);
        i.setFlags(603979776);
        this.activity.startActivity(i);
        this.activity.finish();
    }
}
