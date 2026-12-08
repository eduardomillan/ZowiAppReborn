package edu.millanet.zowi.views.splash;

import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import edu.millanet.zowi.R;
import edu.millanet.zowi.injector.AndroidDependencyInjector;
import edu.millanet.zowi.presenters.splash.SplashPresenter;
import edu.millanet.zowi.views.BaseActivity;
import edu.millanet.zowi.wireframes.splash.SplashWireframe;

/* JADX INFO: loaded from: classes.dex */
public class SplashViewActivity extends BaseActivity<SplashPresenter> implements SplashView {
    private Handler handler = new Handler();
    private Runnable runnable = new Runnable() {
        @Override
        public void run() {
            getPresenter().onContinueClicked();
        }
    };

    @Override // edu.millanet.zowi.views.BaseActivity, androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setResolvedContentView("activity_splash_view", R.layout.activity_splash_view);

        Button continueButton = (Button) findViewById(R.id.splash_continue_button);
        continueButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handler.removeCallbacks(runnable);
                getPresenter().onContinueClicked();
            }
        });

        Button exitButton = (Button) findViewById(R.id.splash_exit_button);
        exitButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handler.removeCallbacks(runnable);
                finish();
            }
        });

        if (!edu.millanet.zowi.utils.BluetoothPermissions.hasAll(this)) {
            // BaseActivity.onResume pide los permisos; continuamos al responder.
            return;
        }
        handler.postDelayed(runnable, 1500L);
    }

    @Override // edu.millanet.zowi.views.BaseActivity, androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    public void onDestroy() {
        handler.removeCallbacks(runnable);
        super.onDestroy();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        handler.postDelayed(runnable, 500L);
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // edu.millanet.zowi.views.BaseActivity
    public SplashPresenter resolvePresenter() {
        SplashPresenter presenter = AndroidDependencyInjector.getInstance().provideSplashPresenter();
        SplashWireframe wireframe = AndroidDependencyInjector.getInstance().provideSplashWireframe(this);
        presenter.bindViewAndWireframe(this, wireframe);
        return presenter;
    }
}
