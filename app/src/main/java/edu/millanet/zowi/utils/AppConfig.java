package edu.millanet.zowi.utils;

import android.content.Context;
import java.io.IOException;
import java.io.StringReader;
import java.util.Properties;

/** Lee los valores configurables de {@code assets/app_config.properties} (direcciones web, etc.). */
public final class AppConfig {
    private static final String APP_CONFIG_ASSET = "app_config.properties";

    private AppConfig() {
    }

    /** Devuelve el valor de la clave, o null si no existe o no se puede leer el archivo. */
    public static String get(Context context, String key) {
        String config = FileReader.readFielAsString(context.getAssets(), APP_CONFIG_ASSET);
        if (config == null) {
            return null;
        }
        Properties properties = new Properties();
        try {
            properties.load(new StringReader(config));
        } catch (IOException e) {
            return null;
        }
        String value = properties.getProperty(key);
        return value != null ? value.trim() : null;
    }
}
