package com.bq.zowi.utils;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import java.util.ArrayList;
import java.util.List;

/**
 * Permisos de Bluetooth en tiempo de ejecución.
 *
 * - Android 12+ (API 31): BLUETOOTH_CONNECT y BLUETOOTH_SCAN.
 * - Android 6-11 (API 23-30): ACCESS_FINE_LOCATION (necesario para el discovery).
 * - Android 5 (API 21-22): los permisos de instalación bastan.
 */
public final class BluetoothPermissions {
    public static final int REQUEST_PERMISSIONS = 4101;
    public static final int REQUEST_ENABLE_BT = 4102;

    private BluetoothPermissions() {
    }

    public static String[] required() {
        List<String> list = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            list.add(Manifest.permission.BLUETOOTH_CONNECT);
            list.add(Manifest.permission.BLUETOOTH_SCAN);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            list.add(Manifest.permission.ACCESS_FINE_LOCATION);
        }
        return list.toArray(new String[0]);
    }

    public static boolean hasAll(Context context) {
        for (String permission : required()) {
            if (ContextCompat.checkSelfPermission(context, permission)
                    != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    /** Pide los permisos que falten. Devuelve true si hubo que lanzar la petición. */
    public static boolean request(Activity activity) {
        if (hasAll(activity)) {
            return false;
        }
        ActivityCompat.requestPermissions(activity, required(), REQUEST_PERMISSIONS);
        return true;
    }

    /**
     * Pide al usuario que active el Bluetooth. Desde Android 13 las apps ya no
     * pueden hacerlo con BluetoothAdapter.enable(), hay que usar este diálogo del sistema.
     */
    public static boolean requestEnableIfNeeded(Activity activity) {
        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
        if (adapter == null || adapter.isEnabled() || !hasAll(activity)) {
            return false;
        }
        activity.startActivityForResult(
                new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE), REQUEST_ENABLE_BT);
        return true;
    }
}
