package org.openit5.maps;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Offline POI & city search engine.
 * Combines:
 *   1. Embedded `pois` table inside active .mbtiles (read-only)
 *   2. Standalone USB *.pois.db / pois.sqlite files (read-only)
 *   3. Built-in North American city gazetteer (~65 major MX / US / CA cities)
 */
public final class PoiDatabase {

    public static final String CAT_ALL      = "all";
    public static final String CAT_CITY     = "city";
    public static final String CAT_FUEL     = "fuel";
    public static final String CAT_FOOD     = "food";
    public static final String CAT_PARKING  = "parking";
    public static final String CAT_MEDICAL  = "medical";
    public static final String CAT_HOTEL    = "hotel";
    public static final String CAT_LANDMARK = "landmark";

    public static final class PoiItem {
        public final String name;
        public final String category;
        public final double lat;
        public final double lon;
        public final String extra;
        public final String source;
        public double distanceMeters;
        public float bearingDeg;

        public PoiItem(String name, String category, double lat, double lon, String extra, String source) {
            this.name = name;
            this.category = (category == null || category.length() == 0) ? CAT_LANDMARK : category.toLowerCase(Locale.US);
            this.lat = lat;
            this.lon = lon;
            this.extra = extra != null ? extra : "";
            this.source = source != null ? source : "";
        }
    }

    private static final class BuiltinCity {
        final String name;
        final String region;
        final double lat;
        final double lon;
        final String norm;

        BuiltinCity(String name, String region, double lat, double lon) {
            this.name = name;
            this.region = region;
            this.lat = lat;
            this.lon = lon;
            this.norm = GeoMath.normalizeText(name + " " + region);
        }
    }

    // Built-in gazetteer so city search works immediately even without a POIs SQLite file
    private static final BuiltinCity[] CITIES = new BuiltinCity[] {
        // Mexico
        new BuiltinCity("Ciudad de Mexico (CDMX)", "MX", 19.4326, -99.1332),
        new BuiltinCity("Guadalajara", "JAL, MX", 20.6597, -103.3496),
        new BuiltinCity("Monterrey", "NL, MX", 25.6866, -100.3161),
        new BuiltinCity("Puebla", "PUE, MX", 19.0414, -98.2063),
        new BuiltinCity("Queretaro", "QRO, MX", 20.5888, -100.3899),
        new BuiltinCity("Tijuana", "BC, MX", 32.5149, -117.0382),
        new BuiltinCity("Leon", "GTO, MX", 21.1221, -101.6826),
        new BuiltinCity("Ciudad Juarez", "CHIH, MX", 31.6904, -106.4245),
        new BuiltinCity("Zapopan", "JAL, MX", 20.7214, -103.3918),
        new BuiltinCity("Toluca", "MEX, MX", 19.2826, -99.6557),
        new BuiltinCity("Merida", "YUC, MX", 20.9674, -89.5926),
        new BuiltinCity("Cancun", "QROO, MX", 21.1619, -86.8515),
        new BuiltinCity("Playa del Carmen", "QROO, MX", 20.6296, -87.0739),
        new BuiltinCity("Tulum", "QROO, MX", 20.2114, -87.4654),
        new BuiltinCity("San Luis Potosi", "SLP, MX", 22.1565, -100.9855),
        new BuiltinCity("Aguascalientes", "AGS, MX", 21.8818, -102.2916),
        new BuiltinCity("Hermosillo", "SON, MX", 29.0729, -110.9559),
        new BuiltinCity("Chihuahua", "CHIH, MX", 28.6353, -106.0889),
        new BuiltinCity("Saltillo", "COAH, MX", 25.4383, -100.9737),
        new BuiltinCity("Torreon", "COAH, MX", 25.5428, -103.4068),
        new BuiltinCity("Culiacan", "SIN, MX", 24.8091, -107.3940),
        new BuiltinCity("Mazatlan", "SIN, MX", 23.2494, -106.4111),
        new BuiltinCity("Veracruz", "VER, MX", 19.1738, -96.1342),
        new BuiltinCity("Xalapa", "VER, MX", 19.5438, -96.9102),
        new BuiltinCity("Morelia", "MICH, MX", 19.7060, -101.1950),
        new BuiltinCity("Acapulco", "GRO, MX", 16.8531, -99.8237),
        new BuiltinCity("Oaxaca", "OAX, MX", 17.0732, -96.7266),
        new BuiltinCity("Cuernavaca", "MOR, MX", 18.9242, -99.2216),
        new BuiltinCity("Pachuca", "HGO, MX", 20.1011, -98.7591),
        new BuiltinCity("Villahermosa", "TAB, MX", 17.9892, -92.9475),
        new BuiltinCity("Tuxtla Gutierrez", "CHIS, MX", 16.7516, -93.1029),
        new BuiltinCity("Durango", "DGO, MX", 24.0277, -104.6532),
        new BuiltinCity("Zacatecas", "ZAC, MX", 22.7709, -102.5832),
        new BuiltinCity("Puerto Vallarta", "JAL, MX", 20.6534, -105.2253),
        new BuiltinCity("Cabo San Lucas", "BCS, MX", 22.8905, -109.9167),
        new BuiltinCity("La Paz", "BCS, MX", 24.1426, -110.3128),
        new BuiltinCity("Mexicali", "BC, MX", 32.6245, -115.4523),
        new BuiltinCity("Ensenada", "BC, MX", 31.8667, -116.5964),
        new BuiltinCity("San Miguel de Allende", "GTO, MX", 20.9144, -100.7452),
        new BuiltinCity("Guanajuato", "GTO, MX", 21.0190, -101.2574),
        new BuiltinCity("Tepic", "NAY, MX", 21.5042, -104.8946),
        new BuiltinCity("Colima", "COL, MX", 19.2452, -103.7241),
        new BuiltinCity("Tampico", "TAMPS, MX", 22.2331, -97.8611),
        new BuiltinCity("Reynosa", "TAMPS, MX", 26.0806, -98.2883),
        new BuiltinCity("Nuevo Laredo", "TAMPS, MX", 27.4763, -99.5164),
        // United States
        new BuiltinCity("New York", "NY, US", 40.7128, -74.0060),
        new BuiltinCity("Los Angeles", "CA, US", 34.0522, -118.2437),
        new BuiltinCity("Chicago", "IL, US", 41.8781, -87.6298),
        new BuiltinCity("Houston", "TX, US", 29.7604, -95.3698),
        new BuiltinCity("Phoenix", "AZ, US", 33.4484, -112.0740),
        new BuiltinCity("San Antonio", "TX, US", 29.4241, -98.4936),
        new BuiltinCity("San Diego", "CA, US", 32.7157, -117.1611),
        new BuiltinCity("Dallas", "TX, US", 32.7767, -96.7970),
        new BuiltinCity("Austin", "TX, US", 30.2672, -97.7431),
        new BuiltinCity("El Paso", "TX, US", 31.7619, -106.4850),
        new BuiltinCity("Denver", "CO, US", 39.7392, -104.9903),
        new BuiltinCity("Las Vegas", "NV, US", 36.1699, -115.1398),
        new BuiltinCity("Miami", "FL, US", 25.7617, -80.1918),
        new BuiltinCity("Seattle", "WA, US", 47.6062, -122.3321),
        new BuiltinCity("San Francisco", "CA, US", 37.7749, -122.4194),
        new BuiltinCity("Atlanta", "GA, US", 33.7490, -84.3880),
        // Canada
        new BuiltinCity("Toronto", "ON, CA", 43.6532, -79.3832),
        new BuiltinCity("Montreal", "QC, CA", 45.5017, -73.5673),
        new BuiltinCity("Vancouver", "BC, CA", 49.2827, -123.1207),
        new BuiltinCity("Calgary", "AB, CA", 51.0447, -114.0719)
    };

    private PoiDatabase() {}

    public static String categoryLabel(String cat) {
        if (cat == null) return I18n.t("LUGAR", "PLACE");
        String c = cat.toLowerCase(Locale.US);
        if (c.equals(CAT_CITY)) return I18n.t("CIUDAD", "CITY");
        if (c.equals(CAT_FUEL)) return I18n.t("GAS", "FUEL");
        if (c.equals(CAT_FOOD)) return I18n.t("COMIDA", "FOOD");
        if (c.equals(CAT_PARKING)) return I18n.t("ESTAC.", "PARK");
        if (c.equals(CAT_MEDICAL)) return I18n.t("MÉDICO", "MED");
        if (c.equals(CAT_HOTEL)) return "HOTEL";
        return I18n.t("LUGAR", "PLACE");
    }

    public static List<PoiItem> search(
            String rawQuery,
            String categoryFilter,
            double refLat,
            double refLon,
            MbtilesReader activeMap,
            List<File> externalPoiDbs,
            int maxResults) {

        String normQuery = GeoMath.normalizeText(rawQuery);
        String cat = (categoryFilter == null || categoryFilter.length() == 0)
                ? CAT_ALL : categoryFilter.toLowerCase(Locale.US);
        boolean filterCat = !cat.equals(CAT_ALL);

        List<PoiItem> collected = new ArrayList<PoiItem>();
        Set<String> dedupe = new HashSet<String>();

        // 1. Embedded `pois` table inside the active .mbtiles
        if (activeMap != null && activeMap.hasPoisTable && activeMap.isOpen()) {
            synchronized (activeMap) {
                SQLiteDatabase db = activeMap.getDatabase();
                if (db != null && db.isOpen()) {
                    querySqlitePois(db, normQuery, filterCat ? cat : null, "MAP", collected, dedupe, 80);
                }
            }
        }

        // 2. Standalone *.pois.db files on USB
        if (externalPoiDbs != null) {
            for (int i = 0; i < externalPoiDbs.size(); i++) {
                File f = externalPoiDbs.get(i);
                if (f == null || !f.exists() || !f.canRead()) continue;
                SQLiteDatabase db = null;
                try {
                    db = SQLiteDatabase.openDatabase(
                            f.getAbsolutePath(),
                            null,
                            SQLiteDatabase.OPEN_READONLY | SQLiteDatabase.NO_LOCALIZED_COLLATORS);
                    querySqlitePois(db, normQuery, filterCat ? cat : null, "USB", collected, dedupe, 60);
                } catch (Throwable ignored) {
                } finally {
                    if (db != null) {
                        try { db.close(); } catch (Throwable ignored) {}
                    }
                }
            }
        }

        // 3. Built-in North American city gazetteer
        if (!filterCat || cat.equals(CAT_CITY)) {
            for (int i = 0; i < CITIES.length; i++) {
                BuiltinCity city = CITIES[i];
                if (normQuery.length() == 0 || city.norm.indexOf(normQuery) >= 0) {
                    String key = makeDedupeKey(city.name, city.lat, city.lon);
                    if (!dedupe.contains(key)) {
                        dedupe.add(key);
                        collected.add(new PoiItem(city.name, CAT_CITY, city.lat, city.lon, city.region, "DB"));
                    }
                }
            }
        }

        for (int i = 0; i < collected.size(); i++) {
            PoiItem p = collected.get(i);
            p.distanceMeters = GeoMath.distanceMeters(refLat, refLon, p.lat, p.lon);
            p.bearingDeg = GeoMath.bearingDegrees(refLat, refLon, p.lat, p.lon);
        }

        Collections.sort(collected, new Comparator<PoiItem>() {
            @Override
            public int compare(PoiItem a, PoiItem b) {
                if (a.distanceMeters < b.distanceMeters) return -1;
                if (a.distanceMeters > b.distanceMeters) return 1;
                return 0;
            }
        });

        if (collected.size() > maxResults) {
            return new ArrayList<PoiItem>(collected.subList(0, maxResults));
        }
        return collected;
    }

    private static void querySqlitePois(
            SQLiteDatabase db,
            String normQuery,
            String categoryFilter,
            String source,
            List<PoiItem> out,
            Set<String> dedupe,
            int limit) {

        StringBuilder sql = new StringBuilder();
        sql.append("SELECT name, category, lat, lon, extra FROM pois");
        List<String> args = new ArrayList<String>();
        boolean hasWhere = false;

        if (categoryFilter != null && categoryFilter.length() > 0) {
            sql.append(" WHERE category = ?");
            args.add(categoryFilter);
            hasWhere = true;
        }
        if (normQuery.length() > 0) {
            sql.append(hasWhere ? " AND " : " WHERE ");
            sql.append("name_norm LIKE ?");
            args.add("%" + normQuery + "%");
        }
        sql.append(" LIMIT ").append(limit);

        Cursor c = null;
        try {
            c = db.rawQuery(sql.toString(), args.toArray(new String[args.size()]));
            if (c != null && c.moveToFirst()) {
                do {
                    String name = c.getString(0);
                    String cat = c.getString(1);
                    double lat = c.getDouble(2);
                    double lon = c.getDouble(3);
                    String extra = c.isNull(4) ? "" : c.getString(4);
                    if (name == null || name.length() == 0) continue;
                    String key = makeDedupeKey(name, lat, lon);
                    if (!dedupe.contains(key)) {
                        dedupe.add(key);
                        out.add(new PoiItem(name, cat, lat, lon, extra, source));
                    }
                } while (c.moveToNext());
            }
        } catch (Throwable ignored) {
        } finally {
            if (c != null) {
                try { c.close(); } catch (Throwable ignored) {}
            }
        }
    }

    private static String makeDedupeKey(String name, double lat, double lon) {
        int la = (int) Math.round(lat * 100.0);
        int lo = (int) Math.round(lon * 100.0);
        return GeoMath.normalizeText(name) + "|" + la + "|" + lo;
    }
}
