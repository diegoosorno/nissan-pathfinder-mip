package org.openit5.companion;

import android.content.ContentResolver;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.OpenableColumns;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Administra el catálogo remoto (catalog.json + GitHub Releases), la caché local de APKs
 * descargados y la importación de APKs locales (sideloading) para OpenIT5 Companion.
 */
public final class CatalogManager {

    public static final String COMPANION_NAME = "OpenIT5 Companion";
    public static final String COMPANION_VERSION = "1.3";
    public static final String USER_AGENT = "OpenIT5-Companion/1.3";
    public static final String COMPANION_REPO = "diegoosorno/nissan-pathfinder-mip";
    public static final String COMPANION_ASSET_PATTERN = "openit5_companion*.apk";
    public static final String DEFAULT_CATALOG_URL =
            "https://raw.githubusercontent.com/diegoosorno/nissan-pathfinder-mip/main/catalog.json";

    private static final String PREFS_NAME = "openit5_companion_prefs";
    private static final String KEY_CATALOG_URL = "catalog_url";
    private static final String KEY_SAVED_CATALOG_JSON = "saved_catalog_json";
    private static final String KEY_RELEASE_META_JSON = "release_meta_json";

    private static final String FALLBACK_CATALOG_JSON =
            "{\n"
            + "  \"schemaVersion\": 1,\n"
            + "  \"catalogName\": \"OpenIT5 Community Catalog\",\n"
            + "  \"updatedAt\": \"2026-12-31\",\n"
            + "  \"apps\": [\n"
            + "    {\n"
            + "      \"id\": \"openit5-media\",\n"
            + "      \"name\": \"OpenIT5 Now Playing\",\n"
            + "      \"packageName\": \"org.openit5.media\",\n"
            + "      \"author\": \"diegoosorno\",\n"
            + "      \"category\": \"media\",\n"
            + "      \"githubRepo\": \"diegoosorno/nissan-pathfinder-mip\",\n"
            + "      \"assetPattern\": \"openit5_media*.apk\",\n"
            + "      \"minSdk\": 10,\n"
            + "      \"summaryEs\": \"Control multimedia en vivo con carátulas de álbum vía OpenIT5 Companion (Spotify, YouTube Music, podcasts), barra de progreso táctil y atenuación nocturna CAN.\",\n"
            + "      \"summaryEn\": \"Live media controller with album artwork via OpenIT5 Companion (Spotify, YouTube Music, podcasts), touch seek bar, and CAN night dimming.\"\n"
            + "    },\n"
            + "    {\n"
            + "      \"id\": \"openit5-offroad\",\n"
            + "      \"name\": \"OpenIT5 Off-Road\",\n"
            + "      \"packageName\": \"org.openit5.offroad\",\n"
            + "      \"author\": \"diegoosorno\",\n"
            + "      \"category\": \"telemetry\",\n"
            + "      \"githubRepo\": \"diegoosorno/nissan-pathfinder-mip\",\n"
            + "      \"assetPattern\": \"openit5_offroad*.apk\",\n"
            + "      \"minSdk\": 10,\n"
            + "      \"summaryEs\": \"Telemetría Overland 4x4 y remolque 100% offline: inclinómetro Pitch/Roll, ángulo de ruedas, brújula GPS 'ivi', temperaturas de remolque, TPMS y checklist pre-viaje.\",\n"
            + "      \"summaryEn\": \"100% offline Overland 4x4 & towing telemetry: Pitch/Roll inclinometer, live wheel steering angle, 'ivi' GPS compass, towing thermals, TPMS, and pre-trip checklist.\"\n"
            + "    },\n"
            + "    {\n"
            + "      \"id\": \"openit5-launcher\",\n"
            + "      \"name\": \"OpenIT5 Launcher\",\n"
            + "      \"packageName\": \"org.openit5.launcher\",\n"
            + "      \"author\": \"diegoosorno\",\n"
            + "      \"category\": \"launcher\",\n"
            + "      \"githubRepo\": \"diegoosorno/nissan-pathfinder-mip\",\n"
            + "      \"assetPattern\": \"openit5_launcher*.apk\",\n"
            + "      \"minSdk\": 10,\n"
            + "      \"summaryEs\": \"Launcher cockpit reversible para probar sustituir App Garage: widgets Now Playing y CAN, pantallas OEM nativas, cajón paginado y botón seguro de regreso a App Garage.\",\n"
            + "      \"summaryEn\": \"Reversible cockpit launcher to test replacing App Garage: Now Playing & CAN widgets, native OEM screens, paged app deck, and safe 1-tap return to App Garage.\"\n"
            + "    },\n"
            + "    {\n"
            + "      \"id\": \"openit5-weather\",\n"
            + "      \"name\": \"OpenIT5 Weather\",\n"
            + "      \"packageName\": \"org.openit5.weather\",\n"
            + "      \"author\": \"diegoosorno\",\n"
            + "      \"category\": \"weather\",\n"
            + "      \"githubRepo\": \"diegoosorno/nissan-pathfinder-mip\",\n"
            + "      \"assetPattern\": \"openit5_weather*.apk\",\n"
            + "      \"minSdk\": 10,\n"
            + "      \"summaryEs\": \"Clima automotriz offline-first vía OpenIT5 Companion (Open-Meteo sin API key), GPS 'ivi', pronóstico a 45 km en ruta, atenuación nocturna CAN y alertas de manejo.\",\n"
            + "      \"summaryEn\": \"Offline-first automotive weather via OpenIT5 Companion (keyless Open-Meteo), 'ivi' GPS, 45 km ahead-on-route forecast, CAN night dimming, and driving advisories.\"\n"
            + "    },\n"
            + "    {\n"
            + "      \"id\": \"openit5-maps\",\n"
            + "      \"name\": \"OpenIT5 Maps\",\n"
            + "      \"packageName\": \"org.openit5.maps\",\n"
            + "      \"author\": \"diegoosorno\",\n"
            + "      \"category\": \"navigation\",\n"
            + "      \"githubRepo\": \"diegoosorno/nissan-pathfinder-mip\",\n"
            + "      \"assetPattern\": \"openit5_maps*.apk\",\n"
            + "      \"minSdk\": 10,\n"
            + "      \"summaryEs\": \"Navegador de mapas offline MBTiles directo desde USB FAT32 con GPS 'ivi', HUD CAN, búsqueda offline de POIs/ciudades, favoritos y grabador/visor GPX.\",\n"
            + "      \"summaryEn\": \"Offline MBTiles moving-map navigator straight from FAT32 USB with 'ivi' GPS, CAN HUD, offline POI/city search, favorites, and GPX viewer/recorder.\"\n"
            + "    },\n"
            + "    {\n"
            + "      \"id\": \"openit5-dash\",\n"
            + "      \"name\": \"OpenIT5 Dash\",\n"
            + "      \"packageName\": \"com.pathfinder.dashboardr52\",\n"
            + "      \"author\": \"diegoosorno\",\n"
            + "      \"category\": \"dashboard\",\n"
            + "      \"githubRepo\": \"diegoosorno/nissan-pathfinder-mip\",\n"
            + "      \"assetPattern\": \"dashboard_r52*.apk\",\n"
            + "      \"minSdk\": 10,\n"
            + "      \"summaryEs\": \"Tablero multi-skin v2.4 (Clásica, Enhanced, Pathfinder 2026, NISMO GT y 80s VFD), estimador RPM continuo, freno de mano, faros automáticos, TPMS y 42 señales CAN.\",\n"
            + "      \"summaryEn\": \"Multi-skin cluster v2.4 (Classic, Enhanced, Pathfinder 2026, NISMO GT, and 80s VFD), continuous RPM estimator, parking brake, auto headlights, TPMS, and 42 CAN signals.\"\n"
            + "    },\n"
            + "    {\n"
            + "      \"id\": \"openit5-store\",\n"
            + "      \"name\": \"OpenIT5 Store\",\n"
            + "      \"packageName\": \"org.openit5.store\",\n"
            + "      \"author\": \"diegoosorno\",\n"
            + "      \"category\": \"store\",\n"
            + "      \"githubRepo\": \"diegoosorno/nissan-pathfinder-mip\",\n"
            + "      \"assetPattern\": \"openit5_store*.apk\",\n"
            + "      \"minSdk\": 10,\n"
            + "      \"summaryEs\": \"Tienda comunitaria OpenIT5 para instalar y actualizar apps vía Bluetooth desde OpenIT5 Companion sin memoria USB.\",\n"
            + "      \"summaryEn\": \"OpenIT5 community store to install and update apps over Bluetooth from OpenIT5 Companion with no USB drive.\"\n"
            + "    },\n"
            + "    {\n"
            + "      \"id\": \"pathfinder-inspector\",\n"
            + "      \"name\": \"OpenIT5 Inspector\",\n"
            + "      \"packageName\": \"com.pathfinder.inspector\",\n"
            + "      \"author\": \"diegoosorno\",\n"
            + "      \"category\": \"tools\",\n"
            + "      \"githubRepo\": \"diegoosorno/nissan-pathfinder-mip\",\n"
            + "      \"assetPattern\": \"pathfinder_inspector*.apk\",\n"
            + "      \"minSdk\": 10,\n"
            + "      \"summaryEs\": \"Diagnóstico profundo del head unit (CPU, red, USB, sensores CAN y consola interactiva remota).\",\n"
            + "      \"summaryEn\": \"Deep head-unit diagnostics (CPU, network, USB, CAN sensors, and remote interactive shell).\"\n"
            + "    },\n"
            + "    {\n"
            + "      \"id\": \"appgarage-dash\",\n"
            + "      \"name\": \"AppGarage Dash\",\n"
            + "      \"packageName\": \"com.appgarage.dash\",\n"
            + "      \"author\": \"bugjosh\",\n"
            + "      \"category\": \"dashboard\",\n"
            + "      \"githubRepo\": \"bugjosh/appgarage-dash\",\n"
            + "      \"assetPattern\": \"*.apk\",\n"
            + "      \"minSdk\": 10,\n"
            + "      \"summaryEs\": \"Tablero CAN-bus nativo de referencia para Infiniti InTouch y Nissan App Garage.\",\n"
            + "      \"summaryEn\": \"Reference native CAN-bus gauge dashboard for Infiniti InTouch and Nissan App Garage.\"\n"
            + "    }\n"
            + "  ]\n"
            + "}";

    public static final class AppEntry {
        public String id = "";
        public String name = "";
        public String packageName = "";
        public String author = "";
        public String category = "app";
        public String githubRepo = "";
        public String assetPattern = "*.apk";
        public String versionName = "";
        public int versionCode = 0;
        public long sizeBytes = 0L;
        public boolean cached = false;
        public boolean localSideload = false;
        public boolean hasApk = false;
        public String sha256 = "";
        public String summaryEs = "";
        public String summaryEn = "";

        // Metadatos internos de GitHub Release
        public String downloadUrl = "";
        public String assetName = "";
        public String releaseTag = "";
    }

    public static final class ResolvedApk {
        public final File file;
        public final String sha256;
        public final String fileName;

        public ResolvedApk(File file, String sha256, String fileName) {
            this.file = file;
            this.sha256 = sha256 != null ? sha256 : "";
            this.fileName = fileName != null ? fileName : file.getName();
        }
    }

    public interface LogCallback {
        void onLog(String message);
    }

    private static volatile CatalogManager sInstance;

    private final Context appContext;
    private final SharedPreferences prefs;
    private final File apksDir;
    private final File localDir;

    private String catalogName = "OpenIT5 Community Catalog";
    private final List<AppEntry> remoteEntries = new ArrayList<AppEntry>();
    private final List<AppEntry> localEntries = new ArrayList<AppEntry>();

    private CatalogManager(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.apksDir = new File(appContext.getFilesDir(), "apks");
        this.localDir = new File(appContext.getFilesDir(), "local");
        if (!apksDir.exists()) apksDir.mkdirs();
        if (!localDir.exists()) localDir.mkdirs();
        loadInitialState();
    }

    public static CatalogManager getInstance(Context context) {
        if (sInstance == null) {
            synchronized (CatalogManager.class) {
                if (sInstance == null) {
                    sInstance = new CatalogManager(context);
                }
            }
        }
        return sInstance;
    }

    public String getCatalogUrl() {
        String u = prefs.getString(KEY_CATALOG_URL, DEFAULT_CATALOG_URL);
        return (u == null || u.trim().isEmpty()) ? DEFAULT_CATALOG_URL : u.trim();
    }

    public void setCatalogUrl(String url) {
        String clean = (url == null || url.trim().isEmpty()) ? DEFAULT_CATALOG_URL : url.trim();
        prefs.edit().putString(KEY_CATALOG_URL, clean).apply();
    }

    public synchronized String getCatalogName() {
        return catalogName;
    }

    public synchronized List<AppEntry> getAllEntries() {
        List<AppEntry> all = new ArrayList<AppEntry>(remoteEntries.size() + localEntries.size());
        all.addAll(localEntries);
        all.addAll(remoteEntries);
        return all;
    }

    public synchronized int getAppCount() {
        return remoteEntries.size() + localEntries.size();
    }

    private synchronized void loadInitialState() {
        String raw = prefs.getString(KEY_SAVED_CATALOG_JSON, null);
        if (raw == null || raw.trim().isEmpty()) {
            raw = FALLBACK_CATALOG_JSON;
        }
        try {
            parseCatalogJsonLocked(raw);
        } catch (Exception e) {
            try {
                parseCatalogJsonLocked(FALLBACK_CATALOG_JSON);
            } catch (Exception ignored) {}
        }
        applySavedReleaseMetaLocked();
        scanCachedRemoteApksLocked();
        scanLocalApksLocked();
    }

    private void parseCatalogJsonLocked(String rawJson) throws Exception {
        JSONObject root = new JSONObject(rawJson);
        catalogName = root.optString("catalogName", "OpenIT5 Community Catalog");
        JSONArray apps = root.optJSONArray("apps");
        List<AppEntry> parsed = new ArrayList<AppEntry>();
        if (apps != null) {
            for (int i = 0; i < apps.length(); i++) {
                JSONObject o = apps.optJSONObject(i);
                if (o == null) continue;
                AppEntry e = new AppEntry();
                e.id = o.optString("id", "").trim();
                if (e.id.isEmpty()) continue;
                e.name = o.optString("name", e.id);
                e.packageName = o.optString("packageName", "");
                e.author = o.optString("author", "");
                e.category = o.optString("category", "app");
                e.githubRepo = o.optString("githubRepo", "");
                e.assetPattern = o.optString("assetPattern", "*.apk");
                e.summaryEs = o.optString("summaryEs", "");
                e.summaryEn = o.optString("summaryEn", "");
                e.localSideload = false;
                parsed.add(e);
            }
        }
        remoteEntries.clear();
        remoteEntries.addAll(parsed);
    }

    private void applySavedReleaseMetaLocked() {
        String metaStr = prefs.getString(KEY_RELEASE_META_JSON, null);
        if (metaStr == null || metaStr.isEmpty()) return;
        try {
            JSONObject meta = new JSONObject(metaStr);
            for (AppEntry e : remoteEntries) {
                JSONObject m = meta.optJSONObject(e.id);
                if (m == null) continue;
                e.downloadUrl = m.optString("downloadUrl", "");
                e.assetName = m.optString("assetName", "");
                e.releaseTag = m.optString("releaseTag", "");
                if (e.versionName.isEmpty()) {
                    e.versionName = m.optString("versionName", "");
                }
                if (e.sizeBytes <= 0) {
                    e.sizeBytes = m.optLong("sizeBytes", 0L);
                }
                e.hasApk = e.cached || !e.downloadUrl.isEmpty();
            }
        } catch (Exception ignored) {}
    }

    private void saveReleaseMetaLocked() {
        try {
            JSONObject meta = new JSONObject();
            for (AppEntry e : remoteEntries) {
                JSONObject m = new JSONObject();
                m.put("downloadUrl", e.downloadUrl);
                m.put("assetName", e.assetName);
                m.put("releaseTag", e.releaseTag);
                m.put("versionName", e.versionName);
                m.put("sizeBytes", e.sizeBytes);
                meta.put(e.id, m);
            }
            prefs.edit().putString(KEY_RELEASE_META_JSON, meta.toString()).apply();
        } catch (Exception ignored) {}
    }

    private void scanCachedRemoteApksLocked() {
        for (AppEntry e : remoteEntries) {
            File f = getRemoteApkFile(e.id);
            if (f.isFile() && f.length() > 0) {
                enrichFromApkFile(e, f, false);
            } else {
                e.cached = false;
                e.sha256 = "";
                e.hasApk = !e.downloadUrl.isEmpty();
            }
        }
    }

    private void scanLocalApksLocked() {
        localEntries.clear();
        File[] files = localDir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (!f.isFile() || !f.getName().toLowerCase(Locale.US).endsWith(".apk")) continue;
            String base = f.getName();
            String id = base.substring(0, base.length() - 4);
            if (!id.startsWith("local-")) {
                id = "local-" + sanitizeId(id);
            }
            AppEntry e = new AppEntry();
            e.id = id;
            e.name = id.substring("local-".length());
            e.author = "Local APK";
            e.category = "local";
            e.localSideload = true;
            e.summaryEs = "APK importado localmente desde el teléfono para sideloading por Bluetooth MIP.";
            e.summaryEn = "Locally imported APK from phone for Bluetooth MIP sideloading.";
            enrichFromApkFile(e, f, true);
            localEntries.add(e);
        }
    }

    private void enrichFromApkFile(AppEntry e, File apkFile, boolean updateNameFromLabel) {
        e.cached = true;
        e.hasApk = true;
        e.sizeBytes = apkFile.length();
        try {
            e.sha256 = computeFileSha256(apkFile);
        } catch (Exception ignored) {
            e.sha256 = "";
        }
        try {
            PackageManager pm = appContext.getPackageManager();
            String path = apkFile.getAbsolutePath();
            PackageInfo pi = pm.getPackageArchiveInfo(path, 0);
            if (pi != null) {
                if (pi.packageName != null && !pi.packageName.isEmpty()) {
                    e.packageName = pi.packageName;
                }
                if (pi.versionName != null && !pi.versionName.isEmpty()) {
                    e.versionName = pi.versionName;
                }
                e.versionCode = extractVersionCode(pi);
                if (updateNameFromLabel && pi.applicationInfo != null) {
                    ApplicationInfo ai = pi.applicationInfo;
                    ai.sourceDir = path;
                    ai.publicSourceDir = path;
                    CharSequence label = ai.loadLabel(pm);
                    if (label != null && label.length() > 0) {
                        e.name = label.toString();
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    @SuppressWarnings("deprecation")
    private static int extractVersionCode(PackageInfo pi) {
        if (Build.VERSION.SDK_INT >= 28) {
            return (int) pi.getLongVersionCode();
        }
        return pi.versionCode;
    }

    /**
     * Sincroniza catalog.json desde la URL configurada y consulta GitHub Releases API
     * para localizar los assets .apk más recientes de cada repositorio.
     */
    public void syncFromGitHub(LogCallback log) throws IOException {
        String url = getCatalogUrl();
        emitLog(log, "Sincronizando catálogo: " + url);
        try {
            String remoteCatalog = httpGetString(url);
            synchronized (this) {
                parseCatalogJsonLocked(remoteCatalog);
                prefs.edit().putString(KEY_SAVED_CATALOG_JSON, remoteCatalog).apply();
            }
            emitLog(log, "Catálogo actualizado (" + getAppCount() + " apps)");
        } catch (Exception e) {
            emitLog(log, "Aviso: usando catálogo offline (" + e.getMessage() + ")");
        }

        // Agrupa repositorios únicos para minimizar llamadas a api.github.com
        Set<String> repos = new HashSet<String>();
        synchronized (this) {
            for (AppEntry e : remoteEntries) {
                if (e.githubRepo != null && !e.githubRepo.trim().isEmpty()) {
                    repos.add(e.githubRepo.trim());
                }
            }
        }

        Map<String, JSONObject> releaseByRepo = new HashMap<String, JSONObject>();
        for (String repo : repos) {
            try {
                JSONObject rel = fetchLatestRelease(repo);
                if (rel != null) {
                    releaseByRepo.put(repo, rel);
                    emitLog(log, "GitHub " + repo + " -> " + rel.optString("tag_name", "?"));
                } else {
                    emitLog(log, "GitHub " + repo + " -> sin releases");
                }
            } catch (Exception e) {
                emitLog(log, "Error GitHub " + repo + ": " + e.getMessage());
            }
        }

        synchronized (this) {
            for (AppEntry e : remoteEntries) {
                JSONObject rel = releaseByRepo.get(e.githubRepo.trim());
                if (rel != null) {
                    String tag = rel.optString("tag_name", "");
                    e.releaseTag = tag;
                    JSONArray assets = rel.optJSONArray("assets");
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            JSONObject a = assets.optJSONObject(i);
                            if (a == null) continue;
                            String name = a.optString("name", "");
                            if (matchesWildcard(name, e.assetPattern)) {
                                e.assetName = name;
                                e.downloadUrl = a.optString("browser_download_url", "");
                                long sz = a.optLong("size", 0L);
                                if (sz > 0) e.sizeBytes = sz;
                                if (!tag.isEmpty()) {
                                    e.versionName = tag.startsWith("v") ? tag.substring(1) : tag;
                                }
                                break;
                            }
                        }
                    }
                }
                File f = getRemoteApkFile(e.id);
                if (f.isFile() && f.length() > 0) {
                    enrichFromApkFile(e, f, false);
                } else {
                    e.cached = false;
                    e.hasApk = !e.downloadUrl.isEmpty();
                }
            }
            saveReleaseMetaLocked();
            scanLocalApksLocked();
        }
    }

    private JSONObject fetchLatestRelease(String repo) throws Exception {
        String latestUrl = "https://api.github.com/repos/" + repo + "/releases/latest";
        try {
            return new JSONObject(httpGetString(latestUrl));
        } catch (IOException e) {
            // Fallback: si el repo solo tiene pre-releases, /releases/latest devuelve 404
            String listUrl = "https://api.github.com/repos/" + repo + "/releases?per_page=1";
            JSONArray arr = new JSONArray(httpGetString(listUrl));
            return arr.length() > 0 ? arr.optJSONObject(0) : null;
        }
    }

    /**
     * Descarga el APK de una entrada remota hacia files/apks/<id>.apk, calcula SHA-256
     * y analiza packageName / versionCode / versionName reales del archivo APK.
     */
    public AppEntry downloadApk(String id, LogCallback log) throws IOException {
        String url;
        String appName;
        synchronized (this) {
            AppEntry entry = findEntryLocked(id);
            if (entry == null) throw new IOException("App no encontrada: " + id);
            if (entry.localSideload) return entry;
            if (entry.downloadUrl == null || entry.downloadUrl.isEmpty()) {
                throw new IOException("Sin URL de descarga en GitHub para " + entry.name + " (ejecuta SYNC GITHUB primero)");
            }
            url = entry.downloadUrl;
            appName = entry.name;
        }

        emitLog(log, "Descargando " + appName + "...");
        File dest = getRemoteApkFile(id);
        File tmp = new File(apksDir, id + ".apk.tmp");

        HttpURLConnection conn = openConnectionFollowingRedirects(url);
        try {
            int code = conn.getResponseCode();
            if (code != 200) {
                throw new IOException("HTTP " + code + " al descargar " + id);
            }
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            InputStream in = conn.getInputStream();
            FileOutputStream out = new FileOutputStream(tmp);
            byte[] buf = new byte[8192];
            long total = 0;
            try {
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                    sha.update(buf, 0, n);
                    total += n;
                }
                out.flush();
            } finally {
                try { out.close(); } catch (Exception ignored) {}
                try { in.close(); } catch (Exception ignored) {}
            }
            if (total <= 0) {
                tmp.delete();
                throw new IOException("Archivo descargado vacío");
            }
            if (dest.exists()) dest.delete();
            if (!tmp.renameTo(dest)) {
                throw new IOException("No se pudo guardar APK en caché");
            }
            String hex = toHex(sha.digest());
            synchronized (this) {
                AppEntry entry = findEntryLocked(id);
                if (entry != null) {
                    enrichFromApkFile(entry, dest, false);
                    entry.sha256 = hex;
                    saveReleaseMetaLocked();
                    emitLog(log, "APK en caché: " + entry.id + " v" + entry.versionName
                            + " (" + formatSize(entry.sizeBytes) + ")");
                    return entry;
                }
            }
            throw new IOException("Entrada eliminada durante descarga: " + id);
        } catch (IOException e) {
            tmp.delete();
            throw e;
        } catch (Exception e) {
            tmp.delete();
            throw new IOException(e.getMessage(), e);
        } finally {
            conn.disconnect();
        }
    }

    /**
     * Importa cualquier archivo .apk elegido por el usuario mediante el selector de archivos
     * Android (ACTION_OPEN_DOCUMENT) a files/local/ y lo expone como local-<sanitizedName>.
     */
    public AppEntry importLocalApk(Uri uri, LogCallback log) throws IOException {
        if (uri == null) throw new IOException("URI nulo");
        ContentResolver cr = appContext.getContentResolver();
        String displayName = queryDisplayName(cr, uri);
        if (displayName == null || displayName.trim().isEmpty()) {
            displayName = "app_" + (System.currentTimeMillis() % 100000) + ".apk";
        }
        String baseName = displayName;
        if (baseName.toLowerCase(Locale.US).endsWith(".apk")) {
            baseName = baseName.substring(0, baseName.length() - 4);
        }
        String sanitized = sanitizeId(baseName);
        if (sanitized.isEmpty()) {
            sanitized = "app_" + (System.currentTimeMillis() % 100000);
        }
        String id = "local-" + sanitized;
        File dest = new File(localDir, id + ".apk");
        File tmp = new File(localDir, id + ".apk.tmp");

        InputStream in = cr.openInputStream(uri);
        if (in == null) throw new IOException("No se pudo abrir el archivo seleccionado");
        try {
            FileOutputStream out = new FileOutputStream(tmp);
            byte[] buf = new byte[8192];
            long total = 0;
            try {
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                    total += n;
                }
                out.flush();
            } finally {
                try { out.close(); } catch (Exception ignored) {}
            }
            if (total <= 0) {
                tmp.delete();
                throw new IOException("Archivo APK vacío");
            }
        } finally {
            try { in.close(); } catch (Exception ignored) {}
        }

        // Valida que sea un APK real antes de aceptarlo
        PackageInfo pi = appContext.getPackageManager().getPackageArchiveInfo(tmp.getAbsolutePath(), 0);
        if (pi == null) {
            tmp.delete();
            throw new IOException("El archivo seleccionado no es un APK válido");
        }

        if (dest.exists()) dest.delete();
        if (!tmp.renameTo(dest)) {
            tmp.delete();
            throw new IOException("No se pudo guardar el APK local");
        }

        AppEntry entry = new AppEntry();
        entry.id = id;
        entry.name = baseName;
        entry.author = "Local APK";
        entry.category = "local";
        entry.localSideload = true;
        entry.summaryEs = "APK importado localmente (" + displayName + ") listo para instalar en el head unit.";
        entry.summaryEn = "Locally imported APK (" + displayName + ") ready to install on head unit.";
        enrichFromApkFile(entry, dest, true);

        synchronized (this) {
            for (int i = localEntries.size() - 1; i >= 0; i--) {
                if (id.equals(localEntries.get(i).id)) {
                    localEntries.remove(i);
                }
            }
            localEntries.add(0, entry);
        }

        emitLog(log, "APK local importado: " + entry.name + " [" + entry.packageName + " v" + entry.versionName + "]");
        return entry;
    }

    /** Elimina un APK importado localmente por su id (local-*). */
    public synchronized boolean removeLocalApk(String id) {
        if (id == null || !id.startsWith("local-")) return false;
        File f = new File(localDir, id + ".apk");
        boolean deleted = !f.exists() || f.delete();
        for (int i = localEntries.size() - 1; i >= 0; i--) {
            if (id.equals(localEntries.get(i).id)) {
                localEntries.remove(i);
                deleted = true;
            }
        }
        return deleted;
    }

    /**
     * Construye el JSON exacto esperado por org.openit5.store.CompanionClient.fetchCatalog().
     */
    public synchronized String buildCatalogJson() {
        try {
            JSONObject root = new JSONObject();
            root.put("companion", COMPANION_NAME);
            root.put("companionVersion", COMPANION_VERSION);
            root.put("catalogName", catalogName);

            JSONArray arr = new JSONArray();
            List<AppEntry> all = getAllEntries();
            for (AppEntry e : all) {
                JSONObject o = new JSONObject();
                o.put("id", e.id);
                o.put("name", e.name);
                o.put("packageName", e.packageName);
                o.put("author", e.author);
                o.put("category", e.category);
                o.put("githubRepo", e.githubRepo);
                o.put("versionName", e.versionName);
                o.put("versionCode", e.versionCode);
                o.put("sizeBytes", e.sizeBytes);
                o.put("cached", e.cached);
                o.put("localSideload", e.localSideload);
                o.put("hasApk", e.hasApk);
                o.put("sha256", e.sha256);
                o.put("summaryEs", e.summaryEs);
                o.put("summaryEn", e.summaryEn);
                arr.put(o);
            }
            root.put("apps", arr);
            return root.toString();
        } catch (Exception e) {
            return "{\"companion\":\"OpenIT5 Companion\",\"companionVersion\":\"1.0\",\"catalogName\":\"OpenIT5\",\"apps\":[]}";
        }
    }

    /**
     * Resuelve el archivo APK local + SHA-256 para /api/download/<id>.
     * Si el APK remoto aún no está en caché pero tiene downloadUrl, intenta descargarlo bajo demanda.
     */
    public ResolvedApk resolveDownloadFile(String id) {
        if (id == null || id.trim().isEmpty()) return null;
        String cleanId = id.trim();
        AppEntry entry;
        synchronized (this) {
            entry = findEntryLocked(cleanId);
        }
        if (entry == null) return null;

        File file = entry.localSideload
                ? new File(localDir, entry.id + ".apk")
                : getRemoteApkFile(entry.id);

        if (!file.isFile() || file.length() <= 0) {
            if (!entry.localSideload && entry.downloadUrl != null && !entry.downloadUrl.isEmpty()) {
                try {
                    entry = downloadApk(entry.id, null);
                    file = getRemoteApkFile(entry.id);
                } catch (Exception ignored) {
                    return null;
                }
            } else {
                return null;
            }
        }

        if (!file.isFile() || file.length() <= 0) return null;

        String sha = entry.sha256;
        if (sha == null || sha.isEmpty()) {
            try {
                sha = computeFileSha256(file);
                synchronized (this) {
                    entry.sha256 = sha;
                }
            } catch (Exception ignored) {
                sha = "";
            }
        }
        return new ResolvedApk(file, sha, entry.id + ".apk");
    }

    private AppEntry findEntryLocked(String id) {
        for (AppEntry e : localEntries) {
            if (id.equals(e.id)) return e;
        }
        for (AppEntry e : remoteEntries) {
            if (id.equals(e.id)) return e;
        }
        return null;
    }

    private File getRemoteApkFile(String id) {
        return new File(apksDir, sanitizeId(id) + ".apk");
    }

    private static String queryDisplayName(ContentResolver cr, Uri uri) {
        Cursor c = null;
        try {
            c = cr.query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) return c.getString(idx);
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) try { c.close(); } catch (Exception ignored) {}
        }
        String last = uri.getLastPathSegment();
        return last != null ? last : "sideload.apk";
    }

    public static boolean matchesWildcard(String text, String pattern) {
        if (text == null || pattern == null) return false;
        StringBuilder regex = new StringBuilder("^");
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == '*') {
                regex.append(".*");
            } else if (c == '?') {
                regex.append('.');
            } else if ("\\.[]{}()+-^$|".indexOf(c) >= 0) {
                regex.append('\\').append(c);
            } else {
                regex.append(c);
            }
        }
        regex.append('$');
        return Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE).matcher(text).matches();
    }

    private static String sanitizeId(String raw) {
        if (raw == null) return "";
        String lower = raw.trim().toLowerCase(Locale.US);
        StringBuilder sb = new StringBuilder(lower.length());
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '-' || c == '_') {
                sb.append(c);
            } else if (c == ' ' || c == '.') {
                sb.append('-');
            }
        }
        String out = sb.toString().replaceAll("-{2,}", "-");
        while (out.startsWith("-")) out = out.substring(1);
        while (out.endsWith("-")) out = out.substring(0, out.length() - 1);
        return out;
    }

    static String httpGetString(String urlStr) throws IOException {
        HttpURLConnection conn = openConnectionFollowingRedirects(urlStr);
        try {
            int code = conn.getResponseCode();
            if (code != 200) {
                throw new IOException("HTTP " + code);
            }
            InputStream in = conn.getInputStream();
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) != -1) {
                baos.write(buf, 0, n);
            }
            in.close();
            return new String(baos.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            conn.disconnect();
        }
    }

    static HttpURLConnection openConnectionFollowingRedirects(String urlStr) throws IOException {
        String current = urlStr;
        for (int redirects = 0; redirects < 5; redirects++) {
            URL url = new URL(current);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setInstanceFollowRedirects(true);
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(25000);
            conn.setRequestProperty("User-Agent", USER_AGENT);
            conn.setRequestProperty("Accept", "application/vnd.github+json, application/json, */*");
            int code = conn.getResponseCode();
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                String loc = conn.getHeaderField("Location");
                conn.disconnect();
                if (loc == null || loc.isEmpty()) throw new IOException("Redirect sin Location");
                current = loc;
                continue;
            }
            return conn;
        }
        throw new IOException("Demasiadas redirecciones HTTP");
    }

    public static String computeFileSha256(File file) throws Exception {
        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        FileInputStream in = new FileInputStream(file);
        byte[] buf = new byte[8192];
        try {
            int n;
            while ((n = in.read(buf)) != -1) {
                sha.update(buf, 0, n);
            }
        } finally {
            try { in.close(); } catch (Exception ignored) {}
        }
        return toHex(sha.digest());
    }

    private static String toHex(byte[] b) {
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (int i = 0; i < b.length; i++) {
            sb.append(String.format(Locale.US, "%02x", b[i] & 0xFF));
        }
        return sb.toString();
    }

    public static String formatSize(long bytes) {
        if (bytes <= 0) return "--";
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        return String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0));
    }

    private static void emitLog(LogCallback log, String msg) {
        if (log != null) log.onLog(msg);
    }
}
