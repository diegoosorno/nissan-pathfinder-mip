package com.pathfinder.dashboardr52;

import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

/**
 * Localización ligera Español / Inglés sincronizada automáticamente con el idioma
 * configurado en la Nissan Pathfinder (Configuration.locale / Locale.getDefault()).
 * Español si el código de idioma inicia con "es"; Inglés en cualquier otro caso.
 */
public final class I18n {

    private static volatile boolean spanish = detectDefaultSpanish();

    private I18n() {}

    private static boolean detectDefaultSpanish() {
        Locale loc = Locale.getDefault();
        return loc != null && loc.getLanguage() != null
                && loc.getLanguage().toLowerCase(Locale.US).startsWith("es");
    }

    /** Sincroniza el idioma activo a partir de la configuración actual de Android/HU. */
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

    public static String langCode() {
        return spanish ? "ES" : "EN";
    }

    /** Devuelve la cadena en español o inglés según el idioma activo del vehículo. */
    public static String t(String es, String en) {
        return spanish ? es : en;
    }
}
