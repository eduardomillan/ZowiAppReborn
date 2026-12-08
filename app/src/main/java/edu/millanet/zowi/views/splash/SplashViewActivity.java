package edu.millanet.zowi.views.splash;

import android.bluetooth.BluetoothAdapter;
import android.os.Bundle;
import android.os.Handler;
import android.view.KeyEvent;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import edu.millanet.zowi.R;
import edu.millanet.zowi.injector.AndroidDependencyInjector;
import edu.millanet.zowi.presenters.splash.SplashPresenter;
import edu.millanet.zowi.views.BaseActivity;
import edu.millanet.zowi.wireframes.splash.SplashWireframe;

/**
 * Pantalla inicial con el diseño de ZowiDesktop: imagen de Zowi, título, botones
 * Continuar / Salir, selector de idioma con banderas y aviso si no hay Bluetooth.
 * La versión clásica está guardada en docs/backup/splash_classic.
 */
public class SplashViewActivity extends BaseActivity<SplashPresenter> implements SplashView {
    private static final String[] LANGUAGES = {"es", "ca", "en", "fr", "de", "it", "pt", "ru", "bg"};
    private static final int[] LANGUAGE_CHIPS = {
            R.id.splash_lang_es, R.id.splash_lang_ca, R.id.splash_lang_en,
            R.id.splash_lang_fr, R.id.splash_lang_de, R.id.splash_lang_it,
            R.id.splash_lang_pt, R.id.splash_lang_ru, R.id.splash_lang_bg};
    private static final long DEFAULT_ANIMATION_DELAY_MS = 1000L;
    private static final long DEFAULT_ANIMATION_COOLDOWN_MS = 3000L;

    private final Handler handler = new Handler();
    private SplashLogoAnimator logoAnimator;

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

        sizeLogo();

        // "Salir" es un enlace de texto discreto (subrayado al pulsarlo), como en ZowiDesktop.
        final TextView exitButton = (TextView) findViewById(R.id.splash_exit_button);
        exitButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        exitButton.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                boolean down = event.getAction() == MotionEvent.ACTION_DOWN;
                boolean up = event.getAction() == MotionEvent.ACTION_UP
                        || event.getAction() == MotionEvent.ACTION_CANCEL;
                if (down || up) {
                    exitButton.setPaintFlags(down
                            ? exitButton.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG
                            : exitButton.getPaintFlags() & ~Paint.UNDERLINE_TEXT_FLAG);
                }
                return false;
            }
        });

        // Nombre del Zowi registrado en lugar de "ZOWI" (como ZowiDesktop).
        String robotName = getPresenter().getRegisteredRobotName();
        if (robotName != null) {
            ((TextView) findViewById(R.id.splash_title)).setText(robotName);
        }

        String current = currentLanguage();
        for (int i = 0; i < LANGUAGES.length; i++) {
            final String language = LANGUAGES[i];
            View slot = findViewById(LANGUAGE_CHIPS[i]);
            applyFlagState(slot, language.equals(current));
            slot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    changeLanguage(language);
                }
            });
        }

        if (BluetoothAdapter.getDefaultAdapter() == null) {
            findViewById(R.id.splash_notice).setVisibility(View.VISIBLE);
        }

        // Las mismas quince animaciones y la misma lógica que ZowiDesktop (claves splash_anim_* de app_config).
        View logo = findViewById(R.id.splash_logo);
        logoAnimator = new SplashLogoAnimator(logo, handler,
                !"false".equals(edu.millanet.zowi.utils.AppConfig.get(this, "splash_anim_enabled")),
                configuredMillis("splash_anim_delay", DEFAULT_ANIMATION_DELAY_MS),
                configuredMillis("splash_anim_cooldown", DEFAULT_ANIMATION_COOLDOWN_MS));
        logoAnimator.start();
    }

    private long configuredMillis(String key, long fallback) {
        try {
            String value = edu.millanet.zowi.utils.AppConfig.get(this, key);
            return value == null ? fallback : Math.max(0L, Long.parseLong(value));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @Override
    public void onDestroy() {
        if (logoAnimator != null) {
            logoAnimator.stop();
        }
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

    /**
     * El robot ocupa el 40 % del alto de la pantalla. El resto de piezas (título, botón, enlace,
     * banderas) se escalan con ese alto, como ZowiDesktop con su `unit`, para que quepa todo; si
     * aun así no cupiera, se encoge el robot, que es la única pieza elástica.
     * Se hace en dos pasadas de layout: primero los tamaños, luego el robot con lo que sobra.
     */
    private void sizeLogo() {
        final View content = findViewById(R.id.splash_content);
        content.getViewTreeObserver().addOnGlobalLayoutListener(
                new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
            private int pass = 0;

            @Override
            public void onGlobalLayout() {
                if (content.getHeight() == 0) {
                    return;
                }
                if (pass == 0) {
                    pass = 1;
                    scaleElements(getResources().getDisplayMetrics().heightPixels);
                } else {
                    content.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                    fitLogo(content);
                }
            }
        });
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private float clampPx(float value, float minDp, float maxDp) {
        return Math.max(dp(minDp), Math.min(dp(maxDp), value));
    }

    private void scaleElements(int screenHeight) {
        ((TextView) findViewById(R.id.splash_title)).setTextSize(
                android.util.TypedValue.COMPLEX_UNIT_PX, clampPx(screenHeight * 0.045f, 18, 48));
        View pill = findViewById(R.id.splash_continue_button);
        android.view.ViewGroup.LayoutParams pillParams = pill.getLayoutParams();
        pillParams.height = Math.round(clampPx(screenHeight * 0.075f, 36, 52));
        pill.setLayoutParams(pillParams);
        TextView exit = (TextView) findViewById(R.id.splash_exit_button);
        exit.setMinHeight(Math.round(dp(32)));
        exit.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, clampPx(screenHeight * 0.03f, 15, 22));
        int ring = Math.round(clampPx(screenHeight * 0.095f, 36, 56));
        for (int id : LANGUAGE_CHIPS) {
            FrameLayout slot = (FrameLayout) findViewById(id);
            setSize(slot, Math.round(ring * 1.2f), Math.round(ring * 1.2f));
            setSize(slot.getChildAt(0), ring, ring);
            int flagWidth = Math.round(ring * 0.72f);
            setSize(slot.getChildAt(1), flagWidth, Math.round(flagWidth * 2f / 3f));
        }
    }

    private void setSize(View view, int width, int height) {
        android.view.ViewGroup.LayoutParams params = view.getLayoutParams();
        params.width = width;
        params.height = height;
        view.setLayoutParams(params);
    }

    private void fitLogo(View content) {
        View logo = findViewById(R.id.splash_logo);
        View top = findViewById(R.id.splash_space_top);
        View bottom = findViewById(R.id.splash_space_bottom);
        int available = logo.getHeight() + top.getHeight() + bottom.getHeight();
        int wanted = Math.round(getResources().getDisplayMetrics().heightPixels * LOGO_HEIGHT_FRACTION);
        android.widget.LinearLayout.LayoutParams params =
                (android.widget.LinearLayout.LayoutParams) logo.getLayoutParams();
        params.height = Math.min(wanted, available);
        params.weight = 0;
        logo.setLayoutParams(params);
    }

    /** La bandera elegida lleva aro de acento y es un poco mayor; las demás van atenuadas. */
    private void applyFlagState(View slot, boolean selected) {
        FrameLayout frame = (FrameLayout) slot;
        View ring = frame.getChildAt(0);
        View flag = frame.getChildAt(1);
        ring.setSelected(selected);
        float scale = selected ? 1.12f : 1f;
        ring.setScaleX(scale);
        ring.setScaleY(scale);
        flag.setScaleX(scale);
        flag.setScaleY(scale);
        flag.setAlpha(selected ? 1f : 0.7f);
    }

    private static final float LOGO_HEIGHT_FRACTION = 0.40f;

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

    @Override
    protected SplashPresenter resolvePresenter() {
        SplashPresenter presenter = AndroidDependencyInjector.getInstance().provideSplashPresenter();
        SplashWireframe wireframe = AndroidDependencyInjector.getInstance().provideSplashWireframe(this);
        presenter.bindViewAndWireframe(this, wireframe);
        return presenter;
    }
}
