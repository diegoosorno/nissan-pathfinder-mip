package org.openit5.weather;

/**
 * Spherical forward projection and distance helpers for ahead-on-route weather.
 */
public final class GeoAhead {

    private static final double EARTH_RADIUS_KM = 6371.0;

    private GeoAhead() {}

    public static double[] destinationPoint(double latDeg, double lonDeg, double bearingDeg, double distanceKm) {
        double lat1 = Math.toRadians(latDeg);
        double lon1 = Math.toRadians(lonDeg);
        double brng = Math.toRadians(bearingDeg);
        double ang = distanceKm / EARTH_RADIUS_KM;

        double sinLat1 = Math.sin(lat1);
        double cosLat1 = Math.cos(lat1);
        double sinAng = Math.sin(ang);
        double cosAng = Math.cos(ang);

        double sinLat2 = sinLat1 * cosAng + cosLat1 * sinAng * Math.cos(brng);
        if (sinLat2 > 1.0) sinLat2 = 1.0;
        if (sinLat2 < -1.0) sinLat2 = -1.0;
        double lat2 = Math.asin(sinLat2);
        double lon2 = lon1 + Math.atan2(
                Math.sin(brng) * sinAng * cosLat1,
                cosAng - sinLat1 * sinLat2);

        double lonOut = Math.toDegrees(lon2);
        lonOut = ((lonOut + 540.0) % 360.0) - 180.0;
        return new double[]{Math.toDegrees(lat2), lonOut};
    }

    public static double distanceKm(double lat1Deg, double lon1Deg, double lat2Deg, double lon2Deg) {
        double lat1 = Math.toRadians(lat1Deg);
        double lat2 = Math.toRadians(lat2Deg);
        double dLat = lat2 - lat1;
        double dLon = Math.toRadians(lon2Deg - lon1Deg);
        double sinDLat = Math.sin(dLat / 2.0);
        double sinDLon = Math.sin(dLon / 2.0);
        double a = sinDLat * sinDLat + Math.cos(lat1) * Math.cos(lat2) * sinDLon * sinDLon;
        double c = 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(Math.max(0.0, 1.0 - a)));
        return EARTH_RADIUS_KM * c;
    }

    public static String cardinal(double bearingDeg) {
        double norm = ((bearingDeg % 360.0) + 360.0) % 360.0;
        String[] dirsEs = {"N", "NE", "E", "SE", "S", "SO", "O", "NO"};
        String[] dirsEn = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        int idx = (int) Math.round(norm / 45.0) % 8;
        return I18n.isSpanish() ? dirsEs[idx] : dirsEn[idx];
    }
}
