package org.openit5.maps;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Discovers FAT32 USB mounts from /proc/mounts and scans for offline map assets:
 *   - *.mbtiles (read directly from USB, never copied to /data)
 *   - *.pois.db / pois.sqlite
 *   - *.gpx tracks
 * Also probes writable tracks directory for GPX recording.
 */
public final class UsbMapScanner {

    public static final String DIR_NAME = "openit5_maps";

    public static final class MapPackInfo {
        public final File file;
        public final String displayName;
        public final long sizeBytes;
        public final String mountRoot;

        public MapPackInfo(File file, String displayName, long sizeBytes, String mountRoot) {
            this.file = file;
            this.displayName = displayName;
            this.sizeBytes = sizeBytes;
            this.mountRoot = mountRoot;
        }
    }

    public static final class ScanResult {
        public final List<String> mountRoots = new ArrayList<String>();
        public final List<MapPackInfo> mbtiles = new ArrayList<MapPackInfo>();
        public final List<File> poiDbs = new ArrayList<File>();
        public final List<File> gpxFiles = new ArrayList<File>();
        public final List<File> localGpxFiles = new ArrayList<File>();
        public String diagnostics = "";
    }

    private UsbMapScanner() {}

    public static ScanResult scan(Context ctx) {
        ScanResult result = new ScanResult();
        List<String> usbRoots = discoverMountRoots();
        result.mountRoots.addAll(usbRoots);

        List<String> seenPaths = new ArrayList<String>();
        for (int i = 0; i < usbRoots.size(); i++) {
            String root = usbRoots.get(i);
            File rootDir = new File(root);
            if (!rootDir.exists() || !rootDir.isDirectory() || !rootDir.canRead()) {
                continue;
            }
            String[] subDirs = new String[] {
                    DIR_NAME,
                    "maps",
                    ""
            };
            for (int j = 0; j < subDirs.length; j++) {
                File dir = subDirs[j].length() == 0 ? rootDir : new File(rootDir, subDirs[j]);
                scanFolder(dir, root, false, seenPaths, result);
            }
            scanFolder(new File(rootDir, DIR_NAME + "/gpx"), root, false, seenPaths, result);
            scanFolder(new File(rootDir, DIR_NAME + "/tracks"), root, false, seenPaths, result);
            scanFolder(new File(rootDir, "gpx"), root, false, seenPaths, result);
        }

        // Local recorded GPX tracks fallback folder (tiny XML files only)
        if (ctx != null) {
            File localTracks = new File(ctx.getFilesDir(), "tracks");
            if (localTracks.exists() && localTracks.isDirectory()) {
                scanFolder(localTracks, localTracks.getAbsolutePath(), true, seenPaths, result);
            }
        }

        Collections.sort(result.mbtiles, new Comparator<MapPackInfo>() {
            @Override
            public int compare(MapPackInfo a, MapPackInfo b) {
                return a.displayName.toLowerCase(Locale.US)
                        .compareTo(b.displayName.toLowerCase(Locale.US));
            }
        });

        result.diagnostics = buildDiagnostics(result);
        return result;
    }

    private static void scanFolder(File dir, String mountRoot, boolean isLocal,
                                   List<String> seenPaths, ScanResult result) {
        if (dir == null || !dir.exists() || !dir.isDirectory() || !dir.canRead()) return;
        File[] files = dir.listFiles();
        if (files == null) return;
        for (int i = 0; i < files.length; i++) {
            File f = files[i];
            if (f == null || !f.isFile() || !f.canRead()) continue;
            String abs = f.getAbsolutePath();
            if (seenPaths.contains(abs)) continue;
            String low = f.getName().toLowerCase(Locale.US);
            if (low.startsWith("._") || low.startsWith(".")) continue;

            if (low.endsWith(".mbtiles") && !isLocal) {
                seenPaths.add(abs);
                String name = f.getName();
                int dot = name.lastIndexOf('.');
                if (dot > 0) name = name.substring(0, dot);
                result.mbtiles.add(new MapPackInfo(f, name, f.length(), mountRoot));
            } else if ((low.endsWith(".pois.db") || low.equals("pois.db") || low.equals("pois.sqlite")) && !isLocal) {
                seenPaths.add(abs);
                result.poiDbs.add(f);
            } else if (low.endsWith(".gpx")) {
                seenPaths.add(abs);
                if (isLocal) {
                    result.localGpxFiles.add(f);
                } else {
                    result.gpxFiles.add(f);
                }
            }
        }
    }

    /**
     * Parses /proc/mounts and returns prioritized USB/external mount points.
     * On IT Gen 5, FAT32 USB drives mount under /data/system/tmp/sdb1 (or sda1/sdc1).
     */
    public static List<String> discoverMountRoots() {
        List<String> primary = new ArrayList<String>();
        List<String> secondary = new ArrayList<String>();
        List<String> last = new ArrayList<String>();

        BufferedReader br = null;
        try {
            br = new BufferedReader(new FileReader("/proc/mounts"));
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split("\\s+");
                if (parts.length < 3) continue;
                String dev = parts[0].toLowerCase(Locale.US);
                String mp = parts[1];
                String fs = parts[2].toLowerCase(Locale.US);
                String mpLow = mp.toLowerCase(Locale.US);

                if (mp.equals("/") || mpLow.startsWith("/proc") || mpLow.startsWith("/sys")
                        || mpLow.startsWith("/dev") || mpLow.startsWith("/system")
                        || mpLow.equals("/data") || mpLow.equals("/cache")
                        || mpLow.startsWith("/home/naviwork") || mpLow.startsWith("/mnt/asec")
                        || mpLow.startsWith("/mnt/obb")) {
                    continue;
                }

                boolean isIt5Usb = mpLow.startsWith("/data/system/tmp/sd");
                boolean isFatLike = fs.equals("vfat") || fs.equals("msdos")
                        || fs.equals("exfat") || fs.equals("fuse") || fs.equals("fuseblk");
                boolean isUsbName = mpLow.contains("usb") || mpLow.contains("udisk")
                        || mpLow.contains("media") || dev.startsWith("/dev/sd");

                if (isIt5Usb) {
                    addUnique(primary, mp);
                } else if (isFatLike && isUsbName) {
                    addUnique(primary, mp);
                } else if (isFatLike && !mpLow.contains("sdcard")) {
                    addUnique(secondary, mp);
                } else if (mpLow.contains("sdcard")) {
                    addUnique(last, mp);
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (br != null) {
                try { br.close(); } catch (Throwable ignored) {}
            }
        }

        // Well-known fallback mount points
        String[] fallbacks = new String[] {
                "/data/system/tmp/sda1",
                "/data/system/tmp/sdb1",
                "/data/system/tmp/sdc1",
                "/mnt/usb",
                "/mnt/udisk"
        };
        for (int i = 0; i < fallbacks.length; i++) {
            File f = new File(fallbacks[i]);
            if (f.exists() && f.isDirectory()) {
                addUnique(primary, fallbacks[i]);
            }
        }
        File sd = new File("/mnt/sdcard");
        if (sd.exists() && sd.isDirectory()) {
            addUnique(last, "/mnt/sdcard");
        }

        List<String> out = new ArrayList<String>();
        out.addAll(primary);
        out.addAll(secondary);
        out.addAll(last);
        return out;
    }

    /**
     * Probes <usb>/openit5_maps/tracks/ first for GPX recording.
     * Falls back to ctx.getFilesDir()/tracks/ when FAT32 USB is read-only for the app UID (dmask=0022).
     */
    public static File findWritableTracksDir(Context ctx) {
        List<String> roots = discoverMountRoots();
        for (int i = 0; i < roots.size(); i++) {
            File root = new File(roots.get(i));
            if (!root.exists() || !root.isDirectory()) continue;
            File candidate = new File(root, DIR_NAME + "/tracks");
            if (tryProbeWritable(candidate)) {
                return candidate;
            }
        }
        File local = new File(ctx.getFilesDir(), "tracks");
        if (!local.exists()) {
            local.mkdirs();
        }
        return local;
    }

    private static boolean tryProbeWritable(File dir) {
        try {
            if (!dir.exists() && !dir.mkdirs()) {
                return false;
            }
            File probe = new File(dir, ".openit5_write_probe");
            FileOutputStream fos = null;
            try {
                fos = new FileOutputStream(probe);
                fos.write('1');
                fos.flush();
            } finally {
                if (fos != null) {
                    try { fos.close(); } catch (Throwable ignored) {}
                }
            }
            if (probe.exists()) {
                probe.delete();
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void addUnique(List<String> list, String value) {
        if (!list.contains(value)) {
            list.add(value);
        }
    }

    public static String buildDiagnostics(ScanResult r) {
        StringBuilder sb = new StringBuilder();
        sb.append(I18n.t("Montajes USB: ", "USB Mounts: "));
        if (r.mountRoots.isEmpty()) {
            sb.append(I18n.t("ninguno", "none"));
        } else {
            for (int i = 0; i < r.mountRoots.size(); i++) {
                if (i > 0) sb.append(", ");
                String m = r.mountRoots.get(i);
                File f = new File(m);
                sb.append(m).append(f.canRead() ? (f.canWrite() ? "[RW]" : "[RO]") : "[--]");
            }
        }
        sb.append("\n");
        sb.append(String.format(Locale.US, "MBTiles: %d | POIs DB: %d | GPX: %d (+%d local)",
                r.mbtiles.size(), r.poiDbs.size(), r.gpxFiles.size(), r.localGpxFiles.size()));
        return sb.toString();
    }
}
