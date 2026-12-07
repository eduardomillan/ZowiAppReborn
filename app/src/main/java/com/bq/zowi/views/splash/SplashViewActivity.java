package com.bq.zowi.views.splash;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.bluetooth.BluetoothAdapter;
import android.os.Bundle;
import android.os.Handler;
import android.view.KeyEvent;
import android.view.View;
import android.view.animation.BounceInterpolator;
import android.widget.Button;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import com.bq.zowi.R;
import com.bq.zowi.injector.AndroidDependencyInjector;
import com.bq.zowi.presenters.splash.SplashPresenter;
import com.bq.zowi.views.BaseActivity;
import com.bq.zowi.wireframes.splash.SplashWireframe;
import java.util.Random;

/**
 * Pantalla inicial con el diseño de ZowiDesktop: imagen de Zowi, título, botones
 * Continuar / Salir, selector de idioma con banderas y aviso si no hay Bluetooth.
 * La versión clásica está guardada en docs/backup/splash_classic.
 */
public class SplashViewActivity extends BaseActivity<SplashPresenter> implements SplashView {
    private static final String[] LANGUAGES = {"es", "ca", "en", "fr", "bg"};
    private static final int[] LANGUAGE_CHIPS = {
            R.id.splash_lang_es, R.id.splash_lang_ca, R.id.splash_lang_en,
            R.id.splash_lang_fr, R.id.splash_lang_bg};
    private static final long ANIMATION_DELAY_MS = 1000L;
    private static final long ANIMATION_COOLDOWN_MS = 3000L;

    private final Handler handler = new Handler();
    private final Random random = new Random();
    private View logo;
    private boolean animationBusy;
    private Runnable firstAnimation = new Runnable() {
        @Override
        public void run() {
            playLogoAnimation();
        }
    };

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setResolvedContentView("activity_splash_view", R.layout.activity_splash_view);

        Button continueButton = (Button) findViewById(R.id.splash_continue_button);
        continueButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                getPresenter().onContinueClicked();
            }
        });

        Button exitButton = (Button) findViewById(R.id.splash_exit_button);
        exitButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        String current = currentLanguage();
        for (int i = 0; i < LANGUAGES.length; i++) {
            View chip = findViewById(LANGUAGE_CHIPS[i]);
            final String language = LANGUAGES[i];
            chip.setSelected(language.equals(current));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    changeLanguage(language);
                }
            });
        }

        if (BluetoothAdapter.getDefaultAdapter() == null) {
            findViewById(R.id.splash_notice).setVisibility(View.VISIBLE);
        }

        logo = findViewById(R.id.splash_logo);
        logo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                playLogoAnimation();
            }
        });
        handler.postDelayed(firstAnimation, ANIMATION_DELAY_MS);
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER) {
            getPresenter().onContinueClicked();
            return true;
        }
        return super.onKeyUp(keyCode, event);
    }

    private String currentLanguage() {
        LocaleListCompat chosen = AppCompatDelegate.getApplicationLocales();
        String language = chosen.isEmpty()
                ? getResources().getConfiguration().locale.getLanguage()
                : chosen.get(0).getLanguage();
        return language;
    }

    private void changeLanguage(String language) {
        if (language.equals(currentLanguage())) {
            return;
        }
        // Recrea la actividad con el nuevo idioma; AppCompat lo guarda para el resto de pantallas.
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language));
    }

    /** Una animación corta al azar; los toques se ignoran durante el enfriamiento. */
    private void playLogoAnimation() {
        if (animationBusy || logo == null) {
            return;
        }
        animationBusy = true;
        logo.setPivotX(logo.getWidth() / 2f);
        logo.setPivotY(logo.getHeight());
        AnimatorSet set = buildAnimation(random.nextInt(6));
        set.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                resetLogo();
            }

            @Override
            public void onAnimationCancel(Animator animation) {
                resetLogo();
            }
        });
        set.start();
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                animationBusy = false;
            }
        }, ANIMATION_COOLDOWN_MS);
    }

    private void resetLogo() {
        logo.setRotation(0f);
        logo.setScaleX(1f);
        logo.setScaleY(1f);
        logo.setTranslationX(0f);
        logo.setTranslationY(0f);
        logo.setAlpha(1f);
    }

    private AnimatorSet buildAnimation(int which) {
        AnimatorSet set = new AnimatorSet();
        float h = logo.getHeight();
        switch (which) {
            case 0: { // salto con rebote
                ObjectAnimator up = ObjectAnimator.ofFloat(logo, View.TRANSLATION_Y, 0f, -h * 0.12f);
                up.setDuration(160L);
                ObjectAnimator down = ObjectAnimator.ofFloat(logo, View.TRANSLATION_Y, -h * 0.12f, 0f);
                down.setDuration(380L);
                down.setInterpolator(new BounceInterpolator());
                set.playSequentially(up, down);
                break;
            }
            case 1: { // balanceo
                ObjectAnimator wobble = ObjectAnimator.ofFloat(logo, View.ROTATION, 0f, -8f, 8f, -6f, 6f, 0f);
                wobble.setDuration(700L);
                set.play(wobble);
                break;
            }
            case 2: { // latido
                ObjectAnimator sx = ObjectAnimator.ofFloat(logo, View.SCALE_X, 1f, 1.12f, 1f, 1.08f, 1f);
                ObjectAnimator sy = ObjectAnimator.ofFloat(logo, View.SCALE_Y, 1f, 1.12f, 1f, 1.08f, 1f);
                sx.setDuration(800L);
                sy.setDuration(800L);
                set.playTogether(sx, sy);
                break;
            }
            case 3: { // giro completo
                ObjectAnimator spin = ObjectAnimator.ofFloat(logo, View.ROTATION, 0f, 360f);
                spin.setDuration(800L);
                set.play(spin);
                break;
            }
            case 4: { // baile de lado a lado
                ObjectAnimator dance = ObjectAnimator.ofFloat(logo, View.TRANSLATION_X, 0f, -h * 0.1f, h * 0.1f, -h * 0.06f, h * 0.06f, 0f);
                dance.setDuration(900L);
                ObjectAnimator tilt = ObjectAnimator.ofFloat(logo, View.ROTATION, 0f, -5f, 5f, -3f, 3f, 0f);
                tilt.setDuration(900L);
                set.playTogether(dance, tilt);
                break;
            }
            default: { // asiente
                ObjectAnimator nod = ObjectAnimator.ofFloat(logo, View.SCALE_Y, 1f, 0.9f, 1f, 0.92f, 1f);
                nod.setDuration(700L);
                set.play(nod);
                break;
            }
        }
        return set;
    }

    @Override
    protected SplashPresenter resolvePresenter() {
        SplashPresenter presenter = AndroidDependencyInjector.getInstance().provideSplashPresenter();
        SplashWireframe wireframe = AndroidDependencyInjector.getInstance().provideSplashWireframe(this);
        presenter.bindViewAndWireframe(this, wireframe);
        return presenter;
    }
}
