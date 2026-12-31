package org.openit5.companion;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.KeyEvent;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Locale;

/**
 * Puente multimedia para OpenIT5 Now Playing y OpenIT5 Launcher.
 * Lee MediaSessionManager (Spotify, YouTube Music, Apple Music, podcasts, etc.),
 * comprime la carátula a JPEG <= 200x200 para el enlace Bluetooth SLIP y ejecuta comandos.
 */
public final class MediaBridge {

    private static final int ART_MAX_PX = 200;
    private static final int ART_JPEG_QUALITY = 75;
    private static final Object ART_LOCK = new Object();

    private static volatile int preferredIndex = 0;
    private static volatile String lastArtHash = "";
    private static volatile byte[] lastArtBytes = null;
    private static volatile String lastDominantColor = "#00B8E6";

    private MediaBridge() {}

    public static boolean hasNotificationAccess(Context ctx) {
        if (MediaNotificationListener.isConnected()) {
            return true;
        }
        if (ctx == null) return false;
        try {
            String flat = Settings.Secure.getString(
                    ctx.getContentResolver(), "enabled_notification_listeners");
            if (flat == null || flat.isEmpty()) return false;
            String pkg = ctx.getPackageName();
            String cls = MediaNotificationListener.class.getName();
            String[] entries = flat.split(":");
            for (String e : entries) {
                ComponentName cn = ComponentName.unflattenFromString(e);
                if (cn != null && pkg.equals(cn.getPackageName())
                        && cls.equals(cn.getClassName())) {
                    return true;
                }
            }
        } catch (Exception ignored) {}
        return false;
    }

    public static byte[] getArtBytes() {
        synchronized (ART_LOCK) {
            return lastArtBytes;
        }
    }

    public static String getArtHash() {
        synchronized (ART_LOCK) {
            return lastArtHash;
        }
    }

    public static String getStateJson(Context ctx) {
        long now = System.currentTimeMillis();
        boolean perm = hasNotificationAccess(ctx);

        int vol = 0;
        int maxVol = 15;
        AudioManager am = (ctx != null)
                ? (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE) : null;
        if (am != null) {
            try {
                vol = am.getStreamVolume(AudioManager.STREAM_MUSIC);
                maxVol = Math.max(1, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
            } catch (Exception ignored) {}
        }

        JSONObject out = new JSONObject();
        try {
            out.put("ok", true);
            out.put("permissionGranted", perm);
            out.put("hasSession", false);
            out.put("playing", false);
            out.put("state", "none");
            out.put("title", "");
            out.put("artist", "");
            out.put("album", "");
            out.put("appPackage", "");
            out.put("appName", "");
            out.put("positionMs", 0L);
            out.put("durationMs", 0L);
            out.put("artHash", "");
            out.put("hasArt", false);
            out.put("dominantColor", "#00B8E6");
            out.put("volume", vol);
            out.put("maxVolume", maxVol);
            out.put("sessionCount", 0);
            out.put("sessionIndex", 0);
            out.put("ts", now);

            if (!perm || ctx == null) {
                clearArtCache();
                return out.toString();
            }

            List<MediaController> controllers = getActiveControllers(ctx);
            int count = (controllers != null) ? controllers.size() : 0;
            out.put("sessionCount", count);
            if (count == 0) {
                clearArtCache();
                return out.toString();
            }

            int idx = selectControllerIndex(controllers);
            MediaController ctrl = controllers.get(idx);
            out.put("hasSession", true);
            out.put("sessionIndex", idx);

            String pkg = ctrl.getPackageName();
            if (pkg == null) pkg = "";
            out.put("appPackage", pkg);
            out.put("appName", resolveAppLabel(ctx, pkg));

            PlaybackState pb = ctrl.getPlaybackState();
            int pbState = (pb != null) ? pb.getState() : PlaybackState.STATE_NONE;
            boolean playing = (pbState == PlaybackState.STATE_PLAYING);
            out.put("playing", playing);
            out.put("state", stateName(pbState));

            MediaMetadata md = ctrl.getMetadata();
            String title = "";
            String artist = "";
            String album = "";
            long durationMs = 0L;
            Bitmap artBmp = null;

            if (md != null) {
                title = firstNonEmpty(
                        md.getString(MediaMetadata.METADATA_KEY_TITLE),
                        md.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE));
                artist = firstNonEmpty(
                        md.getString(MediaMetadata.METADATA_KEY_ARTIST),
                        md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST),
                        md.getString(MediaMetadata.METADATA_KEY_AUTHOR),
                        md.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE));
                album = firstNonEmpty(
                        md.getString(MediaMetadata.METADATA_KEY_ALBUM),
                        md.getString(MediaMetadata.METADATA_KEY_DISPLAY_DESCRIPTION));
                durationMs = Math.max(0L, md.getLong(MediaMetadata.METADATA_KEY_DURATION));
                artBmp = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
                if (artBmp == null) {
                    artBmp = md.getBitmap(MediaMetadata.METADATA_KEY_ART);
                }
            }

            long posMs = 0L;
            if (pb != null) {
                posMs = pb.getPosition();
                if (playing) {
                    long lastUpd = pb.getLastPositionUpdateTime();
                    if (lastUpd > 0L) {
                        long elapsed = SystemClock.elapsedRealtime() - lastUpd;
                        float speed = pb.getPlaybackSpeed();
                        if (speed <= 0f) speed = 1.0f;
                        if (elapsed > 0L) {
                            posMs += (long) (elapsed * speed);
                        }
                    }
                }
            }
            if (posMs < 0L) posMs = 0L;
            if (durationMs > 0L && posMs > durationMs) posMs = durationMs;

            out.put("title", title);
            out.put("artist", artist);
            out.put("album", album);
            out.put("positionMs", posMs);
            out.put("durationMs", durationMs);

            String artHash = "";
            boolean hasArt = false;
            String domColor = "#00B8E6";
            if (artBmp != null && !artBmp.isRecycled()) {
                String key = title + "|" + artist + "|" + album + "|" + artBmp.getWidth() + "x" + artBmp.getHeight();
                artHash = Integer.toHexString(key.hashCode());
                synchronized (ART_LOCK) {
                    if (!artHash.equals(lastArtHash) || lastArtBytes == null) {
                        encodeAndCacheArtLocked(artBmp, artHash);
                    }
                    hasArt = (lastArtBytes != null && lastArtBytes.length > 0);
                    domColor = lastDominantColor;
                }
            } else {
                clearArtCache();
            }

            out.put("artHash", hasArt ? artHash : "");
            out.put("hasArt", hasArt);
            out.put("dominantColor", domColor);
        } catch (Exception e) {
            try {
                out.put("ok", false);
                out.put("error", e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
            } catch (Exception ignored) {}
        }
        return out.toString();
    }

    public static String executeCommand(Context ctx, String action, long posMs) {
        if (ctx == null || action == null) {
            return getStateJson(ctx);
        }
        String act = action.trim().toLowerCase(Locale.US);
        AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);

        if ("vol_up".equals(act)) {
            if (am != null) {
                try {
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                            AudioManager.ADJUST_RAISE, 0);
                } catch (Exception ignored) {}
            }
            return getStateJson(ctx);
        }
        if ("vol_down".equals(act)) {
            if (am != null) {
                try {
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                            AudioManager.ADJUST_LOWER, 0);
                } catch (Exception ignored) {}
            }
            return getStateJson(ctx);
        }

        List<MediaController> controllers = getActiveControllers(ctx);
        int count = (controllers != null) ? controllers.size() : 0;

        if ("next_source".equals(act)) {
            if (count > 1) {
                preferredIndex = (preferredIndex + 1) % count;
            }
            return getStateJson(ctx);
        }

        if (count > 0) {
            int idx = selectControllerIndex(controllers);
            MediaController ctrl = controllers.get(idx);
            MediaController.TransportControls tc = ctrl.getTransportControls();
            PlaybackState pb = ctrl.getPlaybackState();
            int pbState = (pb != null) ? pb.getState() : PlaybackState.STATE_NONE;
            boolean isPlaying = (pbState == PlaybackState.STATE_PLAYING);

            if ("play_pause".equals(act)) {
                if (isPlaying) tc.pause();
                else tc.play();
            } else if ("play".equals(act)) {
                tc.play();
            } else if ("pause".equals(act)) {
                tc.pause();
            } else if ("next".equals(act)) {
                tc.skipToNext();
            } else if ("prev".equals(act)) {
                tc.skipToPrevious();
            } else if ("stop".equals(act)) {
                tc.stop();
            } else if ("seek".equals(act)) {
                tc.seekTo(Math.max(0L, posMs));
            } else if ("seek_rel".equals(act)) {
                long cur = (pb != null) ? pb.getPosition() : 0L;
                if (isPlaying && pb != null && pb.getLastPositionUpdateTime() > 0L) {
                    long elapsed = SystemClock.elapsedRealtime() - pb.getLastPositionUpdateTime();
                    float speed = pb.getPlaybackSpeed() > 0f ? pb.getPlaybackSpeed() : 1.0f;
                    if (elapsed > 0L) cur += (long) (elapsed * speed);
                }
                long target = Math.max(0L, cur + posMs);
                MediaMetadata md = ctrl.getMetadata();
                long dur = (md != null) ? md.getLong(MediaMetadata.METADATA_KEY_DURATION) : 0L;
                if (dur > 0L && target > dur) target = dur;
                tc.seekTo(target);
            }
        } else if (am != null) {
            // Fallback: dispatch hardware media key when no active controller is returned
            if ("play_pause".equals(act)) {
                dispatchMediaKey(am, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
            } else if ("play".equals(act)) {
                dispatchMediaKey(am, KeyEvent.KEYCODE_MEDIA_PLAY);
            } else if ("pause".equals(act)) {
                dispatchMediaKey(am, KeyEvent.KEYCODE_MEDIA_PAUSE);
            } else if ("next".equals(act)) {
                dispatchMediaKey(am, KeyEvent.KEYCODE_MEDIA_NEXT);
            } else if ("prev".equals(act)) {
                dispatchMediaKey(am, KeyEvent.KEYCODE_MEDIA_PREVIOUS);
            }
        }

        // Pequeña espera para que la app de música actualice su PlaybackState
        try { Thread.sleep(140L); } catch (InterruptedException ignored) {}
        return getStateJson(ctx);
    }

    private static List<MediaController> getActiveControllers(Context ctx) {
        if (ctx == null || !hasNotificationAccess(ctx)) return null;
        try {
            MediaSessionManager msm = (MediaSessionManager) ctx.getSystemService(Context.MEDIA_SESSION_SERVICE);
            if (msm == null) return null;
            ComponentName cn = new ComponentName(ctx, MediaNotificationListener.class);
            return msm.getActiveSessions(cn);
        } catch (SecurityException se) {
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private static int selectControllerIndex(List<MediaController> controllers) {
        int n = controllers.size();
        if (preferredIndex >= 0 && preferredIndex < n) {
            // Si el usuario eligió una fuente específica y está reproduciendo o lista, úsala;
            // si hay otra en PLAYING y la preferida está vacía/stopped, priorizar la activa.
            MediaController pref = controllers.get(preferredIndex);
            int pState = getStateCode(pref);
            if (pState == PlaybackState.STATE_PLAYING
                    || pState == PlaybackState.STATE_BUFFERING
                    || pState == PlaybackState.STATE_PAUSED) {
                return preferredIndex;
            }
        }
        for (int i = 0; i < n; i++) {
            if (getStateCode(controllers.get(i)) == PlaybackState.STATE_PLAYING) {
                preferredIndex = i;
                return i;
            }
        }
        for (int i = 0; i < n; i++) {
            int s = getStateCode(controllers.get(i));
            if (s == PlaybackState.STATE_BUFFERING || s == PlaybackState.STATE_PAUSED) {
                preferredIndex = i;
                return i;
            }
        }
        preferredIndex = 0;
        return 0;
    }

    private static int getStateCode(MediaController ctrl) {
        if (ctrl == null) return PlaybackState.STATE_NONE;
        PlaybackState pb = ctrl.getPlaybackState();
        return (pb != null) ? pb.getState() : PlaybackState.STATE_NONE;
    }

    private static String stateName(int state) {
        switch (state) {
            case PlaybackState.STATE_PLAYING: return "playing";
            case PlaybackState.STATE_PAUSED: return "paused";
            case PlaybackState.STATE_BUFFERING: return "buffering";
            case PlaybackState.STATE_STOPPED: return "stopped";
            case PlaybackState.STATE_CONNECTING: return "connecting";
            case PlaybackState.STATE_SKIPPING_TO_NEXT:
            case PlaybackState.STATE_SKIPPING_TO_PREVIOUS: return "skipping";
            case PlaybackState.STATE_ERROR: return "error";
            default: return "none";
        }
    }

    private static void encodeAndCacheArtLocked(Bitmap src, String hash) {
        int w = src.getWidth();
        int h = src.getHeight();
        if (w <= 0 || h <= 0) {
            lastArtHash = "";
            lastArtBytes = null;
            lastDominantColor = "#00B8E6";
            return;
        }
        float scale = Math.min(1f, (float) ART_MAX_PX / Math.max(w, h));
        int tw = Math.max(1, Math.round(w * scale));
        int th = Math.max(1, Math.round(h * scale));
        Bitmap scaled = (tw == w && th == h) ? src : Bitmap.createScaledBitmap(src, tw, th, true);

        int q = ART_JPEG_QUALITY;
        byte[] bytes = null;
        ByteArrayOutputStream bos = new ByteArrayOutputStream(16384);
        scaled.compress(Bitmap.CompressFormat.JPEG, q, bos);
        bytes = bos.toByteArray();
        if (bytes.length > 19000) {
            bos.reset();
            scaled.compress(Bitmap.CompressFormat.JPEG, 55, bos);
            bytes = bos.toByteArray();
        }

        lastDominantColor = computeDominantHex(scaled);
        lastArtBytes = bytes;
        lastArtHash = hash;

        if (scaled != src && !scaled.isRecycled()) {
            scaled.recycle();
        }
    }

    private static void clearArtCache() {
        synchronized (ART_LOCK) {
            lastArtHash = "";
            lastArtBytes = null;
            lastDominantColor = "#00B8E6";
        }
    }

    private static String computeDominantHex(Bitmap bmp) {
        try {
            Bitmap tiny = Bitmap.createScaledBitmap(bmp, 16, 16, true);
            long rSum = 0, gSum = 0, bSum = 0, wSum = 0;
            float[] hsv = new float[3];
            for (int y = 0; y < tiny.getHeight(); y++) {
                for (int x = 0; x < tiny.getWidth(); x++) {
                    int px = tiny.getPixel(x, y);
                    Color.colorToHSV(px, hsv);
                    // Prefer moderately saturated, visible pixels for accent tint
                    float weight = 0.25f + hsv[1] * 2.5f;
                    if (hsv[2] < 0.15f) weight *= 0.2f;
                    if (hsv[2] > 0.92f && hsv[1] < 0.15f) weight *= 0.2f;
                    int w = Math.max(1, Math.round(weight * 10f));
                    rSum += (long) Color.red(px) * w;
                    gSum += (long) Color.green(px) * w;
                    bSum += (long) Color.blue(px) * w;
                    wSum += w;
                }
            }
            if (tiny != bmp && !tiny.isRecycled()) tiny.recycle();
            if (wSum <= 0) return "#00B8E6";
            int r = (int) (rSum / wSum);
            int g = (int) (gSum / wSum);
            int b = (int) (bSum / wSum);
            // Boost value slightly if too dark
            Color.RGBToHSV(r, g, b, hsv);
            if (hsv[2] < 0.45f) hsv[2] = 0.45f;
            if (hsv[1] > 0.85f) hsv[1] = 0.85f;
            int out = Color.HSVToColor(hsv);
            return String.format(Locale.US, "#%02X%02X%02X", Color.red(out), Color.green(out), Color.blue(out));
        } catch (Exception ignored) {
            return "#00B8E6";
        }
    }

    private static void dispatchMediaKey(AudioManager am, int keyCode) {
        try {
            long eventTime = SystemClock.uptimeMillis();
            am.dispatchMediaKeyEvent(new KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0));
            am.dispatchMediaKeyEvent(new KeyEvent(eventTime, eventTime, KeyEvent.ACTION_UP, keyCode, 0));
        } catch (Exception ignored) {}
    }

    private static String resolveAppLabel(Context ctx, String pkg) {
        if (pkg == null || pkg.isEmpty()) return "";
        try {
            PackageManager pm = ctx.getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            CharSequence label = pm.getApplicationLabel(ai);
            if (label != null) return label.toString();
        } catch (Exception ignored) {}
        int dot = pkg.lastIndexOf('.');
        return (dot >= 0 && dot < pkg.length() - 1) ? pkg.substring(dot + 1) : pkg;
    }

    private static String firstNonEmpty(String... values) {
        if (values == null) return "";
        for (String v : values) {
            if (v != null && !v.trim().isEmpty()) return v.trim();
        }
        return "";
    }
}
