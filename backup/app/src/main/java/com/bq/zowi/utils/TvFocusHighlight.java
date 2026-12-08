package com.bq.zowi.utils;

import android.app.Activity;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.ImageButton;
import com.bq.zowi.R;
import com.bq.zowi.components.games.MouthGridItemView;
import com.bq.zowi.components.home.ZowiAppView;
import com.bq.zowi.components.timeline.CommandTileView;

/**
 * Smart TV: cambia el resalte de foco gris que pone Android por defecto (botones, filas de ajustes...)
 * por un tinte naranja translúcido. Los componentes que ya dibujan su propio borde naranja
 * (tiles, iconos de juegos y proyectos, flechas) se dejan como están. En móviles y tablets no hace nada.
 */
public final class TvFocusHighlight {
    /** Naranja con bastante transparencia (~18 %). */
    private static final int TINT = 0x2EE67E22;

    private TvFocusHighlight() {
    }

    public static void install(Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || !DeviceUtils.isTelevision(activity)) {
            return;
        }
        activity.getWindow().getDecorView().getViewTreeObserver().addOnGlobalFocusChangeListener(
                new ViewTreeObserver.OnGlobalFocusChangeListener() {
                    @Override
                    public void onGlobalFocusChanged(View oldFocus, View newFocus) {
                        if (oldFocus != null) {
                            restore(oldFocus);
                        }
                        if (newFocus != null) {
                            apply(newFocus);
                        }
                    }
                });
    }

    private static boolean hasOwnHighlight(View view) {
        return view instanceof CommandTileView || view instanceof MouthGridItemView
                || view instanceof ZowiAppView || view instanceof ImageButton;
    }

    private static void apply(View view) {
        if (hasOwnHighlight(view) || view.getTag(R.id.tv_focus_previous_foreground) != null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            view.setDefaultFocusHighlightEnabled(false);
        }
        // Se guarda el foreground anterior (puede ser null) para devolverlo al perder el foco.
        view.setTag(R.id.tv_focus_previous_foreground, view.getForeground() != null ? view.getForeground() : Boolean.TRUE);
        view.setForeground(buildTint(view));
    }

    private static void restore(View view) {
        Object previous = view.getTag(R.id.tv_focus_previous_foreground);
        if (previous == null) {
            return;
        }
        view.setForeground(previous instanceof Drawable ? (Drawable) previous : null);
        view.setTag(R.id.tv_focus_previous_foreground, null);
    }

    private static Drawable buildTint(View view) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(TINT);
        int width = view.getWidth();
        int height = view.getHeight();
        boolean isButton = view instanceof android.widget.Button;
        if (isButton && width > 0 && height > 0) {
            // Botones redondos (esquinas, banderas) y en forma de píldora; las filas se quedan rectas.
            shape.setShape(GradientDrawable.RECTANGLE);
            shape.setCornerRadius(Math.min(width, height) / 2f);
        } else {
            shape.setShape(GradientDrawable.RECTANGLE);
        }
        return shape;
    }
}
