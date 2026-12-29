package org.openit5.weather;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/**
 * Offline cache for the last weather payload and persistent user preferences.
 */
public final class WeatherCache {

    public static final double DEFAULT_LAT = 19.4326;
    public static final double DEFAULT_LON = -99.1332;

    private static final String PREFS_NAME = "weather";
    private static final String KEY_IMPERIAL = "imperial";
    private static final String KEY_LAST_LAT = "last_lat";
    private static final String KEY_LAST_LON = "last_lon";
    private static final String KEY_HAS_GPS = "has_gps";
    private static final String CACHE_FILE = "last_weather.json";

    private WeatherCache() {}

    public static boolean isImperial(Context ctx) {
        return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_IMPERIAL, false);
    }

    public static void setImperial(Context ctx, boolean imperial) {
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_IMPERIAL, imperial)
                .commit();
    }

    public static boolean hasSavedGps(Context ctx) {
        return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_HAS_GPS, false);
    }

    public static double getLastLat(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if (!sp.getBoolean(KEY_HAS_GPS, false)) return DEFAULT_LAT;
        return Double.longBitsToDouble(sp.getLong(KEY_LAST_LAT, Double.doubleToRawLongBits(DEFAULT_LAT)));
    }

    public static double getLastLon(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if (!sp.getBoolean(KEY_HAS_GPS, false)) return DEFAULT_LON;
        return Double.longBitsToDouble(sp.getLong(KEY_LAST_LON, Double.doubleToRawLongBits(DEFAULT_LON)));
    }

    public static void saveLocation(Context ctx, double lat, double lon) {
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_HAS_GPS, true)
                .putLong(KEY_LAST_LAT, Double.doubleToRawLongBits(lat))
                .putLong(KEY_LAST_LON, Double.doubleToRawLongBits(lon))
                .commit();
    }

    public static void saveJson(Context ctx, String rawJson, double lat, double lon) {
        if (rawJson == null || rawJson.length() == 0) return;
        File out = new File(ctx.getFilesDir(), CACHE_FILE);
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(out, false);
            fos.write(rawJson.getBytes("UTF-8"));
            fos.flush();
        } catch (Exception ignored) {
        } finally {
            if (fos != null) {
                try { fos.close(); } catch (Exception ignored) {}
            }
        }
        if (Double.isNaN(lat) || Double.isNaN(lon)) return;
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if (sp.getBoolean(KEY_HAS_GPS, false)) {
            sp.edit()
                    .putLong(KEY_LAST_LAT, Double.doubleToRawLongBits(lat))
                    .putLong(KEY_LAST_LON, Double.doubleToRawLongBits(lon))
                    .commit();
        }
    }

    public static String loadJson(Context ctx) {
        File inFile = new File(ctx.getFilesDir(), CACHE_FILE);
        if (!inFile.isFile()) return null;
        FileInputStream fis = null;
        try {
            fis = new FileInputStream(inFile);
            ByteArrayOutputStream bos = new ByteArrayOutputStream(2048);
            byte[] buf = new byte[1024];
            int n;
            while ((n = fis.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
            return new String(bos.toByteArray(), "UTF-8");
        } catch (Exception ignored) {
            return null;
        } finally {
            if (fis != null) {
                try { fis.close(); } catch (Exception ignored) {}
            }
        }
    }
}
