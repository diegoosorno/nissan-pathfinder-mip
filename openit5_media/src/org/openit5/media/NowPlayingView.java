package org.openit5.media;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import java.util.Locale;

/**
 * 800x480 WVGA landscape Canvas UI for OpenIT5 Now Playing.
 * Timeless Japanese Futurism palette with dynamic album-art tint and CAN night dimming.
 */
public final class NowPlayingView extends View {

    public interface Actions {
        void onPlayPause();
        void onPrev();
        void onNext();
        void onSeekRelative(long deltaMs);
        void onSeekTo(long posMs);
        void onVolumeUp();
        void onVolumeDown();
        void onNextSource();
        void onToggleDemo();
    }

    private final Actions actions;
    private MediaState state;
    private Bitmap artBitmap;
    private boolean connected = false;
    private boolean demoMode = false;
    private boolean nightDim = false;
    private boolean hasSpeed = false;
    private float speedKmh = 0f;
    private boolean scrubbing = false;
    private float scrubFraction = 0f;
    private int pressedId = 0;

    // Hit IDs
    private static final int BTN_PLAY   = 1;
    private static final int BTN_PREV   = 2;
    private static final int BTN_NEXT   = 3;
    private static final int BTN_REW    = 4;
    private static final int BTN_FWD    = 5;
    private static final int BTN_VOLDN  = 6;
    private static final int BTN_VOLUP  = 7;
    private static final int BTN_SRC    = 8;
    private static final int BTN_DEMO   = 9;

    // Hit rects
    private final RectF rcRew   = new RectF();
    private final RectF rcPrev  = new RectF();
    private final RectF rcPlay  = new RectF();
    private final RectF rcNext  = new RectF();
    private final RectF rcFwd   = new RectF();
    private final RectF rcVolDn = new RectF();
    private final RectF rcVolUp = new RectF();
    private final RectF rcSrc   = new RectF();
    private final RectF rcDemo  = new RectF();
    private final RectF rcBar   = new RectF();
    private final RectF rcArt   = new RectF();
    private final RectF tmpRect = new RectF();
    private final Rect srcRect  = new Rect();
    private final Paint paint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path     = new Path();

    public NowPlayingView(Context ctx, Actions actions) {
        super(ctx);
        this.actions = actions;
        setFocusable(true);
        setClickable(true);
    }

    public void setMediaState(MediaState state, boolean connected) {
        this.state = state;
        this.connected = connected;
        invalidate();
    }

    public void setArtBitmap(Bitmap bmp) {
        this.artBitmap = bmp;
        invalidate();
    }

    public void setDemoMode(boolean demoMode) {
        this.demoMode = demoMode;
        invalidate();
    }

    public void setNightDim(boolean nightDim) {
        if (this.nightDim != nightDim) {
            this.nightDim = nightDim;
            invalidate();
        }
    }

    public void setSpeed(boolean hasSpeed, float speedKmh) {
        this.hasSpeed = hasSpeed;
        this.speedKmh = speedKmh;
        invalidate();
    }

    private int cBg()     { return nightDim ? 0xFF040609 : 0xFF05070B; }
    private int cPanel()  { return nightDim ? 0xFF090E14 : 0xFF0E141D; }
    private int cLine()   { return nightDim ? 0xFF17222E : 0xFF213042; }
    private int cText()   { return nightDim ? 0xFFB8C7D6 : 0xFFF1F5F9; }
    private int cMuted()  { return nightDim ? 0xFF5E7185 : 0xFF8AA0B5; }
    private int cCyan()   { return nightDim ? 0xFF0084AA : 0xFF38D4FF; }
    private int cCopper() { return nightDim ? 0xFFB05F26 : 0xFFE87E3A; }
    private int cJade()   { return nightDim ? 0xFF208E65 : 0xFF34D399; }

    private int cAccent() {
        int raw = (state != null && state.hasSession) ? state.dominantColor : cCyan();
        if (nightDim) {
            int r = (int) (Color.red(raw) * 0.65f);
            int g = (int) (Color.green(raw) * 0.65f);
            int b = (int) (Color.blue(raw) * 0.65f);
            return Color.rgb(r, g, b);
        }
        return raw;
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        int accent = cAccent();
        int accentTint = Color.argb(nightDim ? 36 : 58, Color.red(accent), Color.green(accent), Color.blue(accent));

        // Base background
        c.drawColor(cBg());

        // Dynamic radial ambient glow behind album art
        RadialGradient glow = new RadialGradient(
                w * 0.23f, h * 0.56f, w * 0.52f,
                accentTint, 0x0005070B, Shader.TileMode.CLAMP);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(glow);
        c.drawRect(0, 0, w, h, paint);
        paint.setShader(null);

        // Top bar (52px)
        float topH = 52f;
        paint.setColor(nightDim ? 0xCC06090D : 0xD8080C12);
        c.drawRect(0, 0, w, topH, paint);

        LinearGradient barGrad = new LinearGradient(0, topH, w, topH,
                new int[]{accent, cCopper(), 0x00000000}, null, Shader.TileMode.CLAMP);
        paint.setShader(barGrad);
        c.drawRect(0, topH - 2f, w, topH, paint);
        paint.setShader(null);

        drawTopBar(c, w, topH, accent);

        // Layout columns
        float bodyTop = topH + 16f;
        float artSize = Math.min(276f, h - bodyTop - 68f);
        if (artSize < 180f) artSize = 180f;
        float artX = 28f;
        float artY = bodyTop + ((h - bodyTop) - artSize) * 0.5f - 10f;
        rcArt.set(artX, artY, artX + artSize, artY + artSize);

        drawAlbumArt(c, rcArt, accent);

        // Right column: Metadata + Seek bar + Transport buttons
        float rx = artX + artSize + 30f;
        float rw = w - rx - 28f;
        drawRightColumn(c, rx, bodyTop + 18f, rw, h - bodyTop - 24f, accent);
    }

    private void drawTopBar(Canvas c, float w, float topH, int accent) {
        // Status dot
        int dotCol = demoMode ? cCopper() : (connected ? cJade() : 0xFFF87171);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(dotCol);
        c.drawCircle(24f, topH * 0.5f, 5.5f, paint);

        // Source / app name
        String srcLabel;
        if (demoMode) {
            srcLabel = "NOW PLAYING · DEMO";
        } else if (!connected) {
            srcLabel = I18n.t("NOW PLAYING · SIN PUENTE BT", "NOW PLAYING · NO BT BRIDGE");
        } else if (state != null && state.hasSession && state.appName.length() > 0) {
            srcLabel = state.appName.toUpperCase(Locale.US);
        } else {
            srcLabel = "OPENIT5 NOW PLAYING";
        }
        paint.setColor(cText());
        paint.setTextSize(15f);
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.LEFT);
        c.drawText(ellipsize(srcLabel, 260f, paint), 40f, topH * 0.5f + 5.5f, paint);

        // Right-side pills laid out right-to-left
        float curR = w - 16f;
        float pillH = 34f;
        float pillY = (topH - pillH) * 0.5f;

        // VOL+
        rcVolUp.set(curR - 54f, pillY, curR, pillY + pillH);
        drawPill(c, rcVolUp, "VOL+", pressedId == BTN_VOLUP, cCyan(), cPanel());
        curR = rcVolUp.left - 8f;

        // Volume readout
        if (state != null && (connected || demoMode)) {
            String volTxt = state.volume + "/" + state.maxVolume;
            paint.setColor(cMuted());
            paint.setTextSize(12f);
            paint.setTypeface(Typeface.MONOSPACE);
            paint.setTextAlign(Paint.Align.CENTER);
            float vw = paint.measureText(volTxt) + 12f;
            c.drawText(volTxt, curR - vw * 0.5f, topH * 0.5f + 4.5f, paint);
            curR -= vw + 4f;
        }

        // VOL-
        rcVolDn.set(curR - 54f, pillY, curR, pillY + pillH);
        drawPill(c, rcVolDn, "VOL-", pressedId == BTN_VOLDN, cCyan(), cPanel());
        curR = rcVolDn.left - 10f;

        // SRC cycle pill (only when multiple sessions)
        if (!demoMode && state != null && state.sessionCount > 1) {
            rcSrc.set(curR - 64f, pillY, curR, pillY + pillH);
            drawPill(c, rcSrc, "SRC " + (state.sessionIndex + 1) + "/" + state.sessionCount,
                    pressedId == BTN_SRC, accent, cPanel());
            curR = rcSrc.left - 10f;
        } else {
            rcSrc.setEmpty();
        }

        // DEMO toggle (shown when offline or already in demo)
        if (!connected || demoMode) {
            rcDemo.set(curR - 64f, pillY, curR, pillY + pillH);
            drawPill(c, rcDemo, demoMode ? "LIVE" : "DEMO",
                    pressedId == BTN_DEMO || demoMode, cCopper(), demoMode ? 0xFF3A2212 : cPanel());
            curR = rcDemo.left - 10f;
        } else {
            rcDemo.setEmpty();
        }

        // Speed pill (if CAN speed active)
        if (hasSpeed) {
            String sp = Math.round(speedKmh) + " km/h";
            paint.setTextSize(12f);
            paint.setTypeface(Typeface.MONOSPACE);
            float sw = paint.measureText(sp) + 20f;
            tmpRect.set(curR - sw, pillY, curR, pillY + pillH);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF0B111A);
            c.drawRoundRect(tmpRect, 8f, 8f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.2f);
            paint.setColor(cLine());
            c.drawRoundRect(tmpRect, 8f, 8f, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(cCyan());
            paint.setTextAlign(Paint.Align.CENTER);
            c.drawText(sp, tmpRect.centerX(), tmpRect.centerY() + 4.5f, paint);
        }
    }

    private void drawAlbumArt(Canvas c, RectF r, int accent) {
        // Card frame
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cPanel());
        c.drawRoundRect(r, 18f, 18f, paint);

        if (artBitmap != null && !artBitmap.isRecycled()) {
            c.save();
            path.reset();
            path.addRoundRect(r, 16f, 16f, Path.Direction.CW);
            c.clipPath(path);
            srcRect.set(0, 0, artBitmap.getWidth(), artBitmap.getHeight());
            paint.setFilterBitmap(true);
            c.drawBitmap(artBitmap, srcRect, r, paint);
            paint.setFilterBitmap(false);
            c.restore();
        } else {
            // Stylized geometric vinyl / waveform emblem
            float cx = r.centerX();
            float cy = r.centerY();
            float maxRad = r.width() * 0.36f;

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.8f);
            paint.setColor(Color.argb(65, Color.red(accent), Color.green(accent), Color.blue(accent)));
            c.drawCircle(cx, cy, maxRad, paint);
            c.drawCircle(cx, cy, maxRad * 0.72f, paint);
            c.drawCircle(cx, cy, maxRad * 0.44f, paint);

            // Animated-feel equalizer bars
            paint.setStyle(Paint.Style.FILL);
            float[] heights = {0.22f, 0.46f, 0.74f, 0.56f, 0.88f, 0.48f, 0.30f};
            float bw = 9f;
            float gap = 8f;
            float totalW = heights.length * bw + (heights.length - 1) * gap;
            float sx = cx - totalW * 0.5f;
            boolean isPlaying = state != null && state.playing;
            long phase = System.currentTimeMillis() / 180L;
            for (int i = 0; i < heights.length; i++) {
                float factor = heights[i];
                if (isPlaying) {
                    factor *= (0.72f + 0.28f * (float) Math.abs(Math.sin((phase + i * 1.3f))));
                }
                float bh = r.height() * 0.42f * factor;
                tmpRect.set(sx + i * (bw + gap), cy - bh * 0.5f, sx + i * (bw + gap) + bw, cy + bh * 0.5f);
                paint.setColor(i % 2 == 0 ? accent : cCopper());
                c.drawRoundRect(tmpRect, 4f, 4f, paint);
            }
        }

        // Crisp 1.5px architectural border
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f);
        paint.setColor(Color.argb(120, Color.red(accent), Color.green(accent), Color.blue(accent)));
        c.drawRoundRect(r, 18f, 18f, paint);
    }

    private void drawRightColumn(Canvas c, float x, float y, float w, float h, int accent) {
        String title;
        String artist;
        String album;
        String hint = "";

        if (demoMode && state != null) {
            title = state.title;
            artist = state.artist;
            album = state.album;
        } else if (!connected) {
            title = I18n.t("Esperando OpenIT5 Companion", "Waiting for OpenIT5 Companion");
            artist = I18n.t("Inicia el puente Bluetooth MIP", "Start Bluetooth MIP bridge");
            album = "192.168.0.3:8088/api/media";
            hint = I18n.t("Pulsa DEMO arriba para probar la interfaz.", "Tap DEMO above to preview the UI.");
        } else if (state != null && !state.permissionGranted) {
            title = I18n.t("Activa acceso a notificaciones", "Enable notification access");
            artist = I18n.t("En OpenIT5 Companion en tu teléfono", "In OpenIT5 Companion on your phone");
            album = I18n.t("Botón: ACTIVAR MEDIA ACCESS", "Button: ACTIVAR MEDIA ACCESS");
            hint = I18n.t("Necesario para leer Spotify, YouTube Music y podcasts.",
                    "Required to read Spotify, YouTube Music & podcasts.");
        } else if (state == null || !state.hasSession) {
            title = I18n.t("Nada reproduciéndose", "Nothing playing");
            artist = I18n.t("Inicia música en tu teléfono", "Start music on your phone");
            album = I18n.t("Spotify · YouTube Music · Podcasts", "Spotify · YouTube Music · Podcasts");
        } else {
            title = state.title.length() > 0 ? state.title : I18n.t("Sin título", "Untitled");
            artist = state.artist.length() > 0 ? state.artist : state.appName;
            album = state.album;
        }

        // Track title (up to 2 lines)
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cText());
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        paint.setTextSize(30f);
        String[] titleLines = wrapTwoLines(title, w, paint);
        float ty = y + 36f;
        c.drawText(titleLines[0], x, ty, paint);
        if (titleLines[1].length() > 0) {
            ty += 38f;
            c.drawText(titleLines[1], x, ty, paint);
        }

        // Artist
        paint.setColor(accent);
        paint.setTextSize(21f);
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        float ay = ty + 34f;
        c.drawText(ellipsize(artist, w, paint), x, ay, paint);

        // Album / hint
        paint.setColor(cMuted());
        paint.setTextSize(15f);
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        float bly = ay + 26f;
        if (album.length() > 0) {
            c.drawText(ellipsize(album, w, paint), x, bly, paint);
        }
        if (hint.length() > 0) {
            paint.setColor(cCopper());
            paint.setTextSize(13f);
            c.drawText(ellipsize(hint, w, paint), x, bly + 24f, paint);
        }

        // Progress bar area (placed comfortably above transport buttons)
        float barY = y + h - 154f;
        float barH = 10f;
        rcBar.set(x, barY - 18f, x + w, barY + barH + 18f);

        long dur = (state != null) ? state.durationMs : 0L;
        long pos = (state != null) ? state.getLivePositionMs() : 0L;
        float frac = (dur > 0L) ? Math.max(0f, Math.min(1f, (float) pos / dur)) : 0f;
        if (scrubbing) frac = scrubFraction;

        // Track background
        tmpRect.set(x, barY, x + w, barY + barH);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cPanel());
        c.drawRoundRect(tmpRect, 5f, 5f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1f);
        paint.setColor(cLine());
        c.drawRoundRect(tmpRect, 5f, 5f, paint);

        // Active fill
        paint.setStyle(Paint.Style.FILL);
        float fillW = Math.max(0f, w * frac);
        if (fillW > 2f) {
            tmpRect.set(x, barY, x + fillW, barY + barH);
            paint.setColor(accent);
            c.drawRoundRect(tmpRect, 5f, 5f, paint);
        }
        // Thumb knob
        if (dur > 0L) {
            float tx = x + fillW;
            paint.setColor(cText());
            c.drawCircle(tx, barY + barH * 0.5f, scrubbing ? 11f : 8f, paint);
            paint.setColor(accent);
            c.drawCircle(tx, barY + barH * 0.5f, scrubbing ? 5f : 3.5f, paint);
        }

        // Time stamps
        paint.setTypeface(Typeface.MONOSPACE);
        paint.setTextSize(13f);
        paint.setColor(cMuted());
        paint.setTextAlign(Paint.Align.LEFT);
        long shownPos = scrubbing && dur > 0L ? (long) (scrubFraction * dur) : pos;
        c.drawText(MediaState.formatTime(shownPos), x, barY + 30f, paint);
        paint.setTextAlign(Paint.Align.RIGHT);
        c.drawText(dur > 0L ? MediaState.formatTime(dur) : "--:--", x + w, barY + 30f, paint);

        // Transport controls row: -15s | PREV | PLAY/PAUSE (big circle) | NEXT | +15s
        float ctrlCy = y + h - 54f;
        float btnPlayR = 42f;
        float btnSideR = 32f;
        float btnSkipW = 68f;
        float btnSkipH = 54f;

        float center = x + w * 0.5f;
        rcPlay.set(center - btnPlayR, ctrlCy - btnPlayR, center + btnPlayR, ctrlCy + btnPlayR);
        rcPrev.set(center - btnPlayR - 20f - btnSideR * 2f, ctrlCy - btnSideR,
                center - btnPlayR - 20f, ctrlCy + btnSideR);
        rcNext.set(center + btnPlayR + 20f, ctrlCy - btnSideR,
                center + btnPlayR + 20f + btnSideR * 2f, ctrlCy + btnSideR);
        rcRew.set(rcPrev.left - 14f - btnSkipW, ctrlCy - btnSkipH * 0.5f,
                rcPrev.left - 14f, ctrlCy + btnSkipH * 0.5f);
        rcFwd.set(rcNext.right + 14f, ctrlCy - btnSkipH * 0.5f,
                rcNext.right + 14f + btnSkipW, ctrlCy + btnSkipH * 0.5f);

        // -15s / +15s buttons
        drawRectBtn(c, rcRew, "-15s", pressedId == BTN_REW, cMuted(), cPanel());
        drawRectBtn(c, rcFwd, "+15s", pressedId == BTN_FWD, cMuted(), cPanel());

        // PREV circle
        drawCircleBtn(c, rcPrev, pressedId == BTN_PREV, cLine(), cPanel());
        drawPrevIcon(c, rcPrev.centerX(), rcPrev.centerY(), 11f, cText());

        // NEXT circle
        drawCircleBtn(c, rcNext, pressedId == BTN_NEXT, cLine(), cPanel());
        drawNextIcon(c, rcNext.centerX(), rcNext.centerY(), 11f, cText());

        // PLAY / PAUSE hero circle
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(pressedId == BTN_PLAY ? cCopper() : accent);
        c.drawCircle(rcPlay.centerX(), rcPlay.centerY(), btnPlayR, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2f);
        paint.setColor(0x55FFFFFF);
        c.drawCircle(rcPlay.centerX(), rcPlay.centerY(), btnPlayR - 2f, paint);

        boolean playing = state != null && state.playing;
        if (playing) {
            drawPauseIcon(c, rcPlay.centerX(), rcPlay.centerY(), 14f, 0xFF05070B);
        } else {
            drawPlayIcon(c, rcPlay.centerX() + 3f, rcPlay.centerY(), 15f, 0xFF05070B);
        }
    }

    private void drawPill(Canvas c, RectF r, String label, boolean active, int borderCol, int bgCol) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(active ? Color.argb(90, Color.red(borderCol), Color.green(borderCol), Color.blue(borderCol)) : bgCol);
        c.drawRoundRect(r, 9f, 9f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.2f);
        paint.setColor(borderCol);
        c.drawRoundRect(r, 9f, 9f, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cText());
        paint.setTextSize(11.5f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        c.drawText(label, r.centerX(), r.centerY() + 4f, paint);
    }

    private void drawRectBtn(Canvas c, RectF r, String label, boolean pressed, int strokeCol, int bgCol) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(pressed ? 0xFF1E2D40 : bgCol);
        c.drawRoundRect(r, 12f, 12f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.3f);
        paint.setColor(pressed ? cCyan() : strokeCol);
        c.drawRoundRect(r, 12f, 12f, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cText());
        paint.setTextSize(14f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        c.drawText(label, r.centerX(), r.centerY() + 5f, paint);
    }

    private void drawCircleBtn(Canvas c, RectF r, boolean pressed, int strokeCol, int bgCol) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(pressed ? 0xFF1E2D40 : bgCol);
        c.drawCircle(r.centerX(), r.centerY(), r.width() * 0.5f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f);
        paint.setColor(pressed ? cCyan() : strokeCol);
        c.drawCircle(r.centerX(), r.centerY(), r.width() * 0.5f, paint);
    }

    private void drawPlayIcon(Canvas c, float cx, float cy, float sz, int col) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(col);
        path.reset();
        path.moveTo(cx - sz * 0.72f, cy - sz);
        path.lineTo(cx + sz * 0.95f, cy);
        path.lineTo(cx - sz * 0.72f, cy + sz);
        path.close();
        c.drawPath(path, paint);
    }

    private void drawPauseIcon(Canvas c, float cx, float cy, float sz, int col) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(col);
        float bw = sz * 0.45f;
        float gap = sz * 0.34f;
        c.drawRect(cx - gap * 0.5f - bw, cy - sz, cx - gap * 0.5f, cy + sz, paint);
        c.drawRect(cx + gap * 0.5f, cy - sz, cx + gap * 0.5f + bw, cy + sz, paint);
    }

    private void drawNextIcon(Canvas c, float cx, float cy, float sz, int col) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(col);
        path.reset();
        path.moveTo(cx - sz * 0.85f, cy - sz);
        path.lineTo(cx + sz * 0.45f, cy);
        path.lineTo(cx - sz * 0.85f, cy + sz);
        path.close();
        c.drawPath(path, paint);
        c.drawRect(cx + sz * 0.55f, cy - sz, cx + sz * 0.92f, cy + sz, paint);
    }

    private void drawPrevIcon(Canvas c, float cx, float cy, float sz, int col) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(col);
        path.reset();
        path.moveTo(cx + sz * 0.85f, cy - sz);
        path.lineTo(cx - sz * 0.45f, cy);
        path.lineTo(cx + sz * 0.85f, cy + sz);
        path.close();
        c.drawPath(path, paint);
        c.drawRect(cx - sz * 0.92f, cy - sz, cx - sz * 0.55f, cy + sz, paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        int act = event.getAction();

        if (act == MotionEvent.ACTION_DOWN) {
            if (state != null && state.durationMs > 0L && rcBar.contains(x, y)) {
                scrubbing = true;
                scrubFraction = Math.max(0f, Math.min(1f, (x - rcBar.left) / Math.max(1f, rcBar.width())));
                invalidate();
                return true;
            }
            pressedId = hitTest(x, y);
            if (pressedId != 0) {
                invalidate();
                return true;
            }
        } else if (act == MotionEvent.ACTION_MOVE) {
            if (scrubbing) {
                scrubFraction = Math.max(0f, Math.min(1f, (x - rcBar.left) / Math.max(1f, rcBar.width())));
                invalidate();
                return true;
            }
        } else if (act == MotionEvent.ACTION_UP) {
            if (scrubbing) {
                scrubbing = false;
                if (actions != null && state != null && state.durationMs > 0L) {
                    actions.onSeekTo((long) (scrubFraction * state.durationMs));
                }
                invalidate();
                return true;
            }
            int upId = hitTest(x, y);
            int p = pressedId;
            pressedId = 0;
            invalidate();
            if (p != 0 && p == upId && actions != null) {
                dispatchBtn(p);
                return true;
            }
        } else if (act == MotionEvent.ACTION_CANCEL) {
            scrubbing = false;
            pressedId = 0;
            invalidate();
        }
        return super.onTouchEvent(event);
    }

    private int hitTest(float x, float y) {
        if (rcPlay.contains(x, y))  return BTN_PLAY;
        if (rcPrev.contains(x, y))  return BTN_PREV;
        if (rcNext.contains(x, y))  return BTN_NEXT;
        if (rcRew.contains(x, y))   return BTN_REW;
        if (rcFwd.contains(x, y))   return BTN_FWD;
        if (rcVolDn.contains(x, y)) return BTN_VOLDN;
        if (rcVolUp.contains(x, y)) return BTN_VOLUP;
        if (!rcSrc.isEmpty() && rcSrc.contains(x, y))   return BTN_SRC;
        if (!rcDemo.isEmpty() && rcDemo.contains(x, y)) return BTN_DEMO;
        return 0;
    }

    private void dispatchBtn(int id) {
        switch (id) {
            case BTN_PLAY:  actions.onPlayPause(); break;
            case BTN_PREV:  actions.onPrev(); break;
            case BTN_NEXT:  actions.onNext(); break;
            case BTN_REW:   actions.onSeekRelative(-15000L); break;
            case BTN_FWD:   actions.onSeekRelative(15000L); break;
            case BTN_VOLDN: actions.onVolumeDown(); break;
            case BTN_VOLUP: actions.onVolumeUp(); break;
            case BTN_SRC:   actions.onNextSource(); break;
            case BTN_DEMO:  actions.onToggleDemo(); break;
        }
    }

    private static String ellipsize(String text, float maxW, Paint p) {
        if (text == null) return "";
        if (p.measureText(text) <= maxW) return text;
        int n = p.breakText(text, true, Math.max(10f, maxW - p.measureText("...")), null);
        if (n <= 0) return "";
        return text.substring(0, n).trim() + "...";
    }

    private static String[] wrapTwoLines(String text, float maxW, Paint p) {
        if (text == null) return new String[]{"", ""};
        if (p.measureText(text) <= maxW) return new String[]{text, ""};
        int n = p.breakText(text, true, maxW, null);
        if (n <= 0) return new String[]{"", ""};
        int sp = text.lastIndexOf(' ', n);
        int cut = (sp > n / 2) ? sp : n;
        String line1 = text.substring(0, cut).trim();
        String rest = text.substring(cut).trim();
        String line2 = ellipsize(rest, maxW, p);
        return new String[]{line1, line2};
    }
}
