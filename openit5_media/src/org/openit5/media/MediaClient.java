package org.openit5.media;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

/**
 * Lightweight HTTP client for OpenIT5 Companion media endpoints over Bluetooth MIP/SLIP.
 * Pure Java, API 10 compatible (no StandardCharsets).
 */
public final class MediaClient {

    public static final String DEFAULT_BASE_URL = "http://192.168.0.3:8088";
    private static final int CONNECT_TIMEOUT_MS = 3000;
    private static final int READ_TIMEOUT_MS = 5000;

    private MediaClient() {}

    public static String fetchState() throws IOException {
        byte[] data = getBytes(DEFAULT_BASE_URL + "/api/media", "application/json");
        return new String(data, "UTF-8");
    }

    public static byte[] fetchArt() throws IOException {
        return getBytes(DEFAULT_BASE_URL + "/api/media/art", "image/jpeg");
    }

    public static String sendCommand(String action, String paramKey, long paramVal) throws IOException {
        StringBuilder sb = new StringBuilder(128);
        sb.append(DEFAULT_BASE_URL)
                .append("/api/media/cmd?action=")
                .append(URLEncoder.encode(action, "UTF-8"));
        if (paramKey != null && paramKey.length() > 0) {
            sb.append('&').append(paramKey).append('=').append(paramVal);
        }
        byte[] data = getBytes(sb.toString(), "application/json");
        return new String(data, "UTF-8");
    }

    private static byte[] getBytes(String urlStr, String accept) throws IOException {
        HttpURLConnection conn = null;
        InputStream in = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setUseCaches(false);
            conn.setRequestProperty("Accept", accept);
            conn.setRequestProperty("Connection", "close");

            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new IOException("HTTP " + code);
            }
            in = conn.getInputStream();
            ByteArrayOutputStream bos = new ByteArrayOutputStream(4096);
            byte[] buf = new byte[1024];
            int n;
            while ((n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
            return bos.toByteArray();
        } finally {
            if (in != null) {
                try { in.close(); } catch (Exception ignored) {}
            }
            if (conn != null) {
                try { conn.disconnect(); } catch (Exception ignored) {}
            }
        }
    }
}
