package edu.millanet.zowi.views;

import android.R;
import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import edu.millanet.zowi.BuildConfig;
import edu.millanet.zowi.presenters.BasePresenter;
import edu.millanet.zowi.utils.BluetoothPermissions;

/* JADX INFO: loaded from: classes.dex */
public abstract class BaseActivity<T extends BasePresenter<?, ?>> extends AppCompatActivity {
    private static final String VERSION_BADGE_TAG = "app_version_badge";
    private T presenter;
    private boolean permissionsRequested = false;
    /** Atajos de administración (teclado, 7 toques en la versión, flechas del mando). */
    private edu.millanet.zowi.utils.AdminShortcuts adminShortcuts;

    protected abstract T resolvePresenter();

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.presenter = (T) resolvePresenter();
        this.adminShortcuts = new edu.millanet.zowi.utils.AdminShortcuts(this);
    }

    @Override
    public boolean dispatchKeyEvent(android.view.KeyEvent event) {
        if (adminShortcuts != null && adminShortcuts.onKey(event)) return true;
        return super.dispatchKeyEvent(event);
    }

    @Override
    public boolean dispatchTouchEvent(android.view.MotionEvent event) {
        if (adminShortcuts != null) {
            adminShortcuts.onTouch(event, getWindow().getDecorView().findViewWithTag(VERSION_BADGE_TAG));
        }
        return super.dispatchTouchEvent(event);
    }

    @Override // androidx.appcompat.app.AppCompatActivity, android.app.Activity
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        this.presenter.onCreateView();
        String windowTitle = getString(edu.millanet.zowi.R.string.app_name) + " - " + BuildConfig.VERSION_NAME + " - " + screenName();
        setTitle(windowTitle);
        // Título también en la lista de apps recientes y en ventanas de escritorio.
        setTaskDescription(new android.app.ActivityManager.TaskDescription(windowTitle));
        ensureVersionBadgeIsVisible();
        // Smart TV: resalte de foco naranja translúcido en lugar del gris por defecto.
        edu.millanet.zowi.utils.TvFocusHighlight.install(this);
        // Smart TV: foco siempre en la capa superior y, al entrar, en el primer elemento.
        edu.millanet.zowi.utils.TvFocusManager.install(this);
    }

    @Override // androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        // Una sola petición por instancia, para no entrar en bucle si el usuario deniega.
        if (!permissionsRequested) {
            permissionsRequested = true;
            if (!BluetoothPermissions.request(this)) {
                BluetoothPermissions.requestEnableIfNeeded(this);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == BluetoothPermissions.REQUEST_PERMISSIONS && BluetoothPermissions.hasAll(this)) {
            BluetoothPermissions.requestEnableIfNeeded(this);
        }
    }

    @Override // androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onPause() {
        super.onPause();
    }

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onDestroy() {
        super.onDestroy();
        getPresenter().onDestroyView();
        getPresenter().unBindViewAndWireframe();
    }

    /* JADX INFO: Access modifiers changed from: protected */
    public T getPresenter() {
        if (this.presenter.getView() != this) {
            throw new IllegalArgumentException("Not Binded!");
        }
        return this.presenter;
    }

    protected final void setResolvedContentView(String layoutName, int fallbackLayoutId) {
        int layoutId = getResources().getIdentifier(layoutName, "layout", getPackageName());
        setContentView(layoutId != 0 ? layoutId : fallbackLayoutId);
    }

    protected final int resolveViewId(String viewIdName, int fallbackViewId) {
        int viewId = getResources().getIdentifier(viewIdName, "id", getPackageName());
        return viewId != 0 ? viewId : fallbackViewId;
    }

    protected final View findResolvedView(String viewIdName, int fallbackViewId) {
        return findViewById(resolveViewId(viewIdName, fallbackViewId));
    }

    @Override // androidx.appcompat.app.AppCompatActivity
    public void supportNavigateUpTo(Intent upIntent) {
        onBackPressed();
    }

    /** Nombre de la pantalla actual: SettingsViewActivity -> "Settings", ZowiSaysMinigameActivity -> "Zowi Says Minigame". */
    private String screenName() {
        String name = getClass().getSimpleName().replaceAll("(View)?Activity$", "");
        return name.replaceAll("([a-z])([A-Z])", "$1 $2");
    }

    private void ensureVersionBadgeIsVisible() {
        View root = getWindow().getDecorView();
        if (root.findViewWithTag(VERSION_BADGE_TAG) != null) {
            return;
        }
        TextView versionBadge = new TextView(this);
        versionBadge.setTag(VERSION_BADGE_TAG);
        // Título visible de la pantalla (igual que el de la ventana, como en ZowiDesktop).
        String versionText = getString(edu.millanet.zowi.R.string.app_name) + " - " + BuildConfig.VERSION_NAME + " - " + screenName();
        versionBadge.setText(versionText);
        versionBadge.setContentDescription(versionText);
        versionBadge.setTextColor(-1);
        versionBadge.setTextSize(2, 11.0f);
        // Pastilla oscura semitransparente: legible sobre fondos claros y oscuros.
        android.graphics.drawable.GradientDrawable pill = new android.graphics.drawable.GradientDrawable();
        pill.setColor(0x99000000);
        pill.setCornerRadius(dpToPx(10));
        versionBadge.setBackground(pill);
        versionBadge.setPadding(dpToPx(8), dpToPx(1), dpToPx(8), dpToPx(1));
        versionBadge.setClickable(false);
        versionBadge.setFocusable(false);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
        params.setMargins(dpToPx(8), dpToPx(1), dpToPx(8), dpToPx(8));
        addContentView(versionBadge, params);
    }

    private int dpToPx(int dp) {
        return Math.round(TypedValue.applyDimension(1, dp, getResources().getDisplayMetrics()));
    }

    @Override // android.app.Activity
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.home:
                onBackPressed();
                return true;
            default:
                return super.onOptionsItemSelected(item);
        }
    }
}
