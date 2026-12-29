package org.openit5.weather;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 800x480 landscape Canvas UI in OpenIT5 "Timeless Japanese Futurism" style.
 * Supports automatic night dimming driven by CAN TYPE_ILLUMI (27).
 */
public final class WeatherView extends View {

    public static final int TAB_TODAY = 0;
    public static final int TAB_DAYS = 1;
    public static final int TAB_ROUTE = 2;

    public interface Actions {
        void onRefreshPressed();
        void onToggleUnitsPressed();
    }

    private final Actions actions;
    private int activeTab = TAB_TODAY;

    private WeatherData data;
    private boolean loading = false;
    private boolean offline = false;
    private String statusMessage = "";
    private boolean imperial = false;
    private boolean nightDim = false;

    private boolean hasGps = false;
    private double lat = WeatherCache.DEFAULT_LAT;
    private double lon = WeatherCache.DEFAULT_LON;
    private boolean hasBearing = false;
    private double bearingDeg = 0.0;
    private double speedKmh = 0.0;

    private final RectF[] tabRects = new RectF[]{new RectF(), new RectF(), new RectF()};
    private final RectF unitsRect = new RectF();
    private final RectF refreshRect = new RectF();
    private final RectF tmpRect = new RectF();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public WeatherView(Context context, Actions actions) {
        super(context);
        this.actions = actions;
        setFocusable(true);
        setClickable(true);
    }

    public void setWeatherData(WeatherData data, boolean offline, String statusMessage) {
        this.data = data;
        this.offline = offline;
        this.statusMessage = statusMessage != null ? statusMessage : "";
        invalidate();
    }

    public void setLoading(boolean loading) {
        this.loading = loading;
        invalidate();
    }

    public void setImperial(boolean imperial) {
        this.imperial = imperial;
        invalidate();
    }

    public void setNightDim(boolean nightDim) {
        if (this.nightDim != nightDim) {
            this.nightDim = nightDim;
            invalidate();
        }
    }

    public void setTelemetry(boolean hasGps, double lat, double lon,
                             boolean hasBearing, double bearingDeg, double speedKmh) {
        this.hasGps = hasGps;
        this.lat = lat;
        this.lon = lon;
        this.hasBearing = hasBearing;
        this.bearingDeg = bearingDeg;
        this.speedKmh = speedKmh;
        invalidate();
    }

    // --- Color palette with CAN night dimming ---
    private int cBg()        { return nightDim ? 0xFF06090C : 0xFF0B0F14; }
    private int cPanel()     { return nightDim ? 0xFF0B1016 : 0xFF121922; }
    private int cLine()      { return nightDim ? 0xFF1A2530 : 0xFF233240; }
    private int cCyan()      { return nightDim ? 0xFF0084AA : 0xFF00B8E6; }
    private int cCyanSoft()  { return nightDim ? 0x330084AA : 0x3300B8E6; }
    private int cAmber()     { return nightDim ? 0xFFB46028 : 0xFFE87E3A; }
    private int cAmberSoft() { return nightDim ? 0x30B46028 : 0x33E87E3A; }
    private int cText()      { return nightDim ? 0xFFB8C6D4 : 0xFFEDF4FA; }
    private int cMuted()     { return nightDim ? 0xFF637688 : 0xFF8AA0B5; }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float leftW = Math.round(w * 0.40f); // 320px at 800w
        float tabH = Math.round(h * 0.133f); // 64px at 480h (>= 60px touch target)
        float footerH = Math.round(h * 0.125f); // 60px at 480h

        // Background
        canvas.drawColor(cBg());

        // Left panel background subtle tint
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cPanel());
        canvas.drawRect(0, 0, leftW, h, paint);

        // Dividers (1px architectural lines)
        paint.setColor(cLine());
        paint.setStrokeWidth(1.5f);
        canvas.drawLine(leftW, 0, leftW, h, paint);
        canvas.drawLine(leftW, tabH, w, tabH, paint);
        canvas.drawLine(leftW, h - footerH, w, h - footerH, paint);

        // Layout interactive hit rects
        float rightW = w - leftW;
        float tabW = rightW / 3f;
        for (int i = 0; i < 3; i++) {
            tabRects[i].set(leftW + i * tabW, 0, leftW + (i + 1) * tabW, tabH);
        }
        float btnPad = 10f;
        float btnY1 = h - footerH + btnPad;
        float btnY2 = h - btnPad;
        unitsRect.set(leftW + 14f, btnY1, leftW + 134f, btnY2);
        refreshRect.set(w - 196f, btnY1, w - 14f, btnY2);

        drawLeftPanel(canvas, leftW, h);
        drawTabBar(canvas, tabH);

        float contentTop = tabH;
        float contentBottom = h - footerH;
        if (activeTab == TAB_TODAY) {
            drawTodayTab(canvas, leftW, contentTop, w, contentBottom);
        } else if (activeTab == TAB_DAYS) {
            drawDaysTab(canvas, leftW, contentTop, w, contentBottom);
        } else {
            drawRouteTab(canvas, leftW, contentTop, w, contentBottom);
        }

        drawFooter(canvas, leftW, h - footerH, w, h);
    }

    private void drawLeftPanel(Canvas canvas, float w, float h) {
        // Brand eyebrow
        paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setColor(cCyan());
        paint.setTextSize(15f);
        canvas.drawText("OPENIT5 WEATHER", 22f, 30f, paint);

        // Small status dot (right top of left panel)
        paint.setColor(loading ? cAmber() : (offline ? cAmber() : cCyan()));
        canvas.drawCircle(w - 22f, 24f, 5f, paint);

        WeatherData.Current cur = (data != null && data.ok) ? data.current : null;
        int code = cur != null ? cur.code : 3;
        boolean isDay = cur == null || cur.isDay;

        // Large weather icon
        tmpRect.set(w * 0.5f - 68f, 44f, w * 0.5f + 68f, 180f);
        WeatherIcons.draw(canvas, tmpRect, code, isDay, nightDim);

        // Huge temperature
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        paint.setColor(cText());
        paint.setTextSize(88f);
        String tempUnit = (data != null ? data.isImperial() : imperial) ? "°F" : "°C";
        String tempStr = cur != null ? String.format(Locale.US, "%.0f°", cur.temp) : "--°";
        canvas.drawText(tempStr, w * 0.5f, 272f, paint);

        // Description
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        paint.setTextSize(22f);
        paint.setColor(cCyan());
        String desc = cur != null ? WeatherCodes.label(cur.code)
                : I18n.t("Sin datos aún", "No data yet");
        canvas.drawText(trimToWidth(desc, w - 28f), w * 0.5f, 308f, paint);

        // Feels like
        paint.setTextSize(16f);
        paint.setColor(cMuted());
        if (cur != null) {
            String feels = I18n.t("Sensación ", "Feels like ")
                    + String.format(Locale.US, "%.0f%s  ·  HR %d%%", cur.feels, tempUnit, cur.humidity);
            canvas.drawText(feels, w * 0.5f, 338f, paint);
        } else {
            canvas.drawText(I18n.t("Conecta OpenIT5 Companion", "Connect OpenIT5 Companion"), w * 0.5f, 338f, paint);
        }

        // Thin horizontal divider
        paint.setColor(cLine());
        paint.setStrokeWidth(1f);
        canvas.drawLine(24f, 366f, w - 24f, 366f, paint);

        // Coordinates / GPS status
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(15f);
        paint.setColor(hasGps ? cText() : cAmber());
        String locLine = String.format(Locale.US, "%.3f, %.3f", lat, lon);
        if (!hasGps) {
            locLine += I18n.t("  (sin GPS)", "  (no GPS)");
        }
        canvas.drawText(locLine, w * 0.5f, 398f, paint);

        // Update age / offline badge
        paint.setTextSize(14f);
        String ageText;
        if (loading) {
            paint.setColor(cCyan());
            ageText = I18n.t("Actualizando desde Companion...", "Updating from Companion...");
        } else if (data != null && data.ok) {
            long mins = Math.max(0L, (System.currentTimeMillis() - data.timestampMs) / 60000L);
            if (offline || data.stale) {
                paint.setColor(cAmber());
                ageText = I18n.t("SIN CONEXIÓN · caché (" + mins + " min)", "OFFLINE · cached (" + mins + " min)");
            } else {
                paint.setColor(cMuted());
                ageText = I18n.t("Actualizado hace " + mins + " min", "Updated " + mins + " min ago");
            }
        } else {
            paint.setColor(cAmber());
            ageText = statusMessage.length() > 0 ? trimToWidth(statusMessage, w - 28f)
                    : I18n.t("SIN CONEXIÓN", "OFFLINE");
        }
        canvas.drawText(trimToWidth(ageText, w - 24f), w * 0.5f, 426f, paint);

        // Subtle bottom accent bar
        paint.setColor(cCyan());
        canvas.drawRect(0, h - 3f, w, h, paint);
    }

    private void drawTabBar(Canvas canvas, float tabH) {
        String[] labels = new String[]{
                I18n.t("HOY", "TODAY"),
                I18n.t("5 DÍAS", "5 DAYS"),
                I18n.t("RUTA", "ROUTE")
        };
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        paint.setTextSize(18f);
        paint.setTextAlign(Paint.Align.CENTER);

        for (int i = 0; i < 3; i++) {
            RectF r = tabRects[i];
            boolean sel = (i == activeTab);
            if (sel) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(cCyanSoft());
                canvas.drawRect(r, paint);
                paint.setColor(cCyan());
                canvas.drawRect(r.left, r.bottom - 3f, r.right, r.bottom, paint);
            }
            if (i > 0) {
                paint.setColor(cLine());
                canvas.drawLine(r.left, 12f, r.left, tabH - 12f, paint);
            }
            paint.setColor(sel ? cCyan() : cMuted());
            canvas.drawText(labels[i], r.centerX(), r.centerY() + 6f, paint);
        }
    }

    private void drawTodayTab(Canvas canvas, float left, float top, float right, float bottom) {
        float w = right - left;
        if (data == null || !data.ok || data.current == null) {
            drawEmptyMessage(canvas, left, top, right, bottom);
            return;
        }

        boolean imp = data.isImperial();
        String windUnit = imp ? "mph" : "km/h";

        // 1) 8-hour strip
        float stripTop = top + 12f;
        float stripH = 148f;
        int count = Math.min(8, data.hourly.size());
        if (count > 0) {
            float cellW = (w - 24f) / count;
            for (int i = 0; i < count; i++) {
                WeatherData.Hourly h = data.hourly.get(i);
                float cx = left + 12f + i * cellW + cellW * 0.5f;

                // Hour label
                paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
                paint.setTextSize(13f);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setColor(cMuted());
                String hr = h.hour != null && h.hour.length() >= 2 ? h.hour.substring(0, 2) + "h" : "--";
                canvas.drawText(hr, cx, stripTop + 16f, paint);

                // Icon
                tmpRect.set(cx - 18f, stripTop + 22f, cx + 18f, stripTop + 58f);
                WeatherIcons.draw(canvas, tmpRect, h.code, true, nightDim);

                // Temp
                paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
                paint.setTextSize(16f);
                paint.setColor(cText());
                canvas.drawText(String.format(Locale.US, "%.0f°", h.temp), cx, stripTop + 78f, paint);

                // Rain probability bar
                float barMaxH = 38f;
                float barW = 14f;
                float barBottom = stripTop + 126f;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(cLine());
                canvas.drawRect(cx - barW / 2f, barBottom - barMaxH, cx + barW / 2f, barBottom, paint);
                int popClamped = Math.max(0, Math.min(100, h.pop));
                if (popClamped > 0) {
                    float bh = Math.max(3f, barMaxH * (popClamped / 100f));
                    paint.setColor(cCyan());
                    canvas.drawRect(cx - barW / 2f, barBottom - bh, cx + barW / 2f, barBottom, paint);
                }

                // Pop%
                paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
                paint.setTextSize(11f);
                paint.setColor(popClamped >= 40 ? cCyan() : cMuted());
                canvas.drawText(popClamped + "%", cx, stripTop + 142f, paint);
            }
        }

        // Divider
        float metricTop = stripTop + stripH + 8f;
        paint.setColor(cLine());
        canvas.drawLine(left + 16f, metricTop, right - 16f, metricTop, paint);

        // 2) Metric row (wind/gust, visibility, UV, sunset)
        float metricBottom = metricTop + 74f;
        float mw = (w - 24f) / 4f;
        WeatherData.Current c = data.current;
        WeatherData.Daily today = data.daily.size() > 0 ? data.daily.get(0) : null;

        String visStr;
        if (c.visibilityM >= 0) {
            if (imp) {
                visStr = String.format(Locale.US, "%.1f mi", c.visibilityM / 1609.344);
            } else {
                visStr = String.format(Locale.US, "%.1f km", c.visibilityM / 1000.0);
            }
        } else {
            visStr = "--";
        }
        String uvStr = today != null ? String.format(Locale.US, "%.0f", today.uv) : "--";
        String sunStr = (today != null && today.sunset.length() > 0) ? today.sunset : "--:--";
        String windStr = String.format(Locale.US, "%.0f/%.0f %s", c.wind, c.gust, windUnit);

        drawMetricCell(canvas, left + 12f, metricTop + 10f, mw,
                I18n.t("VIENTO / RÁF.", "WIND / GUST"), windStr);
        drawMetricCell(canvas, left + 12f + mw, metricTop + 10f, mw,
                I18n.t("VISIBILIDAD", "VISIBILITY"), visStr);
        drawMetricCell(canvas, left + 12f + mw * 2, metricTop + 10f, mw,
                I18n.t("ÍNDICE UV", "UV INDEX"), uvStr);
        drawMetricCell(canvas, left + 12f + mw * 3, metricTop + 10f, mw,
                I18n.t("ATARDECER", "SUNSET"), sunStr);

        // Divider before alerts
        paint.setColor(cLine());
        canvas.drawLine(left + 16f, metricBottom, right - 16f, metricBottom, paint);

        // 3) Driving alerts (up to 3)
        List<String> alerts = DriveAdvisor.buildAlerts(data);
        float alertY = metricBottom + 14f;
        float rowH = 30f;
        paint.setTextAlign(Paint.Align.LEFT);
        if (alerts.isEmpty()) {
            tmpRect.set(left + 16f, alertY + 8f, right - 16f, alertY + 46f);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(cCyanSoft());
            canvas.drawRoundRect(tmpRect, 6f, 6f, paint);
            paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
            paint.setTextSize(15f);
            paint.setColor(cCyan());
            canvas.drawText(
                    I18n.t("✓ Condiciones favorables para conducir", "✓ Favorable driving conditions"),
                    left + 28f, alertY + 32f, paint);
        } else {
            for (int i = 0; i < alerts.size() && (alertY + (i + 1) * rowH) <= bottom - 4f; i++) {
                float y = alertY + i * rowH;
                tmpRect.set(left + 16f, y, right - 16f, y + rowH - 5f);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(cAmberSoft());
                canvas.drawRoundRect(tmpRect, 4f, 4f, paint);
                paint.setColor(cAmber());
                canvas.drawRect(left + 16f, y, left + 20f, y + rowH - 5f, paint);
                paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
                paint.setTextSize(13.5f);
                canvas.drawText(trimToWidth(alerts.get(i), w - 50f), left + 28f, y + 17f, paint);
            }
        }
    }

    private void drawMetricCell(Canvas canvas, float x, float y, float w, String label, String value) {
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        paint.setTextSize(12f);
        paint.setColor(cMuted());
        canvas.drawText(label, x + w * 0.5f, y + 16f, paint);

        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        paint.setTextSize(16f);
        paint.setColor(cText());
        canvas.drawText(trimToWidth(value, w - 6f), x + w * 0.5f, y + 44f, paint);
    }

    private void drawDaysTab(Canvas canvas, float left, float top, float right, float bottom) {
        if (data == null || !data.ok || data.daily.isEmpty()) {
            drawEmptyMessage(canvas, left, top, right, bottom);
            return;
        }
        int n = Math.min(5, data.daily.size());
        float pad = 12f;
        float gap = 8f;
        float cardW = (right - left - pad * 2f - gap * (n - 1)) / n;
        float cardTop = top + 20f;
        float cardBottom = bottom - 20f;
        String tempUnit = data.isImperial() ? "°" : "°";

        for (int i = 0; i < n; i++) {
            WeatherData.Daily d = data.daily.get(i);
            float x1 = left + pad + i * (cardW + gap);
            float x2 = x1 + cardW;
            float cx = (x1 + x2) * 0.5f;

            tmpRect.set(x1, cardTop, x2, cardBottom);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(cPanel());
            canvas.drawRoundRect(tmpRect, 8f, 8f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1f);
            paint.setColor(i == 0 ? cCyan() : cLine());
            canvas.drawRoundRect(tmpRect, 8f, 8f, paint);

            // Day name
            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            paint.setTextSize(16f);
            paint.setColor(i == 0 ? cCyan() : cText());
            canvas.drawText(formatDayLabel(d.date, i), cx, cardTop + 34f, paint);

            // Short condition
            paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
            paint.setTextSize(12f);
            paint.setColor(cMuted());
            canvas.drawText(trimToWidth(WeatherCodes.shortLabel(d.code), cardW - 8f), cx, cardTop + 56f, paint);

            // Icon
            tmpRect.set(cx - 28f, cardTop + 74f, cx + 28f, cardTop + 130f);
            WeatherIcons.draw(canvas, tmpRect, d.code, true, nightDim);

            // Max / Min
            paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            paint.setTextSize(26f);
            paint.setColor(cText());
            canvas.drawText(String.format(Locale.US, "%.0f%s", d.max, tempUnit), cx, cardTop + 178f, paint);

            paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
            paint.setTextSize(19f);
            paint.setColor(cMuted());
            canvas.drawText(String.format(Locale.US, "%.0f%s", d.min, tempUnit), cx, cardTop + 210f, paint);

            // Rain probability
            paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            paint.setTextSize(15f);
            paint.setColor(d.pop >= 40 ? cCyan() : cMuted());
            canvas.drawText(d.pop + "% " + I18n.t("lluvia", "rain"), cx, cardTop + 252f, paint);

            // UV
            paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
            paint.setTextSize(13f);
            paint.setColor(d.uv >= 8.0 ? cAmber() : cMuted());
            canvas.drawText(String.format(Locale.US, "UV %.0f", d.uv), cx, cardTop + 280f, paint);
        }
    }

    private void drawRouteTab(Canvas canvas, float left, float top, float right, float bottom) {
        float w = right - left;
        float pad = 18f;

        // Top telemetry row: Speed + Heading
        float cardTop = top + 20f;
        float halfW = (w - pad * 3f) * 0.5f;

        // Speed card
        tmpRect.set(left + pad, cardTop, left + pad + halfW, cardTop + 96f);
        drawCardBg(canvas, tmpRect, cLine());
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        paint.setTextSize(13f);
        paint.setColor(cMuted());
        canvas.drawText(I18n.t("VELOCIDAD (CAN)", "SPEED (CAN)"), tmpRect.centerX(), tmpRect.top + 26f, paint);
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        paint.setTextSize(38f);
        paint.setColor(cCyan());
        String spdStr = imperial
                ? String.format(Locale.US, "%.0f mph", speedKmh * 0.621371)
                : String.format(Locale.US, "%.0f km/h", speedKmh);
        canvas.drawText(spdStr, tmpRect.centerX(), tmpRect.top + 74f, paint);

        // Heading card
        tmpRect.set(left + pad * 2f + halfW, cardTop, right - pad, cardTop + 96f);
        drawCardBg(canvas, tmpRect, cLine());
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        paint.setTextSize(13f);
        paint.setColor(cMuted());
        canvas.drawText(I18n.t("RUMBO (GPS)", "HEADING (GPS)"), tmpRect.centerX(), tmpRect.top + 26f, paint);
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        paint.setTextSize(36f);
        paint.setColor(hasBearing ? cText() : cMuted());
        String brngStr = hasBearing
                ? String.format(Locale.US, "%s  %.0f°", GeoAhead.cardinal(bearingDeg), bearingDeg)
                : "---";
        canvas.drawText(brngStr, tmpRect.centerX(), tmpRect.top + 74f, paint);

        // Ahead card (45 km)
        float aheadTop = cardTop + 118f;
        tmpRect.set(left + pad, aheadTop, right - pad, bottom - 22f);
        boolean movingWithBearing = hasGps && hasBearing && speedKmh >= 10.0;
        drawCardBg(canvas, tmpRect, movingWithBearing ? cCyan() : cLine());

        float ax = tmpRect.left + 20f;
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        paint.setTextSize(15f);
        paint.setColor(movingWithBearing ? cCyan() : cAmber());
        canvas.drawText(
                I18n.t("CLIMA EN 45 KM ADELANTE", "WEATHER 45 KM AHEAD"),
                ax, aheadTop + 34f, paint);

        if (movingWithBearing && data != null && data.ahead != null) {
            WeatherData.Ahead a = data.ahead;
            RectF iconBox = new RectF(ax, aheadTop + 54f, ax + 78f, aheadTop + 132f);
            WeatherIcons.draw(canvas, iconBox, a.code, true, nightDim);

            String summary = DriveAdvisor.aheadSummary(data, bearingDeg, 45.0);
            paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            paint.setTextSize(21f);
            paint.setColor(cText());
            canvas.drawText(trimToWidth(summary, tmpRect.width() - 122f), ax + 94f, aheadTop + 88f, paint);

            String windUnit = data.isImperial() ? "mph" : "km/h";
            String detail = String.format(Locale.US,
                    I18n.t("Precip.: %.1f mm  ·  Ráfagas: %.0f %s",
                            "Precip.: %.1f mm  ·  Gusts: %.0f %s"),
                    a.precip, a.gust, windUnit);
            paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
            paint.setTextSize(16f);
            paint.setColor(cMuted());
            canvas.drawText(trimToWidth(detail, tmpRect.width() - 122f), ax + 94f, aheadTop + 120f, paint);

            paint.setTextSize(14f);
            paint.setColor(cMuted());
            canvas.drawText(String.format(Locale.US,
                    I18n.t("Punto proyectado: %.3f, %.3f", "Projected point: %.3f, %.3f"),
                    a.lat, a.lon), ax, aheadTop + 162f, paint);
        } else if (movingWithBearing) {
            paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
            paint.setTextSize(18f);
            paint.setColor(cText());
            canvas.drawText(I18n.t("Pulsa REFRESCAR para consultar 45 km adelante.",
                    "Tap REFRESH to fetch conditions 45 km ahead."), ax, aheadTop + 92f, paint);
        } else {
            paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
            paint.setTextSize(18f);
            paint.setColor(cText());
            canvas.drawText(I18n.t("Necesita movimiento / GPS activo",
                    "Requires movement / active GPS"), ax, aheadTop + 86f, paint);
            paint.setTextSize(15f);
            paint.setColor(cMuted());
            canvas.drawText(I18n.t("Se activa automáticamente al circular ≥ 10 km/h con rumbo válido.",
                    "Activates automatically when driving ≥ 10 km/h with a valid bearing."),
                    ax, aheadTop + 118f, paint);
        }
    }

    private void drawCardBg(Canvas canvas, RectF rect, int borderColor) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cPanel());
        canvas.drawRoundRect(rect, 8f, 8f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.2f);
        paint.setColor(borderColor);
        canvas.drawRoundRect(rect, 8f, 8f, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private void drawEmptyMessage(Canvas canvas, float left, float top, float right, float bottom) {
        float cx = (left + right) * 0.5f;
        float cy = (top + bottom) * 0.5f;
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        paint.setTextSize(22f);
        paint.setColor(cText());
        canvas.drawText(
                I18n.t("Sin pronóstico disponible", "No forecast available"),
                cx, cy - 12f, paint);
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        paint.setTextSize(16f);
        paint.setColor(cMuted());
        canvas.drawText(
                I18n.t("Inicia OpenIT5 Companion y pulsa REFRESCAR.", "Start OpenIT5 Companion and tap REFRESH."),
                cx, cy + 20f, paint);
    }

    private void drawFooter(Canvas canvas, float left, float top, float right, float bottom) {
        // °C / °F toggle button
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cPanel());
        canvas.drawRoundRect(unitsRect, 6f, 6f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f);
        paint.setColor(cLine());
        canvas.drawRoundRect(unitsRect, 6f, 6f, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        paint.setTextSize(17f);
        paint.setColor(cText());
        canvas.drawText(imperial ? "°F · mph" : "°C · km/h",
                unitsRect.centerX(), unitsRect.centerY() + 6f, paint);

        // Middle subtle note
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        paint.setTextSize(13f);
        paint.setColor(cMuted());
        canvas.drawText(
                nightDim ? I18n.t("Modo noche", "Night mode") : I18n.t("Open-Meteo vía BT", "Open-Meteo via BT"),
                (unitsRect.right + refreshRect.left) * 0.5f, (top + bottom) * 0.5f + 5f, paint);

        // Refresh button
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(loading ? cLine() : cCyanSoft());
        canvas.drawRoundRect(refreshRect, 6f, 6f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f);
        paint.setColor(loading ? cMuted() : cCyan());
        canvas.drawRoundRect(refreshRect, 6f, 6f, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        paint.setTextSize(16f);
        paint.setColor(loading ? cMuted() : cCyan());
        canvas.drawText(
                loading ? I18n.t("CARGANDO...", "LOADING...") : I18n.t("↻ REFRESCAR", "↻ REFRESH"),
                refreshRect.centerX(), refreshRect.centerY() + 6f, paint);
    }

    private String formatDayLabel(String isoDate, int idx) {
        if (idx == 0) return I18n.t("HOY", "TODAY");
        try {
            SimpleDateFormat inFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Date d = inFmt.parse(isoDate);
            if (d != null) {
                Locale loc = I18n.isSpanish() ? new Locale("es", "MX") : Locale.US;
                SimpleDateFormat outFmt = new SimpleDateFormat("EEE", loc);
                return outFmt.format(d).toUpperCase(loc).replace(".", "");
            }
        } catch (Exception ignored) {}
        if (isoDate != null && isoDate.length() >= 10) return isoDate.substring(5, 10);
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, idx);
        return String.format(Locale.US, "%d/%d", cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1);
    }

    private String trimToWidth(String text, float maxPx) {
        if (text == null) return "";
        if (paint.measureText(text) <= maxPx) return text;
        int end = text.length();
        while (end > 3 && paint.measureText(text.substring(0, end) + "…") > maxPx) {
            end--;
        }
        return text.substring(0, Math.max(0, end)) + "…";
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() != MotionEvent.ACTION_DOWN) {
            return true;
        }
        float x = event.getX();
        float y = event.getY();

        for (int i = 0; i < 3; i++) {
            if (tabRects[i].contains(x, y)) {
                if (activeTab != i) {
                    activeTab = i;
                    invalidate();
                }
                return true;
            }
        }
        if (unitsRect.contains(x, y)) {
            if (actions != null) actions.onToggleUnitsPressed();
            return true;
        }
        if (refreshRect.contains(x, y)) {
            if (actions != null) actions.onRefreshPressed();
            return true;
        }
        return true;
    }
}
