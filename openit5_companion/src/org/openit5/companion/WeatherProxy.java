package org.openit5.companion;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Proxy ligero hacia Open-Meteo (sin API key) para el endpoint :8088/api/weather.
 * Devuelve JSON ultracompacto con caché en memoria (TTL 10 min) y soporte opcional
 * de punto adelantado ("ahead") para el pronóstico en ruta del head unit.
 */
public final class WeatherProxy {

    private static final long CACHE_TTL_MS = 10L * 60L * 1000L;
    private static final int CONNECT_TIMEOUT_MS = 8000;
    private static final int READ_TIMEOUT_MS = 8000;
    private static final int MAX_CACHE_ENTRIES = 16;

    private static final class CacheEntry {
        final long ts;
        final String json;

        CacheEntry(long ts, String json) {
            this.ts = ts;
            this.json = json;
        }
    }

    private static final Map<String, CacheEntry> cache = new HashMap<String, CacheEntry>();

    private WeatherProxy() {}

    public static synchronized String getWeatherJson(double lat, double lon, String units) {
        return getWeatherJson(lat, lon, units, null, null);
    }

    public static synchronized String getWeatherJson(double lat, double lon, String units,
                                                     Double aheadLat, Double aheadLon) {
        String normUnits = "imperial".equalsIgnoreCase(units) ? "imperial" : "metric";
        boolean hasAhead = aheadLat != null && aheadLon != null
                && !Double.isNaN(aheadLat) && !Double.isNaN(aheadLon)
                && !Double.isInfinite(aheadLat) && !Double.isInfinite(aheadLon)
                && Math.abs(aheadLat) <= 90.0 && Math.abs(aheadLon) <= 180.0;

        String key = buildCacheKey(lat, lon, normUnits, hasAhead ? aheadLat : null, hasAhead ? aheadLon : null);
        long now = System.currentTimeMillis();
        CacheEntry cached = cache.get(key);
        if (cached != null && (now - cached.ts) < CACHE_TTL_MS) {
            return cached.json;
        }

        try {
            String raw = fetchUrl(buildForecastUrl(lat, lon, normUnits));
            JSONObject src = new JSONObject(raw);

            JSONObject out = new JSONObject();
            out.put("ok", true);
            out.put("ts", now);
            out.put("units", normUnits);
            out.put("tz", src.optString("timezone", ""));

            JSONObject curSrc = src.optJSONObject("current");
            JSONObject cur = new JSONObject();
            if (curSrc != null) {
                cur.put("t", round1(curSrc.optDouble("temperature_2m", Double.NaN)));
                cur.put("feels", round1(curSrc.optDouble("apparent_temperature", Double.NaN)));
                cur.put("rh", curSrc.optInt("relative_humidity_2m", 0));
                cur.put("code", curSrc.optInt("weather_code", 0));
                cur.put("wind", round1(curSrc.optDouble("wind_speed_10m", 0.0)));
                cur.put("gust", round1(curSrc.optDouble("wind_gusts_10m", 0.0)));
                cur.put("wdir", curSrc.optInt("wind_direction_10m", 0));
                cur.put("vis", round0(curSrc.optDouble("visibility", -1.0)));
                cur.put("isDay", curSrc.optInt("is_day", 1));
                cur.put("precip", round1(curSrc.optDouble("precipitation", 0.0)));
            }
            out.put("current", cur);

            JSONObject hourlySrc = src.optJSONObject("hourly");
            JSONArray hourlyOut = new JSONArray();
            if (hourlySrc != null) {
                JSONArray times = hourlySrc.optJSONArray("time");
                JSONArray temps = hourlySrc.optJSONArray("temperature_2m");
                JSONArray pops = hourlySrc.optJSONArray("precipitation_probability");
                JSONArray codes = hourlySrc.optJSONArray("weather_code");
                int n = times != null ? Math.min(times.length(), 24) : 0;
                for (int i = 0; i < n; i++) {
                    JSONObject item = new JSONObject();
                    item.put("h", extractHourMinute(times.optString(i, "")));
                    item.put("t", round1(temps != null ? temps.optDouble(i, 0.0) : 0.0));
                    item.put("pop", pops != null ? pops.optInt(i, 0) : 0);
                    item.put("code", codes != null ? codes.optInt(i, 0) : 0);
                    hourlyOut.put(item);
                }
            }
            out.put("hourly", hourlyOut);

            JSONObject dailySrc = src.optJSONObject("daily");
            JSONArray dailyOut = new JSONArray();
            if (dailySrc != null) {
                JSONArray dates = dailySrc.optJSONArray("time");
                JSONArray maxs = dailySrc.optJSONArray("temperature_2m_max");
                JSONArray mins = dailySrc.optJSONArray("temperature_2m_min");
                JSONArray pops = dailySrc.optJSONArray("precipitation_probability_max");
                JSONArray codes = dailySrc.optJSONArray("weather_code");
                JSONArray rises = dailySrc.optJSONArray("sunrise");
                JSONArray sets = dailySrc.optJSONArray("sunset");
                JSONArray uvs = dailySrc.optJSONArray("uv_index_max");
                int n = dates != null ? Math.min(dates.length(), 5) : 0;
                for (int i = 0; i < n; i++) {
                    JSONObject item = new JSONObject();
                    item.put("d", dates.optString(i, ""));
                    item.put("max", round1(maxs != null ? maxs.optDouble(i, 0.0) : 0.0));
                    item.put("min", round1(mins != null ? mins.optDouble(i, 0.0) : 0.0));
                    item.put("pop", pops != null ? pops.optInt(i, 0) : 0);
                    item.put("code", codes != null ? codes.optInt(i, 0) : 0);
                    item.put("sunrise", extractHourMinute(rises != null ? rises.optString(i, "") : ""));
                    item.put("sunset", extractHourMinute(sets != null ? sets.optString(i, "") : ""));
                    item.put("uv", round1(uvs != null ? uvs.optDouble(i, 0.0) : 0.0));
                    dailyOut.put(item);
                }
            }
            out.put("daily", dailyOut);

            if (hasAhead) {
                try {
                    String aheadRaw = fetchUrl(buildAheadUrl(aheadLat, aheadLon, normUnits));
                    JSONObject aheadSrc = new JSONObject(aheadRaw);
                    JSONObject aheadCur = aheadSrc.optJSONObject("current");
                    if (aheadCur != null) {
                        JSONObject aheadOut = new JSONObject();
                        aheadOut.put("lat", round4(aheadLat));
                        aheadOut.put("lon", round4(aheadLon));
                        aheadOut.put("t", round1(aheadCur.optDouble("temperature_2m", 0.0)));
                        aheadOut.put("code", aheadCur.optInt("weather_code", 0));
                        aheadOut.put("precip", round1(aheadCur.optDouble("precipitation", 0.0)));
                        aheadOut.put("gust", round1(aheadCur.optDouble("wind_gusts_10m", 0.0)));
                        out.put("ahead", aheadOut);
                    }
                } catch (Exception ignored) {
                    // El punto "ahead" es opcional; si falla, devolvemos el clima principal.
                }
            }

            String json = out.toString();
            if (cache.size() >= MAX_CACHE_ENTRIES) {
                evictOldest();
            }
            cache.put(key, new CacheEntry(now, json));
            return json;
        } catch (Exception e) {
            if (cached != null) {
                try {
                    JSONObject stale = new JSONObject(cached.json);
                    stale.put("stale", true);
                    return stale.toString();
                } catch (Exception ignored) {
                    return cached.json;
                }
            }
            try {
                JSONObject err = new JSONObject();
                err.put("ok", false);
                err.put("error", e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
                return err.toString();
            } catch (Exception ignored) {
                return "{\"ok\":false,\"error\":\"weather_fetch_failed\"}";
            }
        }
    }

    private static String buildForecastUrl(double lat, double lon, String normUnits) {
        StringBuilder sb = new StringBuilder(384);
        sb.append("https://api.open-meteo.com/v1/forecast?latitude=")
                .append(String.format(Locale.US, "%.4f", lat))
                .append("&longitude=")
                .append(String.format(Locale.US, "%.4f", lon))
                .append("&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,wind_gusts_10m,wind_direction_10m,visibility,is_day,precipitation")
                .append("&hourly=temperature_2m,precipitation_probability,weather_code,visibility")
                .append("&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset,uv_index_max")
                .append("&forecast_days=5&forecast_hours=24&timezone=auto");
        if ("imperial".equals(normUnits)) {
            sb.append("&temperature_unit=fahrenheit&wind_speed_unit=mph");
        }
        return sb.toString();
    }

    private static String buildAheadUrl(double lat, double lon, String normUnits) {
        StringBuilder sb = new StringBuilder(224);
        sb.append("https://api.open-meteo.com/v1/forecast?latitude=")
                .append(String.format(Locale.US, "%.4f", lat))
                .append("&longitude=")
                .append(String.format(Locale.US, "%.4f", lon))
                .append("&current=temperature_2m,weather_code,precipitation,wind_gusts_10m")
                .append("&timezone=auto");
        if ("imperial".equals(normUnits)) {
            sb.append("&temperature_unit=fahrenheit&wind_speed_unit=mph");
        }
        return sb.toString();
    }

    private static String fetchUrl(String urlStr) throws Exception {
        HttpURLConnection conn = null;
        InputStream in = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("User-Agent", "OpenIT5-Companion/" + CatalogManager.COMPANION_VERSION);

            int code = conn.getResponseCode();
            in = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            if (in == null) {
                throw new Exception("HTTP " + code);
            }
            ByteArrayOutputStream bos = new ByteArrayOutputStream(4096);
            byte[] buf = new byte[2048];
            int n;
            while ((n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
            String body = new String(bos.toByteArray(), StandardCharsets.UTF_8);
            if (code < 200 || code >= 300) {
                throw new Exception("HTTP " + code + ": " + (body.length() > 120 ? body.substring(0, 120) : body));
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

    private static String buildCacheKey(double lat, double lon, String units,
                                        Double aheadLat, Double aheadLon) {
        String base = String.format(Locale.US, "%.2f,%.2f|%s", lat, lon, units);
        if (aheadLat != null && aheadLon != null) {
            base += String.format(Locale.US, "|%.2f,%.2f", aheadLat, aheadLon);
        }
        return base;
    }

    private static void evictOldest() {
        String oldestKey = null;
        long oldestTs = Long.MAX_VALUE;
        for (Map.Entry<String, CacheEntry> e : cache.entrySet()) {
            if (e.getValue().ts < oldestTs) {
                oldestTs = e.getValue().ts;
                oldestKey = e.getKey();
            }
        }
        if (oldestKey != null) {
            cache.remove(oldestKey);
        }
    }

    private static String extractHourMinute(String iso) {
        if (iso == null) return "";
        int tIdx = iso.indexOf('T');
        if (tIdx >= 0 && iso.length() >= tIdx + 6) {
            return iso.substring(tIdx + 1, tIdx + 6);
        }
        return iso;
    }

    private static double round1(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0.0;
        return Math.round(v * 10.0) / 10.0;
    }

    private static double round4(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0.0;
        return Math.round(v * 10000.0) / 10000.0;
    }

    private static long round0(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return -1L;
        return Math.round(v);
    }
}
