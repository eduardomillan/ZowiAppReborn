package com.bq.zowi;

import android.app.Application;
import android.util.Log;
import com.bq.zowi.api.Logger;
import com.bq.zowi.injector.AndroidDependencyInjector;

/* JADX INFO: loaded from: classes.dex */
public class ZowiApplication extends Application {
    @Override // android.app.Application
    public void onCreate() {
        super.onCreate();
        if (BuildConfig.DEBUG) {
            com.bq.zowi.api.Log.INSTANCE.setDelegate(new LogcatLogger());
        }
        AndroidDependencyInjector.getInstance().setApplication(this);
        AndroidDependencyInjector.getInstance().init();
    }

    @Override // android.app.Application
    public void onTerminate() {
        super.onTerminate();
        AndroidDependencyInjector.getInstance().shutdown();
    }

    private static final class LogcatLogger implements Logger {
        private static final String TAG = "Zowi";

        private static String fmt(String message, Object[] args) {
            try {
                return args.length == 0 ? message : String.format(message, args);
            } catch (RuntimeException e) {
                return message;
            }
        }

        @Override public void d(String message, Object... args) { Log.d(TAG, fmt(message, args)); }
        @Override public void d(Throwable t, String message, Object... args) { Log.d(TAG, fmt(message, args), t); }
        @Override public void e(String message, Object... args) { Log.e(TAG, fmt(message, args)); }
        @Override public void e(Throwable t, String message, Object... args) { Log.e(TAG, fmt(message, args), t); }
        @Override public void i(String message, Object... args) { Log.i(TAG, fmt(message, args)); }
        @Override public void w(String message, Object... args) { Log.w(TAG, fmt(message, args)); }
    }
}
