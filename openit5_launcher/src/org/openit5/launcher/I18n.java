package org.openit5.launcher;

import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

/**
 * Automatic Spanish / English localization synchronized with the head unit locale.
 */
public final class I18n {

    private static volatile boolean spanish = detectDefaultSpanish();

    private I18n() {}

    private static boolean detectDefaultSpanish() {
        Locale loc = Locale.getDefault();
        return loc != null && loc.getLanguage() != null
                && loc.getLanguage().toLowerCase(Locale.US).startsWith("es");
    }

    public static boolean sync(Context ctx) {
        Locale loc = null;
        if (ctx != null && ctx.getResources() != null) {
            Configuration cfg = ctx.getResources().getConfiguration();
            if (cfg != null && cfg.locale != null) {
                loc = cfg.locale;
            }
        }
        if (loc == null) {
            loc = Locale.getDefault();
        }
        boolean isEs = loc != null && loc.getLanguage() != null
                && loc.getLanguage().toLowerCase(Locale.US).startsWith("es");
        boolean changed = (isEs != spanish);
        spanish = isEs;
        return changed;
    }

    public static boolean isSpanish() {
        return spanish;
    }

    public static String t(String es, String en) {
        return spanish ? es : en;
    }
}
