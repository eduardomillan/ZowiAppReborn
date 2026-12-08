package edu.millanet.zowi.utils;

import android.app.UiModeManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Configuration;

/** Tipo de dispositivo en el que corre la app. */
public final class DeviceUtils {
    private DeviceUtils() {
    }

    /**
     * Smart TV / Android TV: se maneja con mando a distancia (cruceta + OK) o puntero,
     * donde los gestos de mantener y arrastrar son incómodos. Móviles y tablets no cambian.
     */
    public static boolean isTelevision(Context context) {
        UiModeManager uiModeManager = (UiModeManager) context.getSystemService(Context.UI_MODE_SERVICE);
        if (uiModeManager != null
                && uiModeManager.getCurrentModeType() == Configuration.UI_MODE_TYPE_TELEVISION) {
            return true;
        }
        PackageManager packageManager = context.getPackageManager();
        return packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
                || packageManager.hasSystemFeature("android.software.leanback_only");
    }
}
