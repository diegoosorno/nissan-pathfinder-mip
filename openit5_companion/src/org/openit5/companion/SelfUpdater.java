package org.openit5.companion;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * In-app self-updater for OpenIT5 Companion using GitHub Releases.
 * Downloads openit5_companion*.apk, verifies SHA-256 against SHA256SUMS.txt (when present),
 * validates packageName & versionCode, and commits via Android PackageInstaller.
 */
public final class SelfUpdater {

    public static final String ACTION_INSTALL_STATUS = "org.openit5.companion.ACTION_INSTALL_STATUS";
    public static final String UP_TO_DATE = "__UP_TO_DATE__";

    public static final class UpdateInfo {
        public String tag = "";
        public String apkUrl = "";
        public String apkName = "";
        public long size = 0L;
        public String expectedSha256 = "";
    }

    private SelfUpdater() {}

    public static UpdateInfo fetchLatest() throws Exception {
        JSONObject rel = fetchLatestReleaseJson();
        if (rel == null) return null;

        JSONArray assets = rel.optJSONArray("assets");
        if (assets == null || assets.length() == 0) return null;

        UpdateInfo info = new UpdateInfo();
        info.tag = rel.optString("tag_name", "");
        String sumsUrl = "";

        for (int i = 0; i < assets.length(); i++) {
            JSONObject a = assets.optJSONObject(i);
            if (a == null) continue;
            String name = a.optString("name", "");
            String url = a.optString("browser_download_url", "");
            if (info.apkUrl.isEmpty() && CatalogManager.matchesWildcard(name, CatalogManager.COMPANION_ASSET_PATTERN)) {
                info.apkName = name;
                info.apkUrl = url;
                info.size = a.optLong("size", 0L);
            } else if ("SHA256SUMS.txt".equalsIgnoreCase(name)) {
                sumsUrl = url;
            }
        }

        if (info.apkUrl.isEmpty()) {
            return null;
        }

        if (!sumsUrl.isEmpty()) {
            try {
                String sums = CatalogManager.httpGetString(sumsUrl);
                info.expectedSha256 = parseSha256ForAsset(sums, info.apkName);
            } catch (Exception ignored) {
                // SHA256SUMS is optional if unreachable, though normally present on releases.
            }
        }
        return info;
    }

    private static JSONObject fetchLatestReleaseJson() throws Exception {
        String latestUrl = "https://api.github.com/repos/" + CatalogManager.COMPANION_REPO + "/releases/latest";
        try {
            return new JSONObject(CatalogManager.httpGetString(latestUrl));
        } catch (IOException e) {
            String listUrl = "https://api.github.com/repos/" + CatalogManager.COMPANION_REPO + "/releases?per_page=1";
            JSONArray arr = new JSONArray(CatalogManager.httpGetString(listUrl));
            return arr.length() > 0 ? arr.optJSONObject(0) : null;
        }
    }

    private static String parseSha256ForAsset(String sumsText, String assetName) {
        if (sumsText == null || assetName == null) return "";
        String[] lines = sumsText.split("\\r?\\n");
        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isEmpty()) continue;
            String[] parts = line.split("\\s+", 2);
            if (parts.length < 2) continue;
            String hash = parts[0].trim().toLowerCase(Locale.US);
            String name = parts[1].trim();
            if (name.startsWith("*")) name = name.substring(1).trim();
            if (assetName.equalsIgnoreCase(name) && hash.length() == 64) {
                return hash;
            }
        }
        return "";
    }

    public static File download(Context ctx, UpdateInfo info, CatalogManager.LogCallback log) throws Exception {
        File dir = new File(ctx.getCacheDir(), "self_update");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("No se pudo crear caché de actualización");
        }
        File tmp = new File(dir, "openit5_companion.apk.tmp");
        File dest = new File(dir, "openit5_companion.apk");
        if (tmp.exists()) tmp.delete();

        emit(log, "Descargando " + info.apkName + " (" + info.tag + ")...");
        HttpURLConnection conn = CatalogManager.openConnectionFollowingRedirects(info.apkUrl);
        try {
            int code = conn.getResponseCode();
            if (code != 200) {
                throw new IOException("HTTP " + code + " al descargar " + info.apkName);
            }
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            InputStream in = conn.getInputStream();
            FileOutputStream out = new FileOutputStream(tmp);
            byte[] buf = new byte[8192];
            long total = 0L;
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
            if (total <= 0L) {
                tmp.delete();
                throw new IOException("APK descargado vacío");
            }
            String actualHex = toHex(sha.digest());
            if (info.expectedSha256 != null && !info.expectedSha256.isEmpty()) {
                if (!info.expectedSha256.equalsIgnoreCase(actualHex)) {
                    tmp.delete();
                    throw new IOException("SHA-256 no coincide");
                }
                emit(log, "SHA-256 verificado OK");
            }
            if (dest.exists()) dest.delete();
            if (!tmp.renameTo(dest)) {
                throw new IOException("No se pudo guardar APK descargado");
            }
            return dest;
        } catch (Exception e) {
            tmp.delete();
            throw e;
        } finally {
            conn.disconnect();
        }
    }

    /**
     * Validates archive packageName and versionCode against the installed app.
     * Returns null if valid upgrade, UP_TO_DATE if archive <= installed, or error message.
     */
    @SuppressWarnings("deprecation")
    public static String validate(Context ctx, File apk) {
        if (apk == null || !apk.isFile()) {
            return "Archivo APK inválido";
        }
        PackageManager pm = ctx.getPackageManager();
        PackageInfo archive = pm.getPackageArchiveInfo(apk.getAbsolutePath(), 0);
        if (archive == null) {
            return "No se pudo leer el APK descargado";
        }
        if (!ctx.getPackageName().equals(archive.packageName)) {
            return "Paquete no coincide: " + archive.packageName;
        }
        try {
            PackageInfo installed = pm.getPackageInfo(ctx.getPackageName(), 0);
            long archCode = getVersionCode(archive);
            long instCode = getVersionCode(installed);
            if (archCode <= instCode) {
                return UP_TO_DATE;
            }
        } catch (Exception e) {
            return "No se pudo verificar versión instalada: " + e.getMessage();
        }
        return null;
    }

    public static void install(Context ctx, File apk) throws IOException {
        PackageInstaller pi = ctx.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params =
                new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(ctx.getPackageName());

        int sessionId = pi.createSession(params);
        PackageInstaller.Session session = null;
        try {
            session = pi.openSession(sessionId);
            InputStream in = new FileInputStream(apk);
            OutputStream out = session.openWrite("base.apk", 0, apk.length());
            byte[] buf = new byte[8192];
            try {
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                }
                session.fsync(out);
            } finally {
                try { out.close(); } catch (Exception ignored) {}
                try { in.close(); } catch (Exception ignored) {}
            }

            Intent callbackIntent = new Intent(ctx, MainActivity.class);
            callbackIntent.setAction(ACTION_INSTALL_STATUS);
            callbackIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 31) {
                flags |= PendingIntent.FLAG_MUTABLE;
            }
            PendingIntent piCallback = PendingIntent.getActivity(ctx, 4242, callbackIntent, flags);
            session.commit(piCallback.getIntentSender());
        } catch (IOException e) {
            if (session != null) {
                try { session.abandon(); } catch (Exception ignored) {}
            }
            throw e;
        } catch (RuntimeException e) {
            if (session != null) {
                try { session.abandon(); } catch (Exception ignored) {}
            }
            throw new IOException(e.getMessage(), e);
        } finally {
            if (session != null) {
                try { session.close(); } catch (Exception ignored) {}
            }
        }
    }

    @SuppressWarnings("deprecation")
    private static long getVersionCode(PackageInfo pi) {
        if (Build.VERSION.SDK_INT >= 28) {
            return pi.getLongVersionCode();
        }
        return pi.versionCode;
    }

    private static String toHex(byte[] bytes) {
        char[] hex = "0123456789abcdef".toCharArray();
        char[] out = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int v = bytes[i] & 0xFF;
            out[i * 2] = hex[v >>> 4];
            out[i * 2 + 1] = hex[v & 0x0F];
        }
        return new String(out);
    }

    private static void emit(CatalogManager.LogCallback log, String msg) {
        if (log != null) log.onLog(msg);
    }
}
