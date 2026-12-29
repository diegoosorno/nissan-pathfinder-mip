package org.openit5.weather;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

/**
 * Lightweight HTTP client for OpenIT5 Companion weather endpoint over Bluetooth MIP/SLIP.
 */
public final class WeatherClient {

    public static final String DEFAULT_BASE_URL = "http://192.168.0.3:8088";
    private static final int CONNECT_TIMEOUT_MS = 6000;
    private static final int READ_TIMEOUT_MS = 20000;

    private WeatherClient() {}

    public static String fetch(double lat, double lon, boolean imperial,
                               Double aheadLat, Double aheadLon) throws IOException {
        String units = imperial ? "imperial" : "metric";
        StringBuilder urlSb = new StringBuilder(160);
        urlSb.append(DEFAULT_BASE_URL)
                .append("/api/weather?lat=")
                .append(String.format(Locale.US, "%.4f", lat))
                .append("&lon=")
                .append(String.format(Locale.US, "%.4f", lon))
                .append("&units=")
                .append(units);
        if (aheadLat != null && aheadLon != null) {
            urlSb.append("&ahead_lat=")
                    .append(String.format(Locale.US, "%.4f", aheadLat.doubleValue()))
                    .append("&ahead_lon=")
                    .append(String.format(Locale.US, "%.4f", aheadLon.doubleValue()));
        }

        HttpURLConnection conn = null;
        InputStream in = null;
        try {
            URL url = new URL(urlSb.toString());
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setUseCaches(false);
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("Connection", "close");

            int code = conn.getResponseCode();
            in = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            if (in == null) {
                throw new IOException("HTTP " + code);
            }
            ByteArrayOutputStream bos = new ByteArrayOutputStream(2048);
            byte[] buf = new byte[1024];
            int n;
            while ((n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
            String body = new String(bos.toByteArray(), "UTF-8");
            if (code < 200 || code >= 300) {
                throw new IOException("HTTP " + code + ": " + body);
            }
            return body;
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
