package org.openit5.offroad;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import java.util.Locale;

/**
 * 800x480 WVGA landscape Canvas UI for OpenIT5 Off-Road & Towing.
 * Tabs: OVERLAND (Pitch/Roll + Steering + Compass), TOWING (Thermals + TPMS Delta + Load),
 * CHECK (Live CAN lights/doors/brake + 6-item persistent pre-trip checklist).
 */
public final class OffroadView extends View {

    public static final int TAB_OVERLAND = 0;
    public static final int TAB_TOWING   = 1;
    public static final int TAB_CHECK    = 2;

    public interface Actions {
        void onZeroCalibrate();
        void onResetPeaks();
        void onToggleUnits();
        void onToggleDemo();
        void onToggleChecklist(int idx);
        void onResetChecklist();
    }

    private final OffroadSensors s;
    private final Actions actions;
    private int activeTab = TAB_OVERLAND;

    private final RectF[] tabRects = new RectF[]{new RectF(), new RectF(), new RectF()};
    private final RectF[] checkRects = new RectF[6];
    private final RectF rcZero = new RectF();
    private final RectF rcUnits = new RectF();
    private final RectF rcDemo = new RectF();
    private final RectF rcResetPeaks = new RectF();
    private final RectF rcResetCheck = new RectF();
    private final RectF tmp = new RectF();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public OffroadView(Context ctx, OffroadSensors sensors, Actions actions) {
        super(ctx);
        this.s = sensors;
        this.actions = actions;
        for (int i = 0; i < checkRects.length; i++) checkRects[i] = new RectF();
        setFocusable(true);
        setClickable(true);
    }

    private boolean dim() { return s.nightDim; }
    private int cBg()     { return dim() ? 0xFF040609 : 0xFF06090F; }
    private int cPanel()  { return dim() ? 0xFF0A0F15 : 0xFF0F1621; }
    private int cLine()   { return dim() ? 0xFF192430 : 0xFF223244; }
    private int cCyan()   { return dim() ? 0xFF0084AA : 0xFF38D4FF; }
    private int cCopper() { return dim() ? 0xFFB05F26 : 0xFFE87E3A; }
    private int cJade()   { return dim() ? 0xFF208E65 : 0xFF34D399; }
    private int cRed()    { return dim() ? 0xFFB03434 : 0xFFF87171; }
    private int cText()   { return dim() ? 0xFFB8C7D6 : 0xFFF1F5F9; }
    private int cMuted()  { return dim() ? 0xFF607488 : 0xFF8AA0B5; }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        c.drawColor(cBg());

        float topH = 52f;
        drawTopBar(c, w, topH);

        float bodyY = topH + 10f;
        float bodyH = h - bodyY - 10f;

        if (activeTab == TAB_OVERLAND) {
            drawOverlandTab(c, 12f, bodyY, w - 24f, bodyH);
        } else if (activeTab == TAB_TOWING) {
            drawTowingTab(c, 12f, bodyY, w - 24f, bodyH);
        } else {
            drawCheckTab(c, 12f, bodyY, w - 24f, bodyH);
        }
    }

    private void drawTopBar(Canvas c, float w, float topH) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(dim() ? 0xFF06090D : 0xFF090E16);
        c.drawRect(0, 0, w, topH, paint);

        LinearGradient grad = new LinearGradient(0, topH, w, topH,
                new int[]{cCopper(), cCyan(), 0x00000000}, null, Shader.TileMode.CLAMP);
        paint.setShader(grad);
        c.drawRect(0, topH - 2f, w, topH, paint);
        paint.setShader(null);

        // Title
        paint.setColor(cText());
        paint.setTextSize(15f);
        paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.LEFT);
        c.drawText("OFF-ROAD", 14f, 32f, paint);

        // Tabs
        String[] labels = {
            "OVERLAND",
            I18n.t("REMOLQUE", "TOWING"),
            "CHECK"
        };
        float tabX = 112f;
        float tabW = 104f;
        for (int i = 0; i < 3; i++) {
            tabRects[i].set(tabX + i * (tabW + 6f), 8f, tabX + i * (tabW + 6f) + tabW, topH - 8f);
            boolean sel = (activeTab == i);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(sel ? (i == TAB_OVERLAND ? 0xFF3A2212 : 0xFF103242) : cPanel());
            c.drawRoundRect(tabRects[i], 8f, 8f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.2f);
            paint.setColor(sel ? (i == TAB_OVERLAND ? cCopper() : cCyan()) : cLine());
            c.drawRoundRect(tabRects[i], 8f, 8f, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(sel ? cText() : cMuted());
            paint.setTextSize(12f);
            paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            paint.setTextAlign(Paint.Align.CENTER);
            c.drawText(labels[i], tabRects[i].centerX(), tabRects[i].centerY() + 4.5f, paint);
        }

        // Right controls: ZERO | UNITS | DEMO
        float curR = w - 12f;
        rcDemo.set(curR - 64f, 9f, curR, topH - 9f);
        drawPill(c, rcDemo, s.demoMode ? "LIVE" : "DEMO", s.demoMode, cCopper());
        curR = rcDemo.left - 8f;

        rcUnits.set(curR - 72f, 9f, curR, topH - 9f);
        drawPill(c, rcUnits, s.imperial ? "MI/°F" : "KM/°C", false, cCyan());
        curR = rcUnits.left - 8f;

        rcZero.set(curR - 66f, 9f, curR, topH - 9f);
        drawPill(c, rcZero, "ZERO", false, cJade());
    }

    private void drawOverlandTab(Canvas c, float x, float y, float w, float h) {
        float colGap = 10f;
        float leftW = 266f;
        float rightW = 236f;
        float midW = w - leftW - rightW - colGap * 2f;

        // LEFT: Dual Pitch & Roll inclinometer horizons
        tmp.set(x, y, x + leftW, y + h);
        drawCard(c, tmp, cLine());
        float halfH = (h - 54f) * 0.5f;
        drawInclinometer(c, x + 12f, y + 10f, leftW - 24f, halfH,
                I18n.t("CABECEO (PITCH)", "PITCH"), s.pitchDeg, s.maxPitchDeg, true);
        drawInclinometer(c, x + 12f, y + 16f + halfH, leftW - 24f, halfH,
                I18n.t("ALABEO (ROLL)", "ROLL"), s.rollDeg, s.maxRollDeg, false);

        rcResetPeaks.set(x + 14f, y + h - 42f, x + leftW - 14f, y + h - 10f);
        drawPill(c, rcResetPeaks,
                I18n.t("RESET PICOS", "RESET PEAKS") + "  " + Math.round(s.maxPitchDeg) + "° / " + Math.round(s.maxRollDeg) + "°",
                false, cCopper());

        // CENTER: Bird's-eye SUV + turning front wheels + 4 TPMS corners
        float mx = x + leftW + colGap;
        tmp.set(mx, y, mx + midW, y + h);
        drawCard(c, tmp, cLine());
        drawChassisCard(c, mx, y, midW, h);

        // RIGHT: Rotating GPS Compass + Altitude + G-G Meter
        float rx = mx + midW + colGap;
        tmp.set(rx, y, rx + rightW, y + h);
        drawCard(c, tmp, cLine());
        drawCompassAndGCard(c, rx, y, rightW, h);
    }

    private void drawInclinometer(Canvas c, float x, float y, float w, float h,
                                  String label, float deg, float peakDeg, boolean isPitch) {
        float absDeg = Math.abs(deg);
        int accent = absDeg > 25f ? cRed() : (absDeg > 15f ? cCopper() : cJade());

        // Inner dark dial rect
        float dialSize = Math.min(h - 24f, 128f);
        float cx = x + dialSize * 0.5f + 6f;
        float cy = y + h * 0.5f + 6f;
        float r = dialSize * 0.48f;

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF070B12);
        c.drawCircle(cx, cy, r, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.6f);
        paint.setColor(cLine());
        c.drawCircle(cx, cy, r, paint);

        // Reference horizon crosshair
        paint.setColor(0x44FFFFFF);
        paint.setStrokeWidth(1f);
        c.drawLine(cx - r + 6f, cy, cx + r - 6f, cy, paint);
        c.drawLine(cx, cy - r + 6f, cx, cy + r - 6f, paint);

        // Tilted ground line + simple SUV vector silhouette
        c.save();
        c.rotate(clampDeg(deg, 45f), cx, cy);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.4f);
        paint.setColor(accent);
        c.drawLine(cx - r + 10f, cy + 8f, cx + r - 10f, cy + 8f, paint);

        // Stylized SUV outline
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xDDDCE6F0);
        if (isPitch) {
            // Side profile SUV
            tmp.set(cx - 26f, cy - 10f, cx + 26f, cy + 2f);
            c.drawRoundRect(tmp, 4f, 4f, paint);
            tmp.set(cx - 20f, cy - 22f, cx + 10f, cy - 8f);
            c.drawRoundRect(tmp, 5f, 5f, paint);
            c.drawCircle(cx - 15f, cy + 4f, 6.5f, paint);
            c.drawCircle(cx + 15f, cy + 4f, 6.5f, paint);
        } else {
            // Rear profile SUV
            tmp.set(cx - 20f, cy - 12f, cx + 20f, cy + 2f);
            c.drawRoundRect(tmp, 4f, 4f, paint);
            tmp.set(cx - 15f, cy - 24f, cx + 15f, cy - 10f);
            c.drawRoundRect(tmp, 4f, 4f, paint);
            c.drawRect(cx - 20f, cy - 1f, cx - 12f, cy + 8f, paint);
            c.drawRect(cx + 12f, cy - 1f, cx + 20f, cy + 8f, paint);
        }
        c.restore();

        // Numeric readout to right of dial
        float tx = cx + r + 14f;
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setColor(cMuted());
        paint.setTextSize(11f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        c.drawText(label, tx, cy - 26f, paint);

        paint.setColor(accent);
        paint.setTextSize(32f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        c.drawText(String.format(Locale.US, "%+.0f°", deg), tx, cy + 6f, paint);

        paint.setColor(cMuted());
        paint.setTextSize(11.5f);
        c.drawText(I18n.t("MAX ", "PK ") + String.format(Locale.US, "%.0f°", peakDeg), tx, cy + 26f, paint);
    }

    private void drawChassisCard(Canvas c, float x, float y, float w, float h) {
        float cx = x + w * 0.5f;
        float cy = y + h * 0.44f;

        // Header: Gear + Speed
        float dispSpeed = s.imperial ? (s.speedKmh * 0.621371f) : s.speedKmh;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cCyan());
        paint.setTextSize(28f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        c.drawText(s.formatGear() + "  ·  " + Math.round(dispSpeed) + (s.imperial ? " mph" : " km/h"),
                cx, y + 36f, paint);

        // SUV top-down body
        float bodyW = 78f;
        float bodyH = 166f;
        tmp.set(cx - bodyW * 0.5f, cy - bodyH * 0.5f, cx + bodyW * 0.5f, cy + bodyH * 0.5f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF152030);
        c.drawRoundRect(tmp, 20f, 20f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2f);
        paint.setColor(cCyan());
        c.drawRoundRect(tmp, 20f, 20f, paint);

        // Windshield & roof glass
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF0A121C);
        tmp.set(cx - 28f, cy - 42f, cx + 28f, cy - 12f);
        c.drawRoundRect(tmp, 8f, 8f, paint);
        tmp.set(cx - 26f, cy + 44f, cx + 26f, cy + 62f);
        c.drawRoundRect(tmp, 6f, 6f, paint);

        // Turning front wheels (CAN steeringDeg / 15 ratio)
        float wheelAngle = clampDeg(-s.steeringDeg / 15f, 38f);
        drawWheel(c, cx - bodyW * 0.5f - 10f, cy - 48f, wheelAngle, cCyan());
        drawWheel(c, cx + bodyW * 0.5f + 10f, cy - 48f, wheelAngle, cCyan());
        // Rear wheels
        drawWheel(c, cx - bodyW * 0.5f - 10f, cy + 48f, 0f, cMuted());
        drawWheel(c, cx + bodyW * 0.5f + 10f, cy + 48f, 0f, cMuted());

        // Corner TPMS badges
        drawTpmsBadge(c, x + 10f, cy - 64f, "FL", s.hasTpmsFl, s.tpmsFl, (s.lowTireMask & 1) != 0 || (s.flatMask & 1) != 0);
        drawTpmsBadge(c, x + w - 76f, cy - 64f, "FR", s.hasTpmsFr, s.tpmsFr, (s.lowTireMask & 2) != 0 || (s.flatMask & 2) != 0);
        drawTpmsBadge(c, x + 10f, cy + 28f, "RL", s.hasTpmsRl, s.tpmsRl, (s.lowTireMask & 8) != 0 || (s.flatMask & 8) != 0);
        drawTpmsBadge(c, x + w - 76f, cy + 28f, "RR", s.hasTpmsRr, s.tpmsRr, (s.lowTireMask & 4) != 0 || (s.flatMask & 4) != 0);

        // Steering angle bar at bottom
        float barY = y + h - 72f;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cMuted());
        paint.setTextSize(12f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        c.drawText(I18n.t("ÁNGULO VOLANTE: ", "STEERING: ") + String.format(Locale.US, "%+.0f°", s.steeringDeg),
                cx, barY, paint);

        float barW = w - 40f;
        float barX = cx - barW * 0.5f;
        tmp.set(barX, barY + 12f, barX + barW, barY + 24f);
        paint.setColor(0xFF070B12);
        c.drawRoundRect(tmp, 6f, 6f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(cLine());
        paint.setStrokeWidth(1f);
        c.drawRoundRect(tmp, 6f, 6f, paint);

        // Steering marker
        float frac = OffroadSensors.clamp(-s.steeringDeg / 540f, -1f, 1f);
        float mx = cx + frac * (barW * 0.46f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cCopper());
        c.drawRect(Math.min(cx, mx), barY + 14f, Math.max(cx, mx), barY + 22f, paint);
        paint.setColor(cText());
        c.drawCircle(mx, barY + 18f, 6.5f, paint);

        // Odometer footer
        paint.setColor(cMuted());
        paint.setTextSize(11.5f);
        String odoStr = s.hasOdo
                ? (s.imperial ? Math.round(s.odometerKm * 0.621371f) + " mi" : Math.round(s.odometerKm) + " km")
                : "---";
        c.drawText("ODO " + odoStr, cx, y + h - 14f, paint);
    }

    private void drawWheel(Canvas c, float cx, float cy, float angleDeg, int strokeCol) {
        c.save();
        c.rotate(angleDeg, cx, cy);
        tmp.set(cx - 7f, cy - 17f, cx + 7f, cy + 17f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF0B1018);
        c.drawRoundRect(tmp, 3f, 3f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.6f);
        paint.setColor(strokeCol);
        c.drawRoundRect(tmp, 3f, 3f, paint);
        c.restore();
    }

    private void drawTpmsBadge(Canvas c, float x, float y, String corner, boolean valid, float psi, boolean alert) {
        tmp.set(x, y, x + 66f, y + 40f);
        int col = alert ? cRed() : (valid && psi < 30f ? cCopper() : cJade());
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF080D15);
        c.drawRoundRect(tmp, 7f, 7f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.2f);
        paint.setColor(valid ? col : cLine());
        c.drawRoundRect(tmp, 7f, 7f, paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(cMuted());
        paint.setTextSize(10f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        c.drawText(corner, tmp.centerX(), y + 14f, paint);
        paint.setColor(valid ? col : cMuted());
        paint.setTextSize(14f);
        c.drawText(valid ? String.format(Locale.US, "%.1f", psi) : "--", tmp.centerX(), y + 32f, paint);
    }

    private void drawCompassAndGCard(Canvas c, float x, float y, float w, float h) {
        float cx = x + w * 0.5f;
        float r = 64f;
        float cy = y + 88f;

        // Compass ring
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF070B12);
        c.drawCircle(cx, cy, r, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.6f);
        paint.setColor(cLine());
        c.drawCircle(cx, cy, r, paint);

        // Rotating cardinal ticks
        c.save();
        float hdg = s.hasBearing ? s.gpsBearing : 0f;
        c.rotate(-hdg, cx, cy);
        paint.setTextSize(12f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cCopper());
        c.drawText("N", cx, cy - r + 17f, paint);
        paint.setColor(cMuted());
        c.drawText("E", cx + r - 13f, cy + 4.5f, paint);
        c.drawText("S", cx, cy + r - 8f, paint);
        c.drawText("W", cx - r + 13f, cy + 4.5f, paint);
        c.restore();

        // Center heading readout
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(cText());
        paint.setTextSize(22f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        c.drawText(s.hasBearing ? OffroadSensors.cardinalFromDeg(hdg) : "--", cx, cy + 4f, paint);
        paint.setColor(cCyan());
        paint.setTextSize(12f);
        c.drawText(s.hasBearing ? String.format(Locale.US, "%.0f°", hdg) : "NO GPS", cx, cy + 20f, paint);

        // Altitude & GPS coordinates
        float iy = cy + r + 28f;
        paint.setColor(cMuted());
        paint.setTextSize(11f);
        c.drawText(I18n.t("ALTITUD GPS", "GPS ALTITUDE"), cx, iy, paint);
        paint.setColor(cText());
        paint.setTextSize(22f);
        String altTxt = s.hasAlt
                ? (s.imperial ? Math.round(s.gpsAltM * 3.28084) + " ft" : Math.round(s.gpsAltM) + " m")
                : "---";
        c.drawText(altTxt, cx, iy + 25f, paint);

        paint.setColor(cMuted());
        paint.setTextSize(11f);
        String coordTxt = s.hasGps
                ? String.format(Locale.US, "%.4f, %.4f", s.gpsLat, s.gpsLon)
                : I18n.t("Esperando GPS 'ivi'...", "Waiting for 'ivi' GPS...");
        c.drawText(coordTxt, cx, iy + 46f, paint);

        // Compact G-G indicator circle at bottom
        float gr = 50f;
        float gcy = y + h - 72f;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF070B12);
        c.drawCircle(cx, gcy, gr, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.2f);
        paint.setColor(cLine());
        c.drawCircle(cx, gcy, gr, paint);
        c.drawCircle(cx, gcy, gr * 0.5f, paint);
        c.drawLine(cx - gr, gcy, cx + gr, gcy, paint);
        c.drawLine(cx, gcy - gr, cx, gcy + gr, paint);

        float gx = cx + OffroadSensors.clamp(s.latG, -1f, 1f) * (gr - 8f);
        float gy = gcy + OffroadSensors.clamp(s.longG, -1f, 1f) * (gr - 8f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cCyan());
        c.drawCircle(gx, gy, 6.5f, paint);

        paint.setColor(cMuted());
        paint.setTextSize(10.5f);
        c.drawText(String.format(Locale.US, "G  L:%.2f  F:%.2f", s.maxLatG, s.maxLongG), cx, y + h - 10f, paint);
    }

    private void drawTowingTab(Canvas c, float x, float y, float w, float h) {
        float alertH = s.hasTowingAlert() ? 42f : 0f;
        if (alertH > 0f) {
            tmp.set(x, y, x + w, y + alertH - 6f);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF4A1616);
            c.drawRoundRect(tmp, 8f, 8f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f);
            paint.setColor(cRed());
            c.drawRoundRect(tmp, 8f, 8f, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFFFFDCDC);
            paint.setTextSize(15f);
            paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            paint.setTextAlign(Paint.Align.CENTER);
            c.drawText(s.getTowingAlertText(), tmp.centerX(), tmp.centerY() + 5.5f, paint);
        }

        float topY = y + alertH;
        float row1H = 166f;
        float gap = 10f;
        float cardW = (w - gap * 2f) / 3f;

        // Coolant Temp
        float cltVal = s.imperial ? (s.coolantC * 9f / 5f + 32f) : s.coolantC;
        String cltUnit = s.imperial ? "°F" : "°C";
        int cltCol = s.coolantC > 103f ? cRed() : (s.coolantC > 98f ? cCopper() : cCyan());
        drawThermalCard(c, x, topY, cardW, row1H,
                I18n.t("REFRIGERANTE", "COOLANT TEMP"),
                s.hasCoolant ? String.format(Locale.US, "%.0f%s", cltVal, cltUnit) : "--",
                s.coolantC / 130f, cltCol,
                I18n.t("Límite remolque: 103°C", "Tow limit: 103°C / 217°F"));

        // Oil Temp
        float oilVal = s.imperial ? (s.oilTempC * 9f / 5f + 32f) : s.oilTempC;
        int oilCol = s.oilTempC > 125f ? cRed() : (s.oilTempC > 115f ? cCopper() : cJade());
        drawThermalCard(c, x + cardW + gap, topY, cardW, row1H,
                I18n.t("TEMP. ACEITE MOTOR", "ENGINE OIL TEMP"),
                s.hasOilTemp ? String.format(Locale.US, "%.0f%s", oilVal, cltUnit) : "--",
                s.oilTempC / 150f, oilCol,
                I18n.t("Límite remolque: 125°C", "Tow limit: 125°C / 257°F"));

        // Oil Pressure
        float psi = s.oilPressMpa * 145.04f;
        float bar = s.oilPressMpa * 10f;
        int pCol = (s.hasOilPress && s.speedKmh > 10f && psi < 18f) ? cRed() : cCyan();
        drawThermalCard(c, x + (cardW + gap) * 2f, topY, cardW, row1H,
                I18n.t("PRESIÓN ACEITE", "OIL PRESSURE"),
                s.hasOilPress ? String.format(Locale.US, "%.0f PSI", psi) : "--",
                psi / 100f, pCol,
                s.hasOilPress ? String.format(Locale.US, "%.2f bar", bar) : "---");

        // Bottom row: Axle TPMS Balance (left) | Engine Load & DTE (right)
        float row2Y = topY + row1H + gap;
        float row2H = h - (row2Y - y);
        float halfW = (w - gap) * 0.5f;

        // Axle balance card
        tmp.set(x, row2Y, x + halfW, row2Y + row2H);
        drawCard(c, tmp, cLine());
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cMuted());
        paint.setTextSize(12f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.LEFT);
        c.drawText(I18n.t("BALANCE TPMS POR EJE", "AXLE TPMS BALANCE"), x + 16f, row2Y + 26f, paint);

        drawAxleRow(c, x + 16f, row2Y + 46f, halfW - 32f,
                I18n.t("DELANTERO", "FRONT"), s.hasTpmsFl, s.tpmsFl, s.hasTpmsFr, s.tpmsFr);
        drawAxleRow(c, x + 16f, row2Y + 122f, halfW - 32f,
                I18n.t("TRASERO", "REAR"), s.hasTpmsRl, s.tpmsRl, s.hasTpmsRr, s.tpmsRr);

        // Engine Load & DTE card
        float rx = x + halfW + gap;
        tmp.set(rx, row2Y, rx + halfW, row2Y + row2H);
        drawCard(c, tmp, cLine());
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cMuted());
        paint.setTextSize(12f);
        paint.setTextAlign(Paint.Align.LEFT);
        c.drawText(I18n.t("CARGA DE MOTOR Y AUTONOMÍA", "ENGINE LOAD & RANGE"), rx + 16f, row2Y + 26f, paint);

        drawBarMetric(c, rx + 16f, row2Y + 48f, halfW - 32f, "RPM",
                s.hasRpm ? String.format(Locale.US, "%.0f", s.rpm) : "--", s.rpm / 6500f, cCyan());
        drawBarMetric(c, rx + 16f, row2Y + 90f, halfW - 32f, I18n.t("PAR (Nm)", "TORQUE (Nm)"),
                s.hasTorque ? String.format(Locale.US, "%.0f", s.torque) : "--", Math.abs(s.torque) / 400f, cCopper());
        drawBarMetric(c, rx + 16f, row2Y + 132f, halfW - 32f, I18n.t("ACELERADOR", "THROTTLE"),
                s.hasAccel ? String.format(Locale.US, "%.0f%%", s.accelPct) : "--", s.accelPct / 100f, cJade());

        String dteStr = s.hasDte && s.dteKm < 6000f && !s.fuelLow
                ? (s.imperial ? Math.round(s.dteKm * 0.621371f) + " mi" : Math.round(s.dteKm) + " km")
                : (s.fuelLow ? I18n.t("RESERVA", "LOW FUEL") : "---");
        paint.setColor(s.fuelLow ? cRed() : cText());
        paint.setTextSize(15f);
        paint.setTextAlign(Paint.Align.RIGHT);
        c.drawText("DTE: " + dteStr, rx + halfW - 16f, row2Y + row2H - 16f, paint);
    }

    private void drawThermalCard(Canvas c, float x, float y, float w, float h,
                                 String title, String val, float frac, int col, String sub) {
        tmp.set(x, y, x + w, y + h);
        drawCard(c, tmp, col == cRed() ? cRed() : cLine());
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setColor(cMuted());
        paint.setTextSize(11.5f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        c.drawText(title, x + 16f, y + 28f, paint);

        paint.setColor(col);
        paint.setTextSize(38f);
        c.drawText(val, x + 16f, y + 86f, paint);

        // Progress gauge bar
        float bx = x + 16f;
        float bw = w - 32f;
        tmp.set(bx, y + 106f, bx + bw, y + 120f);
        paint.setColor(0xFF070B12);
        c.drawRoundRect(tmp, 6f, 6f, paint);
        float fw = bw * OffroadSensors.clamp(frac, 0f, 1f);
        if (fw > 4f) {
            tmp.set(bx, y + 106f, bx + fw, y + 120f);
            paint.setColor(col);
            c.drawRoundRect(tmp, 6f, 6f, paint);
        }

        paint.setColor(cMuted());
        paint.setTextSize(11f);
        c.drawText(sub, x + 16f, y + 144f, paint);
    }

    private void drawAxleRow(Canvas c, float x, float y, float w, String label,
                             boolean okL, float lPsi, boolean okR, float rPsi) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cText());
        paint.setTextSize(12f);
        paint.setTextAlign(Paint.Align.LEFT);
        c.drawText(label, x, y + 16f, paint);

        float delta = (okL && okR) ? Math.abs(lPsi - rPsi) : 0f;
        int dCol = delta >= 4f ? cRed() : (delta >= 2.5f ? cCopper() : cJade());
        paint.setColor(okL && okR ? dCol : cMuted());
        paint.setTextAlign(Paint.Align.RIGHT);
        c.drawText(okL && okR ? String.format(Locale.US, "Δ %.1f PSI", delta) : "Δ --", x + w, y + 16f, paint);

        tmp.set(x, y + 26f, x + w * 0.46f, y + 64f);
        paint.setColor(0xFF080D15);
        c.drawRoundRect(tmp, 8f, 8f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(cLine());
        c.drawRoundRect(tmp, 8f, 8f, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(okL ? cCyan() : cMuted());
        paint.setTextSize(18f);
        paint.setTextAlign(Paint.Align.CENTER);
        c.drawText(okL ? String.format(Locale.US, "L  %.1f", lPsi) : "L  --", tmp.centerX(), tmp.centerY() + 6f, paint);

        tmp.set(x + w * 0.54f, y + 26f, x + w, y + 64f);
        paint.setColor(0xFF080D15);
        c.drawRoundRect(tmp, 8f, 8f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(cLine());
        c.drawRoundRect(tmp, 8f, 8f, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(okR ? cCyan() : cMuted());
        paint.setTextSize(18f);
        c.drawText(okR ? String.format(Locale.US, "R  %.1f", rPsi) : "R  --", tmp.centerX(), tmp.centerY() + 6f, paint);
    }

    private void drawBarMetric(Canvas c, float x, float y, float w, String label, String val, float frac, int col) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cMuted());
        paint.setTextSize(11.5f);
        paint.setTextAlign(Paint.Align.LEFT);
        c.drawText(label, x, y + 12f, paint);
        paint.setColor(cText());
        paint.setTextAlign(Paint.Align.RIGHT);
        c.drawText(val, x + w, y + 12f, paint);

        tmp.set(x, y + 18f, x + w, y + 28f);
        paint.setColor(0xFF070B12);
        c.drawRoundRect(tmp, 5f, 5f, paint);
        float fw = w * OffroadSensors.clamp(frac, 0f, 1f);
        if (fw > 3f) {
            tmp.set(x, y + 18f, x + fw, y + 28f);
            paint.setColor(col);
            c.drawRoundRect(tmp, 5f, 5f, paint);
        }
    }

    private void drawCheckTab(Canvas c, float x, float y, float w, float h) {
        float gap = 12f;
        float leftW = w * 0.44f;
        float rightW = w - leftW - gap;

        // LEFT: Live CAN status tiles
        tmp.set(x, y, x + leftW, y + h);
        drawCard(c, tmp, cLine());
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cMuted());
        paint.setTextSize(12f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.LEFT);
        c.drawText(I18n.t("ESTADO CAN EN VIVO", "LIVE CAN CHECK"), x + 16f, y + 28f, paint);

        boolean leftTurn = (s.flashMask & 1) != 0;
        boolean rightTurn = (s.flashMask & 2) != 0;
        boolean hazard = (s.flashMask & 4) != 0;
        String lightTxt = hazard ? "HAZARD ON"
                : (leftTurn && rightTurn ? "L + R ON"
                : (leftTurn ? I18n.t("IZQUIERDA ON", "LEFT ON")
                : (rightTurn ? I18n.t("DERECHA ON", "RIGHT ON") : "OFF")));
        drawStatusTile(c, x + 16f, y + 48f, leftW - 32f, 68f,
                I18n.t("DIRECCIONALES / INTERMITENTES", "TURN SIGNALS / HAZARDS"),
                lightTxt, (hazard || leftTurn || rightTurn) ? cCopper() : cJade());

        boolean anyDoor = s.doorMask != 0;
        drawStatusTile(c, x + 16f, y + 128f, leftW - 32f, 68f,
                I18n.t("PUERTAS / CAJUELA", "DOORS / LIFTGATE"),
                anyDoor ? I18n.t("ABIERTA (mask " + s.doorMask + ")", "OPEN (mask " + s.doorMask + ")") : I18n.t("TODAS CERRADAS", "ALL CLOSED"),
                anyDoor ? cRed() : cJade());

        drawStatusTile(c, x + 16f, y + 208f, leftW - 32f, 68f,
                I18n.t("FRENO DE ESTACIONAMIENTO", "PARKING BRAKE"),
                s.hasHandBrake ? (s.handBrake ? I18n.t("APLICADO", "ENGAGED") : I18n.t("LIBERADO", "RELEASED")) : "---",
                s.handBrake ? cCopper() : cCyan());

        boolean tpmsAlert = s.lowTireMask != 0 || s.flatMask != 0;
        drawStatusTile(c, x + 16f, y + 288f, leftW - 32f, 68f,
                I18n.t("ALERTA TPMS", "TPMS STATUS"),
                tpmsAlert ? I18n.t("PRESIÓN BAJA", "LOW PRESSURE") : "OK (4/4)",
                tpmsAlert ? cRed() : cJade());

        // RIGHT: 6-item interactive pre-trip checklist
        float rx = x + leftW + gap;
        tmp.set(rx, y, rx + rightW, y + h);
        drawCard(c, tmp, cLine());

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cMuted());
        paint.setTextSize(12f);
        paint.setTextAlign(Paint.Align.LEFT);
        c.drawText(I18n.t("CHECKLIST PRE-VIAJE / REMOLQUE", "PRE-TRIP / PRE-TOW CHECKLIST"), rx + 16f, y + 28f, paint);

        rcResetCheck.set(rx + rightW - 88f, y + 10f, rx + rightW - 14f, y + 40f);
        drawPill(c, rcResetCheck, "RESET", false, cCopper());

        String[] items = {
            I18n.t("Enganche y seguro de bola bloqueado", "Hitch & coupler pin locked"),
            I18n.t("Cadenas de seguridad cruzadas", "Safety chains crossed"),
            I18n.t("Conector de luces y frenos OK", "Trailer lights & brakes tested"),
            I18n.t("Presión de llantas (auto + remolque)", "Tire pressures checked (all)"),
            I18n.t("Carga asegurada y peso equilibrado", "Cargo strapped & tongue balanced"),
            I18n.t("Espejos, combustible y herramienta", "Mirrors, fuel & recovery gear")
        };

        float itemH = 49f;
        float itemGap = 7f;
        float startY = y + 48f;
        for (int i = 0; i < items.length; i++) {
            float iy = startY + i * (itemH + itemGap);
            checkRects[i].set(rx + 14f, iy, rx + rightW - 14f, iy + itemH);
            boolean done = s.checklist[i];
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(done ? 0xFF0E2920 : 0xFF080D15);
            c.drawRoundRect(checkRects[i], 8f, 8f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.2f);
            paint.setColor(done ? cJade() : cLine());
            c.drawRoundRect(checkRects[i], 8f, 8f, paint);

            // Check box
            float bx = rx + 28f;
            float by = iy + itemH * 0.5f - 10f;
            tmp.set(bx, by, bx + 20f, by + 20f);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(done ? cJade() : 0xFF131B26);
            c.drawRoundRect(tmp, 5f, 5f, paint);
            if (done) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2.4f);
                paint.setColor(0xFF05070B);
                c.drawLine(bx + 5f, by + 10f, bx + 9f, by + 15f, paint);
                c.drawLine(bx + 9f, by + 15f, bx + 16f, by + 6f, paint);
            }

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(done ? cText() : cMuted());
            paint.setTextSize(14f);
            paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, done ? Typeface.BOLD : Typeface.NORMAL));
            paint.setTextAlign(Paint.Align.LEFT);
            c.drawText(items[i], bx + 32f, iy + itemH * 0.5f + 5f, paint);
        }
    }

    private void drawStatusTile(Canvas c, float x, float y, float w, float h, String title, String val, int col) {
        tmp.set(x, y, x + w, y + h);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF080D15);
        c.drawRoundRect(tmp, 9f, 9f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.3f);
        paint.setColor(col);
        c.drawRoundRect(tmp, 9f, 9f, paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setColor(cMuted());
        paint.setTextSize(10.5f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        c.drawText(title, x + 14f, y + 24f, paint);
        paint.setColor(col);
        paint.setTextSize(20f);
        c.drawText(val, x + 14f, y + 52f, paint);
    }

    private void drawCard(Canvas c, RectF r, int borderCol) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cPanel());
        c.drawRoundRect(r, 12f, 12f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.2f);
        paint.setColor(borderCol);
        c.drawRoundRect(r, 12f, 12f, paint);
    }

    private void drawPill(Canvas c, RectF r, String label, boolean active, int borderCol) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(active ? Color.argb(95, Color.red(borderCol), Color.green(borderCol), Color.blue(borderCol)) : cPanel());
        c.drawRoundRect(r, 8f, 8f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.2f);
        paint.setColor(borderCol);
        c.drawRoundRect(r, 8f, 8f, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(cText());
        paint.setTextSize(11.5f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        c.drawText(label, r.centerX(), r.centerY() + 4f, paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() != MotionEvent.ACTION_UP) {
            return e.getAction() == MotionEvent.ACTION_DOWN || super.onTouchEvent(e);
        }
        float x = e.getX();
        float y = e.getY();

        for (int i = 0; i < 3; i++) {
            if (tabRects[i].contains(x, y)) {
                activeTab = i;
                invalidate();
                return true;
            }
        }
        if (rcZero.contains(x, y)) { actions.onZeroCalibrate(); return true; }
        if (rcUnits.contains(x, y)) { actions.onToggleUnits(); return true; }
        if (rcDemo.contains(x, y)) { actions.onToggleDemo(); return true; }

        if (activeTab == TAB_OVERLAND && rcResetPeaks.contains(x, y)) {
            actions.onResetPeaks();
            return true;
        }
        if (activeTab == TAB_CHECK) {
            if (rcResetCheck.contains(x, y)) {
                actions.onResetChecklist();
                return true;
            }
            for (int i = 0; i < checkRects.length; i++) {
                if (checkRects[i].contains(x, y)) {
                    actions.onToggleChecklist(i);
                    return true;
                }
            }
        }
        return true;
    }

    private static float clampDeg(float d, float max) {
        return OffroadSensors.clamp(d, -max, max);
    }
}
