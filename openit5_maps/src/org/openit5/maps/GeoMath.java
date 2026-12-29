package org.openit5.maps;

import java.util.Locale;

/**
 * Web Mercator (EPSG:3857) projection, geodesy, formatting, and ASCII search folding.
 * Pure Java, Android API 10 safe.
 */
public final class GeoMath {

    public static final double MAX_LAT = 85.05112878;
    public static final double MIN_LAT = -85.05112878;
    public static final double EARTH_RADIUS_M = 6371008.8;
    public static final double EARTH_CIRCUMFERENCE_M = 40075016.68557849;
    public static final int TILE_SIZE = 256;

    private static final String[] CARDINALS_EN = { "N", "NE", "E", "SE", "S", "SW", "W", "NW" };
    private static final String[] CARDINALS_ES = { "N", "NE", "E", "SE", "S", "SO", "O", "NO" };

    private GeoMath() {}

    public static double clampLat(double lat) {
        if (lat < MIN_LAT) return MIN_LAT;
        if (lat > MAX_LAT) return MAX_LAT;
        return lat;
    }

    public static double normalizeLon(double lon) {
        while (lon < -180.0) lon += 360.0;
        while (lon > 180.0) lon -= 360.0;
        return lon;
    }

    public static double lonToTileX(double lon, double zoom) {
        double n = Math.pow(2.0, zoom);
        return ((lon + 180.0) / 360.0) * n;
    }

    public static double latToTileY(double lat, double zoom) {
        double clamped = clampLat(lat);
        double latRad = Math.toRadians(clamped);
        double n = Math.pow(2.0, zoom);
        return (1.0 - Math.log(Math.tan(latRad) + 1.0 / Math.cos(latRad)) / Math.PI) * 0.5 * n;
    }

    public static double tileXToLon(double x, double zoom) {
        double n = Math.pow(2.0, zoom);
        return x / n * 360.0 - 180.0;
    }

    public static double tileYToLat(double y, double zoom) {
        double n = Math.pow(2.0, zoom);
        double latRad = Math.atan(Math.sinh(Math.PI * (1.0 - 2.0 * y / n)));
        return Math.toDegrees(latRad);
    }

    public static double metersPerPixel(double lat, double zoom) {
        double latRad = Math.toRadians(clampLat(lat));
        return Math.cos(latRad) * EARTH_CIRCUMFERENCE_M / (TILE_SIZE * Math.pow(2.0, zoom));
    }

    public static double distanceMeters(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a1 = Math.toRadians(lat1);
        double a2 = Math.toRadians(lat2);
        double sinLat = Math.sin(dLat * 0.5);
        double sinLon = Math.sin(dLon * 0.5);
        double h = sinLat * sinLat + Math.cos(a1) * Math.cos(a2) * sinLon * sinLon;
        if (h > 1.0) h = 1.0;
        return 2.0 * EARTH_RADIUS_M * Math.atan2(Math.sqrt(h), Math.sqrt(1.0 - h));
    }

    public static float bearingDegrees(double lat1, double lon1, double lat2, double lon2) {
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double dLon = Math.toRadians(lon2 - lon1);
        double y = Math.sin(dLon) * Math.cos(phi2);
        double x = Math.cos(phi1) * Math.sin(phi2)
                - Math.sin(phi1) * Math.cos(phi2) * Math.cos(dLon);
        double deg = Math.toDegrees(Math.atan2(y, x));
        return normalizeAngle360((float) deg);
    }

    public static float normalizeAngle360(float deg) {
        float r = deg % 360f;
        if (r < 0f) r += 360f;
        return r;
    }

    public static float shortestAngleDelta(float fromDeg, float toDeg) {
        float d = (toDeg - fromDeg) % 360f;
        if (d > 180f) d -= 360f;
        if (d < -180f) d += 360f;
        return d;
    }

    public static String bearingToCardinal(float deg) {
        float norm = normalizeAngle360(deg);
        int idx = Math.round(norm / 45f) & 7;
        return I18n.isSpanish() ? CARDINALS_ES[idx] : CARDINALS_EN[idx];
    }

    public static String formatDistance(double meters, boolean miles) {
        if (meters < 0) meters = 0;
        if (miles) {
            double feet = meters * 3.28084;
            if (feet < 1000.0) {
                return String.format(Locale.US, "%d ft", Math.round(feet / 10.0) * 10L);
            }
            double mi = meters / 1609.344;
            if (mi < 10.0) {
                return String.format(Locale.US, "%.1f mi", mi);
            }
            return String.format(Locale.US, "%.0f mi", mi);
        } else {
            if (meters < 1000.0) {
                return String.format(Locale.US, "%d m", Math.round(meters / 10.0) * 10L);
            }
            double km = meters / 1000.0;
            if (km < 10.0) {
                return String.format(Locale.US, "%.1f km", km);
            }
            return String.format(Locale.US, "%.0f km", km);
        }
    }

    public static String formatSpeed(float kmh, boolean miles) {
        float v = kmh < 0f ? 0f : kmh;
        if (miles) {
            v = v * 0.62137119f;
        }
        return String.format(Locale.US, "%d", Math.round(v));
    }

    public static String formatCoord(double lat, double lon) {
        return String.format(Locale.US, "%.5f, %.5f", lat, lon);
    }

    public static String formatDuration(long totalSeconds) {
        if (totalSeconds < 0) totalSeconds = 0;
        long h = totalSeconds / 3600L;
        long m = (totalSeconds % 3600L) / 60L;
        long s = totalSeconds % 60L;
        if (h > 0) {
            return String.format(Locale.US, "%d:%02d:%02d", h, m, s);
        }
        return String.format(Locale.US, "%02d:%02d", m, s);
    }

    public static String formatEta(double distanceMeters, float speedKmh) {
        // Use realistic fallback average (50 km/h) when stopped
        double spd = speedKmh > 8f ? speedKmh : 50.0;
        double hours = (distanceMeters / 1000.0) / spd;
        long mins = Math.max(1L, Math.round(hours * 60.0));
        if (mins < 60L) {
            return mins + " min";
        }
        long h = mins / 60L;
        long m = mins % 60L;
        return String.format(Locale.US, "%dh %02dm", h, m);
    }

    /**
     * Normalizes text to lowercase ASCII by folding common Spanish and Latin diacritics.
     * Avoids regex allocation for Gingerbread performance.
     */
    public static String normalizeText(String s) {
        if (s == null || s.length() == 0) return "";
        StringBuilder out = new StringBuilder(s.length());
        boolean lastSpace = true;
        for (int i = 0; i < s.length(); i++) {
            char c = Character.toLowerCase(s.charAt(i));
            char folded = foldChar(c);
            if (folded == ' ' || folded == '\t' || folded == '\n' || folded == '\r') {
                if (!lastSpace) {
                    out.append(' ');
                    lastSpace = true;
                }
            } else {
                out.append(folded);
                lastSpace = false;
            }
        }
        int len = out.length();
        if (len > 0 && out.charAt(len - 1) == ' ') {
            out.deleteCharAt(len - 1);
        }
        return out.toString();
    }

    private static char foldChar(char c) {
        switch (c) {
            case '\u00e0': case '\u00e1': case '\u00e2': case '\u00e3': case '\u00e4': case '\u00e5':
                return 'a';
            case '\u00e7':
                return 'c';
            case '\u00e8': case '\u00e9': case '\u00ea': case '\u00eb':
                return 'e';
            case '\u00ec': case '\u00ed': case '\u00ee': case '\u00ef':
                return 'i';
            case '\u00f1':
                return 'n';
            case '\u00f2': case '\u00f3': case '\u00f4': case '\u00f5': case '\u00f6':
                return 'o';
            case '\u00f9': case '\u00fa': case '\u00fb': case '\u00fc':
                return 'u';
            case '\u00fd': case '\u00ff':
                return 'y';
            default:
                return c;
        }
    }
}
