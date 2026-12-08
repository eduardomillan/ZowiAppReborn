package edu.millanet.zowi.utils;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import edu.millanet.zowi.components.makerboxdialogs.MakerBoxDialog;
import edu.millanet.zowi.components.makerboxdialogs.MakerBoxDialogScrollable;
import java.lang.ref.WeakReference;
import java.util.ArrayList;

/**
 * Smart TV: gestiona a dónde va el foco de la cruceta en toda la actividad.
 *
 * <ul>
 * <li>El foco siempre está en la capa que ve el usuario: con un diálogo abierto no puede salir de él, y
 * al cerrarlo vuelve a lo que tenía antes.</li>
 * <li>Al entrar en una pantalla con varias opciones (Ajustes, Logros, Inicio...) el foco pasa al primer
 * elemento.</li>
 * </ul>
 *
 * En móviles y tablets no hace nada.
 */
public final class TvFocusManager {
    private static final long INITIAL_FOCUS_DELAY_MS = 400L;
    private static final int INITIAL_FOCUS_ATTEMPTS = 12;

    private final Activity activity;
    private final View decor;
    private View overlay;
    private WeakReference<View> focusBeforeOverlay;
    private boolean redirecting;

    private TvFocusManager(Activity activity) {
        this.activity = activity;
        this.decor = activity.getWindow().getDecorView();
    }

    public static void install(Activity activity) {
        if (!DeviceUtils.isTelevision(activity)) {
            return;
        }
        TvFocusManager manager = new TvFocusManager(activity);
        TvFocus.allowFocusInsideBoxes(manager.decor);
        manager.start();
    }

    private void start() {
        ViewTreeObserver observer = decor.getViewTreeObserver();
        observer.addOnGlobalFocusChangeListener(new ViewTreeObserver.OnGlobalFocusChangeListener() {
            @Override
            public void onGlobalFocusChanged(View oldFocus, View newFocus) {
                confineFocus(oldFocus, newFocus);
            }
        });
        observer.addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                checkOverlay();
            }
        });
        scheduleInitialFocus(INITIAL_FOCUS_DELAY_MS, INITIAL_FOCUS_ATTEMPTS);
    }

    // --- Capa superior -----------------------------------------------------------------------

    /** El último diálogo visible en el árbol es el que se dibuja encima de todo. */
    public static View topOverlay(View root) {
        View found = null;
        if (root.getVisibility() != View.VISIBLE) {
            return null;
        }
        if (root instanceof MakerBoxDialog || root instanceof MakerBoxDialogScrollable) {
            found = root;
        }
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                View inner = topOverlay(group.getChildAt(i));
                if (inner != null) {
                    found = inner;
                }
            }
        }
        return found;
    }

    private static boolean isInside(View view, View ancestor) {
        if (view == ancestor) {
            return true;
        }
        for (android.view.ViewParent parent = view.getParent(); parent != null; parent = parent.getParent()) {
            if (parent == ancestor) {
                return true;
            }
        }
        return false;
    }

    /** Si el foco cae fuera del diálogo abierto (cruceta, código...), se devuelve dentro. */
    private void confineFocus(View oldFocus, View newFocus) {
        if (redirecting || newFocus == null) {
            return;
        }
        View top = topOverlay(decor);
        if (top == null || isInside(newFocus, top)) {
            return;
        }
        redirecting = true;
        try {
            if (oldFocus != null && isInside(oldFocus, top) && oldFocus.isShown() && oldFocus.requestFocus()) {
                return;
            }
            focusInto(top, 5);
        } finally {
            redirecting = false;
        }
    }

    private void checkOverlay() {
        View top = topOverlay(decor);
        if (top == overlay) {
            return;
        }
        View previous = overlay;
        overlay = top;
        if (top != null) {
            View focused = activity.getCurrentFocus();
            if (previous == null && focused != null && !isInside(focused, top)) {
                focusBeforeOverlay = new WeakReference<View>(focused);
            }
            if (focused == null || !isInside(focused, top)) {
                focusInto(top, 5);
            }
        } else {
            View saved = focusBeforeOverlay != null ? focusBeforeOverlay.get() : null;
            focusBeforeOverlay = null;
            if (saved != null && saved.isShown() && saved.requestFocusFromTouch()) {
                return;
            }
            scheduleInitialFocus(100L, 5);
        }
    }

    /** Pasa el foco al primer elemento que se pueda seleccionar dentro del diálogo. */
    private void focusInto(final View dialog, final int attemptsLeft) {
        dialog.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (dialog.getVisibility() != View.VISIBLE) {
                    return;
                }
                View focused = activity.getCurrentFocus();
                if (focused != null && isInside(focused, dialog)) {
                    return;
                }
                View target = firstFocusable(dialog);
                if (target != null && target.requestFocusFromTouch()) {
                    return;
                }
                if (attemptsLeft > 0) {
                    focusInto(dialog, attemptsLeft - 1);
                }
            }
        }, 150L);
    }

    // --- Primer elemento ---------------------------------------------------------------------

    private void scheduleInitialFocus(long delay, final int attemptsLeft) {
        decor.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (activity.isFinishing() || activity.isDestroyed()) {
                    return;
                }
                View focused = activity.getCurrentFocus();
                if (focused != null && focused.isShown() && !isDecorativeImage(focused)
                        && !isScrollContainer(focused)) {
                    return;
                }
                if (topOverlay(decor) != null) {
                    return; // lo atiende checkOverlay()
                }
                View content = activity.findViewById(android.R.id.content);
                View first = content != null ? firstFocusable(content) : null;
                if (first != null && first.requestFocusFromTouch()) {
                    return;
                }
                if (attemptsLeft > 0) {
                    scheduleInitialFocus(300L, attemptsLeft - 1);
                }
            }
        }, delay);
    }

    /** Contenedores que se desplazan: pueden tener el foco, pero no son una opción. */
    public static boolean isScrollContainer(View view) {
        return view instanceof android.widget.ScrollView
                || view instanceof android.widget.HorizontalScrollView
                || view instanceof androidx.core.widget.NestedScrollView
                || view instanceof androidx.recyclerview.widget.RecyclerView
                || view instanceof android.widget.AbsListView;
    }

    private static boolean isDecorativeImage(View view) {
        return view instanceof android.widget.ImageView && !(view instanceof android.widget.ImageButton);
    }

    /** Primer elemento seleccionable en el orden del árbol (las páginas ocultas de un ViewPager no cuentan). */
    public static View firstFocusable(View root) {
        ArrayList<View> focusables = new ArrayList<View>();
        root.addFocusables(focusables, View.FOCUS_DOWN, View.FOCUSABLES_ALL);
        View fallback = null;
        for (View view : focusables) {
            if (view.isShown() && view.getWidth() > 0 && view.getHeight() > 0 && view.isEnabled()) {
                // Las imágenes decorativas (el Zowi de la portada) no son un buen punto de partida.
                if (isScrollContainer(view)) {
                    continue; // tiene opciones dentro; el contenedor no es un elemento
                }
                if (isDecorativeImage(view)) {
                    if (fallback == null) {
                        fallback = view;
                    }
                    continue;
                }
                return view;
            }
        }
        if (fallback != null) {
            return fallback;
        }
        return null;
    }
}
