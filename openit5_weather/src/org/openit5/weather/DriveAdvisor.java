package org.openit5.weather;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Generates concise driving safety advisories (ES/EN) from the active WeatherData snapshot.
 */
public final class DriveAdvisor {

    public static final int MAX_ALERTS = 3;

    private DriveAdvisor() {}

    public static List<String> buildAlerts(WeatherData data) {
        List<String> alerts = new ArrayList<String>();
        if (data == null || !data.ok || data.current == null) {
            return alerts;
        }
        WeatherData.Current c = data.current;
        boolean imp = data.isImperial();

        // Thunderstorm
        if (c.code >= 95 && c.code <= 99) {
            alerts.add(I18n.t(
                    "TORMENTA: reduce velocidad y evita encharcamientos",
                    "STORM: slow down and watch for flooding"));
        }

        // Ice risk
        double iceThreshold = imp ? 37.0 : 3.0;
        if (c.temp <= iceThreshold || c.code == 48 || c.code == 56 || c.code == 57 || c.code == 66 || c.code == 67) {
            alerts.add(I18n.t(
                    "HIELO POSIBLE: precaución en puentes y curva fría",
                    "ICE RISK: use caution on bridges and cold curves"));
        }

        // Heavy rain
        if (c.code == 63 || c.code == 65 || c.code == 81 || c.code == 82 || c.precip >= 4.0) {
            alerts.add(I18n.t(
                    "LLUVIA FUERTE: aumenta distancia y enciende luces",
                    "HEAVY RAIN: increase following distance, lights on"));
        }

        // Fog / low visibility
        if (c.code == 45 || c.code == 48 || (c.visibilityM >= 0 && c.visibilityM < 1000)) {
            alerts.add(I18n.t(
                    "NIEBLA / BAJA VISIBILIDAD: usa luces bajas o neblineros",
                    "FOG / LOW VISIBILITY: use low beams or fog lights"));
        }

        // Strong wind gusts
        double gustThreshold = imp ? 37.0 : 60.0;
        if (c.gust >= gustThreshold) {
            String unit = imp ? "mph" : "km/h";
            alerts.add(I18n.t(
                    String.format(Locale.US, "RÁFAGAS %.0f %s: sujeta firme el volante", c.gust, unit),
                    String.format(Locale.US, "GUSTS %.0f %s: keep a firm grip on wheel", c.gust, unit)));
        }

        // High UV
        if (data.daily.size() > 0 && data.daily.get(0).uv >= 8.0 && c.isDay) {
            alerts.add(I18n.t(
                    String.format(Locale.US, "UV ALTO (%.0f): usa lentes de sol", data.daily.get(0).uv),
                    String.format(Locale.US, "HIGH UV (%.0f): sunglasses recommended", data.daily.get(0).uv)));
        }

        // Sunset within 60 minutes
        if (c.isDay && data.daily.size() > 0) {
            int minsToSunset = minutesUntil(data.daily.get(0).sunset);
            if (minsToSunset >= 0 && minsToSunset <= 60) {
                alerts.add(I18n.t(
                        "ATARDECER EN " + minsToSunset + " MIN (" + data.daily.get(0).sunset + "): prepara luces",
                        "SUNSET IN " + minsToSunset + " MIN (" + data.daily.get(0).sunset + "): lights ready"));
            }
        }

        if (alerts.size() > MAX_ALERTS) {
            return new ArrayList<String>(alerts.subList(0, MAX_ALERTS));
        }
        return alerts;
    }

    public static String aheadSummary(WeatherData data, double bearingDeg, double distanceKm) {
        if (data == null || data.ahead == null) {
            return I18n.t("Sin datos del punto adelantado", "No ahead-of-route data yet");
        }
        WeatherData.Ahead a = data.ahead;
        String dir = GeoAhead.cardinal(bearingDeg);
        String tempUnit = data.isImperial() ? "°F" : "°C";
        String cond = WeatherCodes.label(a.code);
        return String.format(Locale.US,
                I18n.t("En %.0f km (%s): %s · %.0f%s", "In %.0f km (%s): %s · %.0f%s"),
                distanceKm, dir, cond, a.temp, tempUnit);
    }

    private static int minutesUntil(String hhmm) {
        if (hhmm == null || hhmm.length() < 5) return -1;
        int colon = hhmm.indexOf(':');
        if (colon <= 0 || colon >= hhmm.length() - 1) return -1;
        try {
            int hh = Integer.parseInt(hhmm.substring(0, colon).trim());
            int mm = Integer.parseInt(hhmm.substring(colon + 1, Math.min(hhmm.length(), colon + 3)).trim());
            Calendar now = Calendar.getInstance();
            int nowMins = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
            int targetMins = hh * 60 + mm;
            return targetMins - nowMins;
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }
}
