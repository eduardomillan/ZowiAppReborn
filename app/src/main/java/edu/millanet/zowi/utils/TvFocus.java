package edu.millanet.zowi.utils;

import android.view.View;
import android.view.ViewGroup;
import edu.millanet.zowi.components.makerboxdialogs.MakerBox;

/**
 * Ayudas para navegar con el mando (cruceta) en Smart TV. En móviles y tablets no hacen nada.
 */
public final class TvFocus {
    private TvFocus() {
    }

    /** Hace que enlaces (TextView clicables) puedan recibir el foco de la cruceta. */
    public static void makeFocusable(View... views) {
        for (View view : views) {
            if (view != null && DeviceUtils.isTelevision(view.getContext())) {
                view.setFocusable(true);
                view.setClickable(true);
            }
        }
    }

    /**
     * Algunos MakerBox llevan blocksDescendants (para que no roben foco en el móvil), lo que deja a la
     * cruceta sin nada a lo que llegar. En TV se cambia en todo el árbol.
     */
    public static void allowFocusInsideBoxes(View root) {
        if (root == null || !DeviceUtils.isTelevision(root.getContext())) {
            return;
        }
        walk(root);
    }

    private static void walk(View view) {
        if (view instanceof MakerBox) {
            ((ViewGroup) view).setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                walk(group.getChildAt(i));
            }
        }
    }

    /** Da el foco a la vista en cuanto esté colocada (también si el teléfono está en modo táctil). */
    public static void focusWhenReady(final View view) {
        if (view == null || !DeviceUtils.isTelevision(view.getContext())) {
            return;
        }
        view.post(new Runnable() {
            @Override
            public void run() {
                if (view.getVisibility() == View.VISIBLE && view.isShown()) {
                    view.requestFocusFromTouch();
                }
            }
        });
    }
}
