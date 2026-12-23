package org.openit5.store;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Cliente HTTP ligero sobre el túnel Bluetooth MIP/SLIP (192.168.0.3:8088)
 * hacia OpenIT5 Companion en el teléfono. 100 % compatible con Android 2.3.7 (API 10).
 */
public final class CompanionClient {

    public static final String DEFAULT_BASE_URL = "http://192.168.0.3:8088";

    public static final class CatalogResponse {
        public String companionName = "OpenIT5 Companion";
        public String companionVersion = "";
        public String catalogName = "OpenIT5 Catalog";
        public final List<StoreEntry> apps = new ArrayList<StoreEntry>();
    }

    public interface DownloadProgress {
        void onProgress(long bytesDone, long bytesTotal);
    }

    public static final class DownloadResult {
        public long bytesWritten;
        public String sha256Hex;
        public String expectedSha256;
    }

    private final String baseUrl;

    public CompanionClient(String baseUrl) {
        this.baseUrl = (baseUrl != null && baseUrl.length() > 0) ? baseUrl : DEFAULT_BASE_URL;
    }

    public CatalogResponse fetchCatalog() throws Exception {
        String body = httpGetString(baseUrl + "/api/catalog", 5000, 12000);
        JSONObject root = new JSONObject(body);
        CatalogResponse resp = new CatalogResponse();
        resp.companionName = root.optString("companion", "OpenIT5 Companion");
        resp.companionVersion = root.optString("companionVersion", "");
        resp.catalogName = root.optString("catalogName", "OpenIT5 Catalog");

        JSONArray arr = root.optJSONArray("apps");
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                StoreEntry e = new StoreEntry();
                e.id            = o.optString("id", "");
                e.name          = o.optString("name", e.id);
                e.packageName   = o.optString("packageName", "");
                e.author        = o.optString("author", "");
                e.category      = o.optString("category", "app");
                e.githubRepo    = o.optString("githubRepo", "");
                e.versionName   = o.optString("versionName", "");
                e.versionCode   = o.optInt("versionCode", 0);
                e.sizeBytes     = o.optLong("sizeBytes", 0L);
                e.cached        = o.optBoolean("cached", false);
                e.localSideload = o.optBoolean("localSideload", false);
                e.hasApk        = o.optBoolean("hasApk", false);
                e.sha256        = o.optString("sha256", "");
                e.summaryEs     = o.optString("summaryEs", "");
                e.summaryEn     = o.optString("summaryEn", "");
                resp.apps.add(e);
            }
        }
        return resp;
    }

    public DownloadResult downloadApk(String appId, OutputStream out, DownloadProgress cb) throws Exception {
        URL url = new URL(baseUrl + "/api/download/" + appId);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(6000);
        conn.setReadTimeout(20000);
        conn.setRequestProperty("Connection", "close");
        conn.setUseCaches(false);

        int code = conn.getResponseCode();
        if (code != 200) {
            String err = "";
            try { err = readAll(conn.getErrorStream()); } catch (Exception ignored) {}
            conn.disconnect();
            throw new IOException("HTTP " + code + (err.length() > 0 ? (": " + err) : ""));
        }

        long total = conn.getContentLength();
        String expectedSha = conn.getHeaderField("X-APK-SHA256");

        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        InputStream in = conn.getInputStream();
        byte[] buf = new byte[4096];
        long written = 0L;
        long lastNotify = 0L;
        try {
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
                sha.update(buf, 0, n);
                written += n;
                if (cb != null && (written - lastNotify >= 8192L || written == total)) {
                    lastNotify = written;
                    cb.onProgress(written, total);
                }
            }
            out.flush();
            if (cb != null) {
                cb.onProgress(written, total > 0 ? total : written);
            }
        } finally {
            try { in.close(); } catch (Exception ignored) {}
            conn.disconnect();
        }

        DownloadResult res = new DownloadResult();
        res.bytesWritten = written;
        res.sha256Hex = toHex(sha.digest());
        res.expectedSha256 = (expectedSha != null) ? expectedSha.trim().toLowerCase(Locale.US) : "";
        return res;
    }

    private static String httpGetString(String urlStr, int connTimeout, int readTimeout) throws IOException {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(connTimeout);
        conn.setReadTimeout(readTimeout);
        conn.setRequestProperty("Connection", "close");
        conn.setUseCaches(false);
        try {
            int code = conn.getResponseCode();
            if (code != 200) {
                throw new IOException("HTTP " + code);
            }
            return readAll(conn.getInputStream());
        } finally {
            conn.disconnect();
        }
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) return "";
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[2048];
        int n;
        while ((n = in.read(buf)) != -1) {
            baos.write(buf, 0, n);
        }
        in.close();
        return new String(baos.toByteArray(), "UTF-8");
    }

    private static String toHex(byte[] b) {
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (int i = 0; i < b.length; i++) {
            sb.append(String.format(Locale.US, "%02x", b[i] & 0xFF));
        }
        return sb.toString();
    }
}
