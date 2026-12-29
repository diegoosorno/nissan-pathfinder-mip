package org.openit5.weather;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Compact weather snapshot returned by OpenIT5 Companion (/api/weather).
 */
public final class WeatherData {

    public static final class Current {
        public double temp;
        public double feels;
        public int humidity;
        public int code;
        public double wind;
        public double gust;
        public int windDir;
        public long visibilityM;
        public boolean isDay;
        public double precip;
    }

    public static final class Hourly {
        public String hour;
        public double temp;
        public int pop;
        public int code;
    }

    public static final class Daily {
        public String date;
        public double max;
        public double min;
        public int pop;
        public int code;
        public String sunrise;
        public String sunset;
        public double uv;
    }

    public static final class Ahead {
        public double lat;
        public double lon;
        public double temp;
        public int code;
        public double precip;
        public double gust;
    }

    public boolean ok;
    public boolean stale;
    public String error;
    public long timestampMs;
    public String units;
    public String timezone;
    public Current current;
    public final List<Hourly> hourly = new ArrayList<Hourly>();
    public final List<Daily> daily = new ArrayList<Daily>();
    public Ahead ahead;

    public boolean isImperial() {
        return "imperial".equalsIgnoreCase(units);
    }

    public static WeatherData parse(String rawJson) {
        if (rawJson == null || rawJson.length() == 0) return null;
        try {
            JSONObject root = new JSONObject(rawJson);
            WeatherData data = new WeatherData();
            data.ok = root.optBoolean("ok", false);
            data.stale = root.optBoolean("stale", false);
            data.error = root.optString("error", "");
            data.timestampMs = root.optLong("ts", System.currentTimeMillis());
            data.units = root.optString("units", "metric");
            data.timezone = root.optString("tz", "");

            if (!data.ok) {
                return data;
            }

            JSONObject cur = root.optJSONObject("current");
            if (cur != null) {
                Current c = new Current();
                c.temp = cur.optDouble("t", 0.0);
                c.feels = cur.optDouble("feels", c.temp);
                c.humidity = cur.optInt("rh", 0);
                c.code = cur.optInt("code", 0);
                c.wind = cur.optDouble("wind", 0.0);
                c.gust = cur.optDouble("gust", 0.0);
                c.windDir = cur.optInt("wdir", 0);
                c.visibilityM = cur.optLong("vis", -1L);
                c.isDay = cur.optInt("isDay", 1) != 0;
                c.precip = cur.optDouble("precip", 0.0);
                data.current = c;
            }

            JSONArray hourlyArr = root.optJSONArray("hourly");
            if (hourlyArr != null) {
                for (int i = 0; i < hourlyArr.length(); i++) {
                    JSONObject item = hourlyArr.optJSONObject(i);
                    if (item == null) continue;
                    Hourly h = new Hourly();
                    h.hour = item.optString("h", "");
                    h.temp = item.optDouble("t", 0.0);
                    h.pop = item.optInt("pop", 0);
                    h.code = item.optInt("code", 0);
                    data.hourly.add(h);
                }
            }

            JSONArray dailyArr = root.optJSONArray("daily");
            if (dailyArr != null) {
                for (int i = 0; i < dailyArr.length(); i++) {
                    JSONObject item = dailyArr.optJSONObject(i);
                    if (item == null) continue;
                    Daily d = new Daily();
                    d.date = item.optString("d", "");
                    d.max = item.optDouble("max", 0.0);
                    d.min = item.optDouble("min", 0.0);
                    d.pop = item.optInt("pop", 0);
                    d.code = item.optInt("code", 0);
                    d.sunrise = item.optString("sunrise", "");
                    d.sunset = item.optString("sunset", "");
                    d.uv = item.optDouble("uv", 0.0);
                    data.daily.add(d);
                }
            }

            JSONObject aheadObj = root.optJSONObject("ahead");
            if (aheadObj != null) {
                Ahead a = new Ahead();
                a.lat = aheadObj.optDouble("lat", 0.0);
                a.lon = aheadObj.optDouble("lon", 0.0);
                a.temp = aheadObj.optDouble("t", 0.0);
                a.code = aheadObj.optInt("code", 0);
                a.precip = aheadObj.optDouble("precip", 0.0);
                a.gust = aheadObj.optDouble("gust", 0.0);
                data.ahead = a;
            }

            return data;
        } catch (Exception ignored) {
            return null;
        }
    }
}
