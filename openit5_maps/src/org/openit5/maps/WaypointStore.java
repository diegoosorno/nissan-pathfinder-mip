package org.openit5.maps;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Persistent favorite waypoints store backed by SharedPreferences JSON (API 10 safe).
 * Supports exporting all saved waypoints as standard GPX 1.1 XML.
 */
public final class WaypointStore {

    public static final String PREFS_NAME = "openit5_maps_prefs";
    private static final String KEY_WAYPOINTS = "waypoints_json";

    public static final class Waypoint {
        public final String id;
        public final String name;
        public final String category;
        public final double lat;
        public final double lon;
        public final long createdMs;

        public Waypoint(String id, String name, String category, double lat, double lon, long createdMs) {
            this.id = id;
            this.name = name;
            this.category = category != null ? category : "fav";
            this.lat = lat;
            this.lon = lon;
            this.createdMs = createdMs;
        }
    }

    private final SharedPreferences prefs;
    private final List<Waypoint> items = new ArrayList<Waypoint>();

    public WaypointStore(Context ctx) {
        this.prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        load();
    }

    public synchronized void load() {
        items.clear();
        String raw = prefs.getString(KEY_WAYPOINTS, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String id = o.optString("id", String.valueOf(i));
                String name = o.optString("name", "Waypoint");
                String cat = o.optString("category", "fav");
                double lat = o.optDouble("lat", 0.0);
                double lon = o.optDouble("lon", 0.0);
                long ts = o.optLong("createdMs", 0L);
                items.add(new Waypoint(id, name, cat, lat, lon, ts));
            }
        } catch (Throwable ignored) {}
    }

    private synchronized void save() {
        try {
            JSONArray arr = new JSONArray();
            for (int i = 0; i < items.size(); i++) {
                Waypoint w = items.get(i);
                JSONObject o = new JSONObject();
                o.put("id", w.id);
                o.put("name", w.name);
                o.put("category", w.category);
                o.put("lat", w.lat);
                o.put("lon", w.lon);
                o.put("createdMs", w.createdMs);
                arr.put(o);
            }
            prefs.edit().putString(KEY_WAYPOINTS, arr.toString()).commit();
        } catch (Throwable ignored) {}
    }

    public synchronized List<Waypoint> getAll() {
        return new ArrayList<Waypoint>(items);
    }

    public synchronized Waypoint add(String name, String category, double lat, double lon) {
        long now = System.currentTimeMillis();
        String cleanName = (name == null || name.trim().length() == 0)
                ? ("Pin " + GeoMath.formatCoord(lat, lon))
                : name.trim();
        String id = "wp_" + now + "_" + items.size();
        Waypoint wp = new Waypoint(id, cleanName, category, lat, lon, now);
        items.add(0, wp);
        save();
        return wp;
    }

    public synchronized boolean remove(String id) {
        if (id == null) return false;
        for (int i = 0; i < items.size(); i++) {
            if (id.equals(items.get(i).id)) {
                items.remove(i);
                save();
                return true;
            }
        }
        return false;
    }

    public synchronized boolean exportToGpx(File outFile) {
        if (outFile == null) return false;
        File parent = outFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        iso.setTimeZone(TimeZone.getTimeZone("UTC"));

        StringBuilder sb = new StringBuilder(1024);
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<gpx version=\"1.1\" creator=\"OpenIT5 Maps\" xmlns=\"http://www.topografix.com/GPX/1/1\">\n");
        sb.append("  <metadata><name>OpenIT5 Favorites</name></metadata>\n");
        for (int i = 0; i < items.size(); i++) {
            Waypoint w = items.get(i);
            sb.append(String.format(Locale.US, "  <wpt lat=\"%.6f\" lon=\"%.6f\">\n", w.lat, w.lon));
            sb.append("    <name>").append(GpxManager.escapeXml(w.name)).append("</name>\n");
            sb.append("    <type>").append(GpxManager.escapeXml(w.category)).append("</type>\n");
            if (w.createdMs > 0L) {
                sb.append("    <time>").append(iso.format(new Date(w.createdMs))).append("</time>\n");
            }
            sb.append("  </wpt>\n");
        }
        sb.append("</gpx>\n");

        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(outFile);
            fos.write(sb.toString().getBytes("UTF-8"));
            fos.flush();
            return true;
        } catch (Throwable ignored) {
            return false;
        } finally {
            if (fos != null) {
                try { fos.close(); } catch (Throwable ignored) {}
            }
        }
    }
}
