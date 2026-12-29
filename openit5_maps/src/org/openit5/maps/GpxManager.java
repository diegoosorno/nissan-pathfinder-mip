package org.openit5.maps;

import android.graphics.Color;
import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Streaming GPX 1.1 parser and live track recorder (API 10 safe).
 * Reads <trkpt>, <rtept>, and <wpt> elements directly from USB/local .gpx files.
 */
public final class GpxManager {

    private static final int[] TRACK_COLORS = new int[] {
        Color.rgb(56, 212, 255),  // Ice cyan
        Color.rgb(232, 126, 58),  // Akatsuki copper
        Color.rgb(52, 214, 142),  // Emerald
        Color.rgb(255, 206, 72),  // Amber
        Color.rgb(196, 130, 255)  // Violet
    };

    public static final class GpxTrack {
        public final File file;
        public final String name;
        public final double[] lats;
        public final double[] lons;
        public final int count;
        public final double distanceM;
        public final double minLat;
        public final double maxLat;
        public final double minLon;
        public final double maxLon;
        public final boolean isLocal;
        public boolean visible;
        public int color;

        public GpxTrack(File file, String name, double[] lats, double[] lons, int count,
                        double distanceM, double minLat, double maxLat, double minLon, double maxLon,
                        boolean isLocal, boolean visible, int color) {
            this.file = file;
            this.name = name;
            this.lats = lats;
            this.lons = lons;
            this.count = count;
            this.distanceM = distanceM;
            this.minLat = minLat;
            this.maxLat = maxLat;
            this.minLon = minLon;
            this.maxLon = maxLon;
            this.isLocal = isLocal;
            this.visible = visible;
            this.color = color;
        }
    }

    public static int pickColor(int index) {
        return TRACK_COLORS[Math.abs(index) % TRACK_COLORS.length];
    }

    public static GpxTrack parseGpxFile(File file, boolean isLocal, int colorIndex) {
        if (file == null || !file.exists() || !file.canRead()) {
            return null;
        }
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        if (dot > 0) name = name.substring(0, dot);

        double[] lats = new double[256];
        double[] lons = new double[256];
        int count = 0;
        double minLat = 90.0, maxLat = -90.0;
        double minLon = 180.0, maxLon = -180.0;
        double totalDist = 0.0;
        boolean gotName = false;
        boolean inTrackOrMetaName = false;

        FileInputStream fis = null;
        try {
            fis = new FileInputStream(file);
            XmlPullParser p = Xml.newPullParser();
            p.setInput(fis, "UTF-8");
            int event = p.getEventType();
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    String tag = p.getName();
                    if (tag != null) {
                        if (!gotName && tag.equalsIgnoreCase("name")) {
                            inTrackOrMetaName = true;
                        } else if (tag.equalsIgnoreCase("trkpt")
                                || tag.equalsIgnoreCase("rtept")
                                || tag.equalsIgnoreCase("wpt")) {
                            String latStr = p.getAttributeValue(null, "lat");
                            String lonStr = p.getAttributeValue(null, "lon");
                            if (latStr != null && lonStr != null) {
                                try {
                                    double lat = Double.parseDouble(latStr.trim());
                                    double lon = Double.parseDouble(lonStr.trim());
                                    if (count == lats.length) {
                                        int newCap = Math.min(lats.length * 2, 40000);
                                        if (newCap <= lats.length) {
                                            break;
                                        }
                                        double[] nLat = new double[newCap];
                                        double[] nLon = new double[newCap];
                                        System.arraycopy(lats, 0, nLat, 0, count);
                                        System.arraycopy(lons, 0, nLon, 0, count);
                                        lats = nLat;
                                        lons = nLon;
                                    }
                                    if (count > 0 && !tag.equalsIgnoreCase("wpt")) {
                                        totalDist += GeoMath.distanceMeters(lats[count - 1], lons[count - 1], lat, lon);
                                    }
                                    lats[count] = lat;
                                    lons[count] = lon;
                                    count++;
                                    if (lat < minLat) minLat = lat;
                                    if (lat > maxLat) maxLat = lat;
                                    if (lon < minLon) minLon = lon;
                                    if (lon > maxLon) maxLon = lon;
                                } catch (NumberFormatException ignored) {}
                            }
                        }
                    }
                } else if (event == XmlPullParser.TEXT && inTrackOrMetaName) {
                    String txt = p.getText();
                    if (txt != null && txt.trim().length() > 0) {
                        name = txt.trim();
                        gotName = true;
                    }
                } else if (event == XmlPullParser.END_TAG) {
                    String tag = p.getName();
                    if (tag != null && tag.equalsIgnoreCase("name")) {
                        inTrackOrMetaName = false;
                    }
                }
                event = p.next();
            }
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (fis != null) {
                try { fis.close(); } catch (Throwable ignored) {}
            }
        }

        if (count == 0) {
            return null;
        }
        return new GpxTrack(
                file, name, lats, lons, count, totalDist,
                minLat, maxLat, minLon, maxLon,
                isLocal, false, pickColor(colorIndex));
    }

    public static String escapeXml(String s) {
        if (s == null) return "";
        StringBuilder out = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&': out.append("&amp;"); break;
                case '<': out.append("&lt;"); break;
                case '>': out.append("&gt;"); break;
                case '"': out.append("&quot;"); break;
                case '\'': out.append("&apos;"); break;
                default: out.append(c); break;
            }
        }
        return out.toString();
    }

    /**
     * Live GPX 1.1 track recorder with jitter filtering.
     */
    public static final class TrackRecorder {
        private boolean recording = false;
        private long startMs = 0L;
        private long lastFixMs = 0L;
        private double totalDistanceM = 0.0;

        private final List<Double> lats = new ArrayList<Double>(256);
        private final List<Double> lons = new ArrayList<Double>(256);
        private final List<Double> alts = new ArrayList<Double>(256);
        private final List<Long> times = new ArrayList<Long>(256);

        private double[] cachedLats = new double[0];
        private double[] cachedLons = new double[0];
        private boolean cacheDirty = false;

        public synchronized void start() {
            lats.clear();
            lons.clear();
            alts.clear();
            times.clear();
            cachedLats = new double[0];
            cachedLons = new double[0];
            cacheDirty = false;
            totalDistanceM = 0.0;
            startMs = System.currentTimeMillis();
            lastFixMs = 0L;
            recording = true;
        }

        public synchronized boolean isRecording() {
            return recording;
        }

        public synchronized int getPointCount() {
            return lats.size();
        }

        public synchronized double getDistanceM() {
            return totalDistanceM;
        }

        public synchronized long getElapsedSec() {
            if (!recording || startMs == 0L) return 0L;
            return Math.max(0L, (System.currentTimeMillis() - startMs) / 1000L);
        }

        public synchronized void onFix(double lat, double lon, double alt, long timeMs) {
            if (!recording) return;
            if (Math.abs(lat) < 0.0001 && Math.abs(lon) < 0.0001) return;

            int n = lats.size();
            if (n == 0) {
                addPoint(lat, lon, alt, timeMs, 0.0);
                return;
            }
            if (n >= 20000) return;

            double prevLat = lats.get(n - 1).doubleValue();
            double prevLon = lons.get(n - 1).doubleValue();
            double dist = GeoMath.distanceMeters(prevLat, prevLon, lat, lon);
            long dt = timeMs - lastFixMs;
            if (dist >= 5.0 || (dt >= 3000L && dist >= 2.0)) {
                addPoint(lat, lon, alt, timeMs, dist);
            }
        }

        private void addPoint(double lat, double lon, double alt, long timeMs, double dist) {
            lats.add(Double.valueOf(lat));
            lons.add(Double.valueOf(lon));
            alts.add(Double.valueOf(alt));
            times.add(Long.valueOf(timeMs));
            totalDistanceM += dist;
            lastFixMs = timeMs;
            cacheDirty = true;
        }

        public synchronized double[] getLatsSnapshot() {
            rebuildCacheIfNeeded();
            return cachedLats;
        }

        public synchronized double[] getLonsSnapshot() {
            rebuildCacheIfNeeded();
            return cachedLons;
        }

        private void rebuildCacheIfNeeded() {
            if (!cacheDirty) return;
            int n = lats.size();
            cachedLats = new double[n];
            cachedLons = new double[n];
            for (int i = 0; i < n; i++) {
                cachedLats[i] = lats.get(i).doubleValue();
                cachedLons[i] = lons.get(i).doubleValue();
            }
            cacheDirty = false;
        }

        /**
         * Stops recording and writes GPX 1.1 XML into tracksDir.
         * Returns the saved File, or null if no points were recorded or write failed.
         */
        public synchronized File stopAndSave(File tracksDir) {
            recording = false;
            int n = lats.size();
            if (n < 2 || tracksDir == null) {
                return null;
            }
            if (!tracksDir.exists() && !tracksDir.mkdirs()) {
                return null;
            }
            SimpleDateFormat fileFmt = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US);
            SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
            iso.setTimeZone(TimeZone.getTimeZone("UTC"));

            String base = "track_" + fileFmt.format(new Date(startMs));
            File outFile = new File(tracksDir, base + ".gpx");

            StringBuilder sb = new StringBuilder(n * 88 + 256);
            sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            sb.append("<gpx version=\"1.1\" creator=\"OpenIT5 Maps\" xmlns=\"http://www.topografix.com/GPX/1/1\">\n");
            sb.append("  <trk>\n");
            sb.append("    <name>").append(base).append("</name>\n");
            sb.append("    <trkseg>\n");
            for (int i = 0; i < n; i++) {
                double lat = lats.get(i).doubleValue();
                double lon = lons.get(i).doubleValue();
                double alt = alts.get(i).doubleValue();
                long ts = times.get(i).longValue();
                sb.append(String.format(Locale.US, "      <trkpt lat=\"%.6f\" lon=\"%.6f\">", lat, lon));
                if (Math.abs(alt) > 0.1) {
                    sb.append(String.format(Locale.US, "<ele>%.1f</ele>", alt));
                }
                sb.append("<time>").append(iso.format(new Date(ts))).append("</time></trkpt>\n");
            }
            sb.append("    </trkseg>\n");
            sb.append("  </trk>\n");
            sb.append("</gpx>\n");

            FileOutputStream fos = null;
            try {
                fos = new FileOutputStream(outFile);
                fos.write(sb.toString().getBytes("UTF-8"));
                fos.flush();
                return outFile;
            } catch (Throwable ignored) {
                return null;
            } finally {
                if (fos != null) {
                    try { fos.close(); } catch (Throwable ignored) {}
                }
            }
        }
    }
}
