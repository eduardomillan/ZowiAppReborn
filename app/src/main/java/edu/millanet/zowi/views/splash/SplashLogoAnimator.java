package edu.millanet.zowi.views.splash;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.util.Property;
import android.view.View;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.BounceInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.animation.PathInterpolator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Las 15 animaciones del Zowi de la portada, idénticas a las de ZowiDesktop
 * ({@code SplashScreen.qml}, docs/project/ANIMATIONS.md de ZowiDesktop).
 *
 * <ul>
 * <li>Una animación 1 s después de abrir la pantalla y otra en cada toque; los toques se ignoran
 * durante el enfriamiento ({@code splash_anim_cooldown} ms desde que empieza la última).</li>
 * <li>Salen de una bolsa barajada: se hacen las quince antes de repetir y nunca la misma dos veces
 * seguidas.</li>
 * <li>Al acabar el enfriamiento, el robot destella (un saltito y un halo detrás) para avisar de que
 * se puede tocar otra vez.</li>
 * <li>Cada animación empieza y termina en los valores neutros.</li>
 * </ul>
 *
 * Claves (app_config.properties, igual que en ZowiDesktop): {@code splash_anim_enabled},
 * {@code splash_anim_delay}, {@code splash_anim_cooldown}.
 */
final class SplashLogoAnimator {
    static final int ANIMATION_COUNT = 15;

    private static final TimeInterpolator LINEAR = new LinearInterpolator();
    private static final TimeInterpolator OUT_QUAD = new DecelerateInterpolator(1f);
    private static final TimeInterpolator IN_QUAD = new AccelerateInterpolator(1f);
    private static final TimeInterpolator IN_OUT_QUAD = new PathInterpolator(0.455f, 0.03f, 0.515f, 0.955f);
    private static final TimeInterpolator IN_OUT_CUBIC = new PathInterpolator(0.645f, 0.045f, 0.355f, 1f);
    private static final TimeInterpolator OUT_BACK = new OvershootInterpolator(1.70158f);
    private static final TimeInterpolator OUT_BOUNCE = new BounceInterpolator();

    private final View logo;
    private final Handler handler;
    private final Random random = new Random();
    private final Halo halo = new Halo();
    private final float density;
    private final boolean enabled;
    private final long delayMs;
    private final long cooldownMs;

    private final List<Integer> bag = new ArrayList<Integer>();
    private int lastAnimation = -1;
    private boolean busy;
    private AnimatorSet current;
    private AnimatorSet flash;

    SplashLogoAnimator(View logo, Handler handler, boolean enabled, long delayMs, long cooldownMs) {
        this.logo = logo;
        this.handler = handler;
        this.enabled = enabled;
        this.delayMs = delayMs;
        this.cooldownMs = cooldownMs;
        this.density = logo.getResources().getDisplayMetrics().density;
        logo.setBackground(halo);
        logo.setCameraDistance(8000f * density);
    }

    /** Programa la primera animación y deja el toque conectado. */
    void start() {
        logo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                play();
            }
        });
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                play();
            }
        }, delayMs);
    }

    void stop() {
        handler.removeCallbacksAndMessages(null);
        if (current != null) {
            current.cancel();
        }
        if (flash != null) {
            flash.cancel();
        }
    }

    boolean isBusy() {
        return busy;
    }

    // --- Reparto ---------------------------------------------------------------------------

    private int nextAnimation() {
        if (bag.isEmpty()) {
            for (int i = 0; i < ANIMATION_COUNT; i++) {
                bag.add(i);
            }
            Collections.shuffle(bag, random);
            int last = bag.size() - 1;
            if (bag.get(last) == lastAnimation) { // se saca por el final: evita repetir
                Collections.swap(bag, last, random.nextInt(last));
            }
        }
        int n = bag.remove(bag.size() - 1);
        lastAnimation = n;
        return n;
    }

    private void play() {
        if (busy || !enabled || logo.getWidth() == 0) {
            return;
        }
        if (flash != null && flash.isRunning()) { // toque durante el destello: se corta limpio
            flash.cancel();
        }
        busy = true;
        logo.setPivotX(logo.getWidth() / 2f);
        logo.setPivotY(logo.getHeight());
        current = build(nextAnimation());
        current.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled;

            @Override
            public void onAnimationCancel(Animator animation) {
                cancelled = true;
                resetNeutral();
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (!cancelled) {
                    resetNeutral();
                }
            }
        });
        current.start();
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                cooldownOver();
            }
        }, cooldownMs);
    }

    /** Termina el enfriamiento: destello, salvo que aún se esté moviendo (enfriamiento muy corto). */
    private void cooldownOver() {
        busy = false;
        if (current != null && current.isRunning()) {
            return;
        }
        playReadyFlash();
    }

    private void resetNeutral() {
        logo.setRotation(0f);
        logo.setRotationY(0f);
        logo.setScaleX(1f);
        logo.setScaleY(1f);
        logo.setTranslationX(0f);
        logo.setTranslationY(0f);
        logo.setAlpha(1f);
    }

    // --- Destello de "ya se puede tocar" ------------------------------------------------------

    private void playReadyFlash() {
        logo.setPivotX(logo.getWidth() / 2f);
        logo.setPivotY(logo.getHeight());
        // El robot: un saltito de escala.
        AnimatorSet pop = seq(scale(1.09f, 140, OUT_QUAD), scale(1f, 320, OUT_BACK));
        // El halo: aparece y crece de 0,7 a 1,3 mientras se desvanece.
        halo.setScale(0.7f);
        ValueAnimator in = ValueAnimator.ofFloat(0f, 0.55f).setDuration(100);
        in.setInterpolator(LINEAR);
        in.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator a) {
                halo.setOpacity((Float) a.getAnimatedValue());
            }
        });
        ValueAnimator out = ValueAnimator.ofFloat(0f, 1f).setDuration(500);
        out.setInterpolator(OUT_QUAD);
        out.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator a) {
                float t = (Float) a.getAnimatedValue();
                halo.setOpacity(0.55f * (1f - t));
                halo.setScale(0.7f + 0.6f * t);
            }
        });
        AnimatorSet haloSet = seq(in, out);
        flash = par(pop, haloSet);
        flash.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationCancel(Animator animation) {
                halo.setOpacity(0f);
                resetNeutral();
            }
        });
        flash.start();
    }

    // --- Las 15 animaciones -------------------------------------------------------------------

    private AnimatorSet build(int which) {
        float h = logo.getHeight();
        float w = logo.getWidth();
        switch (which) {
            case 0: // 1. Salto: se agacha, salta y rebota al caer.
                return seq(
                        sy(0.88f, 120, OUT_QUAD),
                        par(sy(1.06f, 160, LINEAR), ty(-h * 0.12f, 160, OUT_QUAD)),
                        par(ty(0f, 320, OUT_BOUNCE), sy(1f, 320, LINEAR)));
            case 1: // 2. Balanceo amortiguado.
                return seq(rot(9, 120, OUT_QUAD), rot(-9, 220, IN_OUT_QUAD), rot(5, 180, IN_OUT_QUAD),
                        rot(-2, 140, IN_OUT_QUAD), rot(0, 100, LINEAR));
            case 2: // 3. Latido: dos pulsos rápidos.
                return seq(scale(1.08f, 120, OUT_QUAD), scale(1f, 120, IN_QUAD),
                        scale(1.12f, 140, OUT_QUAD), scale(1f, 220, IN_OUT_QUAD));
            case 3: // 4. Giro como una moneda, alrededor del eje vertical.
                return seq(flip(360f, 800, IN_OUT_CUBIC));
            case 4: { // 5. Baile: saltitos a izquierda y derecha, ladeándose.
                float dx = w * 0.04f;
                float hop = 10f * density;
                return seq(
                        par(tx(-dx, 150, LINEAR), rot(-7, 150, LINEAR),
                                seq(ty(-hop, 75, OUT_QUAD), ty(0f, 75, IN_QUAD))),
                        par(tx(dx, 250, LINEAR), rot(7, 250, LINEAR),
                                seq(ty(-hop, 125, OUT_QUAD), ty(0f, 125, IN_QUAD))),
                        par(tx(0f, 150, LINEAR), rot(0, 150, LINEAR)));
            }
            case 5: { // 6. Sorpresa: se estira, tiembla y se asienta.
                float a = 4f * density;
                return seq(sy(1.14f, 140, OUT_QUAD),
                        tremble(a), tremble(a), tremble(a),
                        sy(1f, 260, OUT_BACK));
            }
            case 6: // 7. Asiente dos veces.
                return seq(sy(0.88f, 160, OUT_QUAD), sy(1f, 160, IN_OUT_QUAD),
                        sy(0.84f, 180, OUT_QUAD), sy(1f, 260, OUT_BACK));
            case 7: { // 8. «No»: de lado a lado con un poco de inclinación.
                float a = 9f * density;
                float b = 7f * density;
                return seq(
                        par(tx(-a, 90, OUT_QUAD), rot(-4, 90, LINEAR)),
                        par(tx(a, 160, IN_OUT_QUAD), rot(4, 160, LINEAR)),
                        par(tx(-b, 150, IN_OUT_QUAD), rot(-3, 150, LINEAR)),
                        par(tx(0f, 100, OUT_QUAD), rot(0, 100, LINEAR)));
            }
            case 8: // 9. Tres saltitos, cada uno más bajo.
                return seq(ty(-h * 0.10f, 150, OUT_QUAD), ty(0f, 150, IN_QUAD),
                        ty(-h * 0.065f, 130, OUT_QUAD), ty(0f, 130, IN_QUAD),
                        ty(-h * 0.03f, 110, OUT_QUAD), ty(0f, 110, IN_QUAD));
            case 9: // 10. Parpadeo: se desvanece y reaparece dos veces.
                return seq(alpha(0.2f, 140), alpha(1f, 140), alpha(0.2f, 140), alpha(1f, 220));
            case 10: // 11. Curioso: se inclina, aguanta y se inclina al otro lado.
                return seq(
                        par(rot(-12, 260, OUT_QUAD), scale(1.04f, 260, LINEAR)),
                        pause(220),
                        rot(12, 360, IN_OUT_QUAD),
                        pause(220),
                        par(rot(0, 260, IN_OUT_QUAD), scale(1f, 260, LINEAR)));
            case 11: // 12. Acordeón: ancho y bajo, luego estrecho y alto.
                return seq(
                        par(sx(1.14f, 150, OUT_QUAD), sy(0.88f, 150, OUT_QUAD)),
                        par(sx(0.9f, 200, IN_OUT_QUAD), sy(1.1f, 200, IN_OUT_QUAD)),
                        par(sx(1.08f, 180, IN_OUT_QUAD), sy(0.94f, 180, IN_OUT_QUAD)),
                        par(sx(1f, 240, OUT_BACK), sy(1f, 240, OUT_BACK)));
            case 12: // 13. Espejo: se da la vuelta, espera y vuelve.
                return seq(flip(180f, 420, IN_OUT_CUBIC), pause(200), flip(0f, 420, IN_OUT_CUBIC));
            case 13: // 14. Lucimiento: gran salto dando una vuelta entera.
                return seq(
                        sy(0.86f, 130, OUT_QUAD),
                        par(sy(1.05f, 220, LINEAR), ty(-h * 0.28f, 380, OUT_QUAD), flip(360f, 760, IN_OUT_CUBIC)),
                        par(ty(0f, 380, OUT_BOUNCE), sy(1f, 380, LINEAR)));
            default: { // 15. Contoneo: se mece de pie en pie como un pingüino.
                float dx = w * 0.03f;
                return seq(
                        par(rot(10, 200, IN_OUT_QUAD), tx(dx, 200, IN_OUT_QUAD)),
                        par(rot(-10, 360, IN_OUT_QUAD), tx(-dx, 360, IN_OUT_QUAD)),
                        par(rot(10, 360, IN_OUT_QUAD), tx(dx, 360, IN_OUT_QUAD)),
                        par(rot(0, 200, IN_OUT_QUAD), tx(0f, 200, IN_OUT_QUAD)));
            }
        }
    }

    private AnimatorSet tremble(float amplitude) {
        return seq(tx(amplitude, 40, LINEAR), tx(-amplitude, 80, LINEAR), tx(0f, 40, LINEAR));
    }

    // --- Utilidades ------------------------------------------------------------------------

    private AnimatorSet seq(Animator... animators) {
        AnimatorSet set = new AnimatorSet();
        set.playSequentially(animators);
        return set;
    }

    private AnimatorSet par(Animator... animators) {
        AnimatorSet set = new AnimatorSet();
        set.playTogether(animators);
        return set;
    }

    private Animator to(Property<View, Float> property, float value, long ms, TimeInterpolator interpolator) {
        ObjectAnimator animator = ObjectAnimator.ofFloat(logo, property, value);
        animator.setDuration(ms);
        animator.setInterpolator(interpolator);
        return animator;
    }

    private Animator tx(float v, long ms, TimeInterpolator i) {
        return to(View.TRANSLATION_X, v, ms, i);
    }

    private Animator ty(float v, long ms, TimeInterpolator i) {
        return to(View.TRANSLATION_Y, v, ms, i);
    }

    private Animator rot(float v, long ms, TimeInterpolator i) {
        return to(View.ROTATION, v, ms, i);
    }

    private Animator flip(float v, long ms, TimeInterpolator i) {
        return to(View.ROTATION_Y, v, ms, i);
    }

    private Animator sx(float v, long ms, TimeInterpolator i) {
        return to(View.SCALE_X, v, ms, i);
    }

    private Animator sy(float v, long ms, TimeInterpolator i) {
        return to(View.SCALE_Y, v, ms, i);
    }

    private Animator scale(float v, long ms, TimeInterpolator i) {
        return par(sx(v, ms, i), sy(v, ms, i));
    }

    private Animator alpha(float v, long ms) {
        return to(View.ALPHA, v, ms, LINEAR);
    }

    private Animator pause(long ms) {
        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(ms);
        return animator;
    }

    /** Círculo del color de acento detrás del robot, para el destello de «ya se puede tocar». */
    private static final class Halo extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float scale = 0.7f;
        private float opacity;

        Halo() {
            paint.setColor(0xFF21A69B);
        }

        void setScale(float scale) {
            this.scale = scale;
            invalidateSelf();
        }

        void setOpacity(float opacity) {
            this.opacity = opacity;
            invalidateSelf();
        }

        @Override
        public void draw(Canvas canvas) {
            if (opacity <= 0f) {
                return;
            }
            Rect b = getBounds();
            float diameter = Math.min(b.width(), b.height()) * 0.85f * scale;
            paint.setAlpha(Math.round(255f * opacity));
            canvas.drawCircle(b.exactCenterX(), b.exactCenterY(), diameter / 2f, paint);
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
