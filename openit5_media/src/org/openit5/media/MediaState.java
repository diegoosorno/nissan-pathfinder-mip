package org.openit5.media;

import android.graphics.Color;
import android.os.SystemClock;

import org.json.JSONObject;

/**
 * Immutable snapshot of /api/media from OpenIT5 Companion with local elapsed extrapolation.
 */
public final class MediaState {

    public boolean ok = false;
    public boolean permissionGranted = false;
    public boolean hasSession = false;
    public boolean playing = false;
    public String state = "none";
    public String title = "";
    public String artist = "";
    public String album = "";
    public String appPackage = "";
    public String appName = "";
    public long positionMs = 0L;
    public long durationMs = 0L;
    public String artHash = "";
    public boolean hasArt = false;
    public int dominantColor = 0xFF00B8E6;
    public int volume = 0;
    public int maxVolume = 15;
    public int sessionCount = 0;
    public int sessionIndex = 0;
    public long fetchedElapsedMs = 0L;

    public static MediaState parse(String json) {
        if (json == null || json.length() == 0) return null;
        try {
            JSONObject obj = new JSONObject(json);
            MediaState s = new MediaState();
            s.ok = obj.optBoolean("ok", true);
            s.permissionGranted = obj.optBoolean("permissionGranted", false);
            s.hasSession = obj.optBoolean("hasSession", false);
            s.playing = obj.optBoolean("playing", false);
            s.state = obj.optString("state", "none");
            s.title = obj.optString("title", "");
            s.artist = obj.optString("artist", "");
            s.album = obj.optString("album", "");
            s.appPackage = obj.optString("appPackage", "");
            s.appName = obj.optString("appName", "");
            s.positionMs = Math.max(0L, obj.optLong("positionMs", 0L));
            s.durationMs = Math.max(0L, obj.optLong("durationMs", 0L));
            s.artHash = obj.optString("artHash", "");
            s.hasArt = obj.optBoolean("hasArt", false);
            String hex = obj.optString("dominantColor", "#00B8E6");
            try {
                s.dominantColor = Color.parseColor(hex);
            } catch (Exception ignored) {
                s.dominantColor = 0xFF00B8E6;
            }
            s.volume = Math.max(0, obj.optInt("volume", 0));
            s.maxVolume = Math.max(1, obj.optInt("maxVolume", 15));
            s.sessionCount = Math.max(0, obj.optInt("sessionCount", 0));
            s.sessionIndex = Math.max(0, obj.optInt("sessionIndex", 0));
            s.fetchedElapsedMs = SystemClock.elapsedRealtime();
            return s;
        } catch (Exception ignored) {
            return null;
        }
    }

    public static MediaState demo(boolean playing, long posMs) {
        MediaState s = new MediaState();
        s.ok = true;
        s.permissionGranted = true;
        s.hasSession = true;
        s.playing = playing;
        s.state = playing ? "playing" : "paused";
        s.title = "Midnight Highway (Demo)";
        s.artist = "OpenIT5 Sound System";
        s.album = "R52 Touring Sessions";
        s.appPackage = "demo.player";
        s.appName = "DEMO";
        s.durationMs = 234000L; // 3:54
        s.positionMs = Math.max(0L, Math.min(posMs, s.durationMs));
        s.artHash = "";
        s.hasArt = false;
        s.dominantColor = 0xFFE87E3A;
        s.volume = 11;
        s.maxVolume = 15;
        s.sessionCount = 1;
        s.sessionIndex = 0;
        s.fetchedElapsedMs = SystemClock.elapsedRealtime();
        return s;
    }

    public long getLivePositionMs() {
        long p = positionMs;
        if (playing && fetchedElapsedMs > 0L) {
            long dt = SystemClock.elapsedRealtime() - fetchedElapsedMs;
            if (dt > 0L) p += dt;
        }
        if (p < 0L) p = 0L;
        if (durationMs > 0L && p > durationMs) p = durationMs;
        return p;
    }

    public static String formatTime(long ms) {
        if (ms < 0L) ms = 0L;
        long totalSec = ms / 1000L;
        long min = totalSec / 60L;
        long sec = totalSec % 60L;
        if (min >= 60L) {
            long hr = min / 60L;
            min = min % 60L;
            return hr + ":" + (min < 10 ? "0" : "") + min + ":" + (sec < 10 ? "0" : "") + sec;
        }
        return min + ":" + (sec < 10 ? "0" : "") + sec;
    }
}
