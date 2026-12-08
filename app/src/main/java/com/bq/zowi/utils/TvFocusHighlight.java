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
 * por un tinte verde claro translúcido. Los componentes que ya dibujan su propio borde naranja
 * (tiles, iconos de juegos y proyectos, flechas) se dejan como están. En móviles y tablets no hace nada.
 */
public final class TvFocusHighlight {
    /** Verde claro translúcido (20 %). */
    private static final int TINT = 0x3366D17A;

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
                || view instanceof ZowiAppView || view instanceof ImageButton
                || TvFocusManager.isScrollContainer(view);
    }

    private static void apply(View view) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            view.setDefaultFocusHighlightEnabled(false);
        }
        if (hasOwnHighlight(view) || view.getTag(R.id.tv_focus_previous_foreground) != null) {
            return;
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
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setColor(TINT);
        int width = view.getWidth();
        int height = view.getHeight();
        if (view instanceof android.widget.Button && width > 0 && height > 0) {
            // Los botones se marcan como los tiles: tinte y reborde perimetral del mismo verde.
            shape.setStroke(Math.round(view.getResources().getDisplayMetrics().density * 4), TINT);
            boolean roundish = Math.abs(width - height) < 0.25f * Math.max(width, height);
            shape.setCornerRadius(roundish ? Math.min(width, height) / 2f
                    : view.getResources().getDisplayMetrics().density * 12);
        }
        return shape;
    }
}
