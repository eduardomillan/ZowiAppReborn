package edu.millanet.zowi.utils;

import android.app.Activity;
import android.content.Context;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import edu.millanet.zowi.BuildConfig;
import edu.millanet.zowi.R;
import edu.millanet.zowi.admin.AdminSwitches;
import edu.millanet.zowi.admin.KeySequenceDetector;

/**
 * Atajos de administración, como los de ZowiDesktop (ver {@code docs/project/ACHIEVEMENTS.md}). Uno por pantalla
 * (lo crea {@code BaseActivity}). Tres formas de llegar, para tableta, móvil, teclado y Smart TV:
 * <ul>
 *   <li><b>Teclado</b>: {@code Ctrl+Mayús+L} (bloqueo por logros), {@code Ctrl+Mayús+A} (capa de logros) y
 *       {@code Ctrl+Mayús+Q} (espera tras suspender un cuestionario), los mismos que en Desktop.</li>
 *   <li><b>Toques</b>: 7 toques seguidos en la etiqueta de la versión (arriba a la izquierda), como el «número
 *       de compilación» de las opciones para desarrolladores de Android. Abre el diálogo.</li>
 *   <li><b>Mando de la TV o flechas</b>: ↑ ↑ ↓ ↓ ← → ← →. Abre el diálogo.</li>
 * </ul>
 * Solo existen si se permiten ({@link #allowed}): en las versiones de depuración siempre; en las demás, si
 * {@code app_config.properties} pone {@code achievements_allow_shortcuts=true} (en Desktop, el fichero del sistema).
 * Además reconoce, en cualquier pantalla que lo pida, la secuencia de las esquinas del truco de Logros con las
 * flechas: ↓ ← ↑ → ↑ ← (abajo a la izquierda, arriba a la derecha, arriba a la izquierda).
 */
public final class AdminShortcuts {

    /** Nombre de la secuencia de las esquinas (el truco de Logros con el mando). */
    public static final String SEQUENCE_CORNERS = "corners";
    private static final String SEQUENCE_ADMIN = "admin";
    private static final int TAPS_NEEDED = 7;
    private static final int TAPS_BEFORE_HINT = 3;
    private static final long TAP_GAP_MS = 1500;

    /** Lo que hace la pantalla con la secuencia de las esquinas. */
    public interface SequenceListener {
        void onKeySequence(String name);
    }

    private final Activity activity;
    private final KeySequenceDetector sequences;
    private int taps;
    private long lastTapMs;
    private float downX, downY;
    private Toast hint;

    public AdminShortcuts(Activity activity) {
        this.activity = activity;
        // Se registra cada secuencia SIN su primera tecla: en modo táctil (tableta con teclado o mando
        // Bluetooth, tras haber tocado la pantalla) Android se queda la primera flecha para salir de ese
        // modo y no la entrega a la app. Quien teclea la secuencia entera la completa igual.
        // Documentadas: ↑ ↑ ↓ ↓ ← → ← → (opciones) y ↓ ← ↑ → ↑ ← (esquinas de Logros).
        Map<String, List<Integer>> seqs = new HashMap<>();
        seqs.put(SEQUENCE_ADMIN, Arrays.asList(KeyEvent.KEYCODE_DPAD_UP,
                KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT,
                KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT));
        seqs.put(SEQUENCE_CORNERS, Arrays.asList(KeyEvent.KEYCODE_DPAD_LEFT,
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_UP,
                KeyEvent.KEYCODE_DPAD_LEFT));
        this.sequences = new KeySequenceDetector(seqs, 1500, new java.util.HashSet<>());
    }

    /** Se permiten los atajos de administración. */
    public static boolean allowed(Context context) {
        return BuildConfig.DEBUG || "true".equalsIgnoreCase(AppConfig.get(context, "achievements_allow_shortcuts"));
    }

    /** El truco de las esquinas de Logros está activo ({@code achievements_easter_egg}, sí por defecto). */
    public static boolean easterEggEnabled(Context context) {
        return !"false".equalsIgnoreCase(AppConfig.get(context, "achievements_easter_egg"));
    }

    /** Teclas. Devuelve true si la consume (solo los atajos de Ctrl+Mayús). */
    public boolean onKey(KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN || event.getRepeatCount() > 0) return false;
        if (event.isCtrlPressed() && event.isShiftPressed()) {
            if (!allowed(activity)) return false;
            switch (event.getKeyCode()) {
                case KeyEvent.KEYCODE_L:
                    announce(AdminSwitches.current.toggleLockContent() ? R.string.achievements_lock_on : R.string.achievements_lock_off);
                    refresh();
                    return true;
                case KeyEvent.KEYCODE_A:
                    announce(AdminSwitches.current.toggleLayer() ? R.string.achievements_layer_on : R.string.achievements_layer_off);
                    refresh();
                    return true;
                case KeyEvent.KEYCODE_Q:
                    announce(AdminSwitches.current.toggleQuizWait() ? R.string.quiz_block_on : R.string.quiz_block_off);
                    refresh();
                    return true;
                default:
                    return false;
            }
        }
        String done = sequences.feed(event.getKeyCode(), SystemClock.uptimeMillis());
        if (SEQUENCE_ADMIN.equals(done)) {
            if (allowed(activity)) showDialog();
        } else if (done != null && activity instanceof SequenceListener) {
            ((SequenceListener) activity).onKeySequence(done);
        }
        return false;   // las flechas siguen moviendo el foco
    }

    /** Toques: cuenta los que caen en la etiqueta de la versión, sin quitárselos a lo que haya debajo. */
    public void onTouch(MotionEvent event, View versionBadge) {
        if (versionBadge == null || !allowed(activity)) return;
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            downX = event.getRawX();
            downY = event.getRawY();
            return;
        }
        if (event.getActionMasked() != MotionEvent.ACTION_UP) return;
        Rect r = new Rect();
        if (!versionBadge.getGlobalVisibleRect(r) || !r.contains((int) downX, (int) downY)
                || !r.contains((int) event.getRawX(), (int) event.getRawY())) {
            return;
        }
        long now = SystemClock.uptimeMillis();
        taps = (now - lastTapMs <= TAP_GAP_MS) ? taps + 1 : 1;
        lastTapMs = now;
        int left = TAPS_NEEDED - taps;
        if (left <= 0) {
            taps = 0;
            cancelHint();
            showDialog();
        } else if (taps >= TAPS_BEFORE_HINT) {
            cancelHint();
            hint = Toast.makeText(activity, activity.getString(R.string.admin_options_taps_left, left), Toast.LENGTH_SHORT);
            hint.show();
        }
    }

    /** El diálogo con los tres interruptores. Se aplican al pulsar Aceptar. */
    public void showDialog() {
        final AdminSwitches s = AdminSwitches.current;
        final boolean[] checked = {s.getLockContent(), s.getLayerEnabled(), s.getQuizWait()};
        String[] items = {
                activity.getString(R.string.admin_option_lock_content),
                activity.getString(R.string.admin_option_achievements),
                activity.getString(R.string.admin_option_quiz_wait)};
        new AlertDialog.Builder(activity)
                .setTitle(R.string.admin_options_title)
                .setMultiChoiceItems(items, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    boolean changed = false;
                    if (checked[0] != s.getLockContent()) {
                        s.setLockContent(checked[0]);
                        announce(checked[0] ? R.string.achievements_lock_on : R.string.achievements_lock_off);
                        changed = true;
                    }
                    if (checked[1] != s.getLayerEnabled()) {
                        s.setLayerEnabled(checked[1]);
                        announce(checked[1] ? R.string.achievements_layer_on : R.string.achievements_layer_off);
                        changed = true;
                    }
                    if (checked[2] != s.getQuizWait()) {
                        s.setQuizWait(checked[2]);
                        announce(checked[2] ? R.string.quiz_block_on : R.string.quiz_block_off);
                        changed = true;
                    }
                    if (changed) refresh();
                })
                .show();
    }

    private void announce(int stringRes) {
        Toast.makeText(activity.getApplicationContext(), stringRes, Toast.LENGTH_LONG).show();
    }

    private void cancelHint() {
        if (hint != null) {
            hint.cancel();
            hint = null;
        }
    }

    /** Vuelve a pintar la pantalla para que los bloqueos cambien al momento, sin reiniciar la app. */
    private void refresh() {
        activity.recreate();
    }
}
