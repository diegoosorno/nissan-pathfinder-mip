package com.pathfinder.dashboardr52;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

import java.util.Locale;

/**
 * Skin "NISMO GT" — Inspirada en el MFD y tacómetro central de competición Nissan GT-R / NISMO.
 *  - Fondo fibra de carbono diagonal mate con acentos rojo NISMO.
 *  - Tira superior de 16 LEDs de cambio (shift lights) con parpadeo a >6500 RPM.
 *  - Tacómetro central tipo herradura con marcha enmarcada en rojo y velocidad digital grande.
 *  - Panel izquierdo GT-R MFD (Par motor, Presión aceite, Pedales Acel/Freno).
 *  - Panel derecho dinámico (Diana de Fuerza G, Refrigerante, Aceite y Ángulo de volante).
 *
 * Compatible 100 % con Android 2.3.7 (API 10).
 */
public class NismoClusterView extends View implements ClusterSkin {

    private static final float TOP_STRIP_H = 30f;
    private static final float BOT_STRIP_H = 34f;

    private boolean nightMode = true;
    private CanSensors sensors;
    private long blinkTick = 0;

    private float dispSpeed   = 0f;
    private float dispRpm     = 0f;
    private float dispLatG    = 0f;
    private float dispLonG    = 0f;
    private float dispCoolant = 50f;
    private float dispOilTemp = 50f;

    private final RectF tachRect = new RectF();
    private final RectF tmpRect  = new RectF();
    private final Path tmpPath   = new Path();

    private final Paint bgPaint      = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hatchPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textBold     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textMono     = new Paint(Paint.ANTI_ALIAS_FLAG);

    public NismoClusterView(Context ctx) {
        super(ctx);
        initPaints();
    }

    private void initPaints() {
        bgPaint.setStyle(Paint.Style.FILL);
        hatchPaint.setStyle(Paint.Style.STROKE);
        hatchPaint.setStrokeWidth(1.0f);
        fillPaint.setStyle(Paint.Style.FILL);

        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.BUTT);

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.BUTT);

        arcGlowPaint.setStyle(Paint.Style.STROKE);
        arcGlowPaint.setStrokeCap(Paint.Cap.BUTT);

        textBold.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        textMono.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
    }

    @Override
    public View getView() {
        return this;
    }

    @Override
    public String getButtonLabel() {
        return "NISMO GT";
    }

    @Override
    public void refreshLanguage() {
        invalidate();
    }

    @Override
    public void setNightMode(boolean night) {
        if (this.nightMode != night) {
            this.nightMode = night;
            updateShaders();
            invalidate();
        }
    }

    @Override
    public void updateFromSensors(CanSensors s) {
        this.sensors = s;
        this.blinkTick++;
        if (s != null) {
            float targetSpd = s.hasValue(CanSensors.TYPE_VEHICLE_SPEED)
                    ? s.getValue(CanSensors.TYPE_VEHICLE_SPEED, 0f)
                    : (s.hasGps ? s.gpsSpeedKmh : 0f);
            float targetRpm = s.hasEffectiveRpm() ? s.getEffectiveRpm() : 0f;
            float targetLat = s.hasValue(CanSensors.TYPE_TRANSVERSAL_ACCELERATION)
                    ? s.getValue(CanSensors.TYPE_TRANSVERSAL_ACCELERATION, 0f) : 0f;
            float targetLon = s.hasValue(CanSensors.TYPE_LONGITUDINAL_ACCELERATION)
                    ? s.getValue(CanSensors.TYPE_LONGITUDINAL_ACCELERATION, 0f) : 0f;
            float targetCool = s.hasValue(CanSensors.TYPE_ENGINE_COOLANT_TEMPERATURE)
                    ? s.getValue(CanSensors.TYPE_ENGINE_COOLANT_TEMPERATURE, 50f) : 50f;
            float targetOil = s.hasValue(CanSensors.TYPE_ENGINE_OIL_TEMPERATURE)
                    ? s.getValue(CanSensors.TYPE_ENGINE_OIL_TEMPERATURE, 50f) : 50f;

            dispSpeed   += (targetSpd - dispSpeed) * 0.30f;
            dispRpm     += (targetRpm - dispRpm) * 0.30f;
            dispLatG    += (targetLat - dispLatG) * 0.28f;
            dispLonG    += (targetLon - dispLonG) * 0.28f;
            dispCoolant += (targetCool - dispCoolant) * 0.22f;
            dispOilTemp += (targetOil - dispOilTemp) * 0.22f;
        }
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float mainH = h - TOP_STRIP_H - BOT_STRIP_H;
        float r = Math.min(w * 0.205f, mainH * 0.455f);
        float cx = w * 0.5f;
        float cy = TOP_STRIP_H + mainH * 0.47f;
        tachRect.set(cx - r, cy - r, cx + r, cy + r);
        updateShaders();
    }

    private void updateShaders() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (nightMode) {
            bgPaint.setShader(new LinearGradient(
                    0, 0, 0, h,
                    new int[] { Color.rgb(12, 13, 17), Color.rgb(7, 8, 11), Color.rgb(10, 11, 15) },
                    new float[] { 0f, 0.5f, 1f },
                    Shader.TileMode.CLAMP));
        } else {
            bgPaint.setShader(new LinearGradient(
                    0, 0, 0, h,
                    new int[] { Color.rgb(226, 230, 236), Color.rgb(240, 243, 248), Color.rgb(220, 224, 232) },
                    new float[] { 0f, 0.5f, 1f },
                    Shader.TileMode.CLAMP));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) return;

        float mainTop = TOP_STRIP_H;
        float mainBot = h - BOT_STRIP_H;
        float mainH = mainBot - mainTop;
        float cx = w * 0.5f;
        CanSensors s = this.sensors;

        int nismoRed = Color.rgb(232, 18, 30);
        int mainTxt  = nightMode ? Color.rgb(244, 247, 252) : Color.rgb(18, 22, 28);
        int mutedTxt = nightMode ? Color.rgb(138, 148, 162) : Color.rgb(86, 94, 108);
        int cardBg   = nightMode ? Color.rgb(16, 18, 24) : Color.rgb(252, 253, 255);
        int cardBd   = nightMode ? Color.rgb(44, 48, 58) : Color.rgb(174, 182, 194);
        int green    = nightMode ? Color.rgb(46, 224, 112) : Color.rgb(22, 152, 74);
        int amber    = nightMode ? Color.rgb(252, 178, 34) : Color.rgb(208, 118, 12);
        int cyan     = nightMode ? Color.rgb(66, 206, 255) : Color.rgb(0, 128, 176);

        // 1. Fondo carbono mate con trama diagonal
        canvas.drawRect(0f, 0f, w, h, bgPaint);
        hatchPaint.setColor(nightMode ? Color.argb(20, 255, 255, 255) : Color.argb(18, 40, 48, 60));
        for (float x = -h; x < w + h; x += 18f) {
            canvas.drawLine(x, 0f, x + h * 0.35f, h, hatchPaint);
        }

        // 2. Tira superior de 16 Shift Lights LED (3000..7200 RPM)
        drawShiftLights(canvas, w, s, nismoRed, green, amber);

        // 3. Tacómetro central tipo herradura + Marcha + Velocidad digital
        drawCenterTach(canvas, cx, mainTop + mainH * 0.47f, Math.min(w * 0.205f, mainH * 0.455f),
                s, mainTxt, mutedTxt, nismoRed, amber);

        // 4. Panel izquierdo GT-R MFD
        float sidePad = 14f;
        float sideW = w * 0.268f;
        drawLeftMfd(canvas, sidePad, mainTop + 12f, sideW, mainH - 24f,
                s, cardBg, cardBd, mainTxt, mutedTxt, nismoRed, green, amber, cyan);

        // 5. Panel derecho: Diana Fuerza G + Térmicos + Volante
        drawRightDynamics(canvas, w - sidePad - sideW, mainTop + 12f, sideW, mainH - 24f,
                s, cardBg, cardBd, mainTxt, mutedTxt, nismoRed, amber, cyan);

        // 6. Tira inferior de resumen
        drawBottomStrip(canvas, w, h, mainBot, s, mainTxt, mutedTxt, nismoRed, green, amber);
    }

    private void drawShiftLights(Canvas canvas, float w, CanSensors s, int nismoRed, int green, int amber) {
        boolean hasRpm = (s != null && s.hasEffectiveRpm());
        int totalLeds = 16;
        float stripL = w * 0.14f;
        float stripW = w * 0.72f;
        float gap = 5f;
        float ledW = (stripW - gap * (totalLeds - 1)) / totalLeds;
        boolean flashOff = hasRpm && dispRpm >= 6500f && ((blinkTick / 3) % 2 == 1);

        for (int i = 0; i < totalLeds; i++) {
            float lx = stripL + i * (ledW + gap);
            float thresh = 3000f + (4200f * i / (totalLeds - 1));
            boolean lit = hasRpm && dispRpm >= thresh && !flashOff;

            int baseCol = (i < 6) ? green : (i < 11 ? amber : nismoRed);
            if (lit) {
                fillPaint.setColor(baseCol);
            } else {
                fillPaint.setColor(nightMode ? Color.rgb(26, 28, 36) : Color.rgb(196, 204, 214));
            }
            tmpRect.set(lx, 8f, lx + ledW, 22f);
            canvas.drawRoundRect(tmpRect, 2.5f, 2.5f, fillPaint);
        }

        // Acento rojo NISMO lateral
        fillPaint.setColor(nismoRed);
        canvas.drawRect(0f, 13f, stripL - 12f, 17f, fillPaint);
        canvas.drawRect(stripL + stripW + 12f, 13f, w, 17f, fillPaint);
    }

    private void drawCenterTach(Canvas canvas, float cx, float cy, float r, CanSensors s,
                                int mainTxt, int mutedTxt, int nismoRed, int amber) {
        boolean hasRpm = (s != null && s.hasEffectiveRpm());
        float rpmFrac = hasRpm ? clamp01(dispRpm / 8000f) : 0f;

        // Placa central oscura
        fillPaint.setColor(nightMode ? Color.argb(215, 10, 12, 16) : Color.argb(225, 248, 250, 252));
        canvas.drawCircle(cx, cy, r + 14f, fillPaint);
        strokePaint.setStrokeWidth(1.5f);
        strokePaint.setColor(nightMode ? Color.rgb(52, 58, 68) : Color.rgb(174, 182, 194));
        canvas.drawCircle(cx, cy, r + 14f, strokePaint);

        // Segmentos del tacómetro (135° -> +270°)
        float startDeg = 135f;
        float sweepDeg = 270f;
        int segs = 32;
        float step = sweepDeg / segs;
        arcPaint.setStrokeWidth(19f);
        for (int i = 0; i < segs; i++) {
            float segStart = startDeg + i * step + 1.0f;
            float segSweep = step - 2.0f;
            boolean redZone = (i >= 26); // 6500..8000 RPM
            boolean lit = hasRpm && ((i + 0.5f) / segs) <= rpmFrac;
            if (lit) {
                arcPaint.setColor(redZone ? nismoRed : (i >= 20 ? amber : (nightMode ? Color.WHITE : Color.rgb(22, 28, 36))));
            } else {
                arcPaint.setColor(redZone
                        ? Color.argb(nightMode ? 120 : 95, 232, 18, 30)
                        : (nightMode ? Color.rgb(30, 34, 42) : Color.rgb(206, 214, 224)));
            }
            canvas.drawArc(tachRect, segStart, segSweep, false, arcPaint);
        }

        // Glow rojo en redline si RPM alta
        if (hasRpm && dispRpm >= 6000f) {
            arcGlowPaint.setStrokeWidth(28f);
            arcGlowPaint.setColor(Color.argb(65, 232, 18, 30));
            canvas.drawArc(tachRect, startDeg + sweepDeg * 0.8125f, sweepDeg * 0.1875f, false, arcGlowPaint);
        }

        // Etiquetas 0..8
        textBold.setTextAlign(Paint.Align.CENTER);
        textBold.setTextSize(12.5f);
        for (int i = 0; i <= 8; i++) {
            double rad = Math.toRadians(startDeg + sweepDeg * (i / 8f));
            float tx = cx + (float) Math.cos(rad) * (r - 28f);
            float ty = cy + (float) Math.sin(rad) * (r - 28f) + 4.5f;
            textBold.setColor(i >= 6 ? nismoRed : mutedTxt);
            canvas.drawText(String.valueOf(i), tx, ty, textBold);
        }

        // Emblema superior NISMO
        textBold.setTextSize(10.5f);
        textBold.setColor(nismoRed);
        canvas.drawText("NISMO", cx, cy - r * 0.44f, textBold);

        // Caja chaflanada central para la Marcha
        String gearTxt = (s != null && s.hasValue(CanSensors.TYPE_GEAR_POSITION))
                ? CanSensors.formatGear(s.getValue(CanSensors.TYPE_GEAR_POSITION, 0f)) : "--";
        float gbW = 68f;
        float gbH = 60f;
        drawChamferRect(canvas, cx - gbW * 0.5f, cy - gbH * 0.5f - 10f,
                cx + gbW * 0.5f, cy + gbH * 0.5f - 10f, 8f,
                nightMode ? Color.rgb(18, 20, 28) : Color.rgb(242, 246, 250), nismoRed, 2.4f);

        textBold.setTextSize(42f);
        textBold.setColor(mainTxt);
        canvas.drawText(gearTxt, cx, cy + 5f, textBold);

        // Velocidad digital grande debajo de la marcha
        boolean hasSpd = (s != null && (s.hasValue(CanSensors.TYPE_VEHICLE_SPEED) || s.hasGps));
        textBold.setTextSize(38f);
        textBold.setColor(mainTxt);
        canvas.drawText(hasSpd ? String.format(Locale.US, "%.0f", dispSpeed) : "---",
                cx, cy + r * 0.47f, textBold);

        textBold.setTextSize(11f);
        textBold.setColor(mutedTxt);
        canvas.drawText(String.format(Locale.US, "km/h  ·  %s RPM",
                hasRpm ? String.format(Locale.US, "%.0f", dispRpm) : "---"),
                cx, cy + r * 0.62f, textBold);
    }

    private void drawLeftMfd(Canvas canvas, float x, float y, float w, float h, CanSensors s,
                             int cardBg, int cardBd, int mainTxt, int mutedTxt,
                             int nismoRed, int green, int amber, int cyan) {
        float gap = 10f;
        float ch = (h - gap * 2f) / 3f;

        // Tarjeta 1: Par motor (Torque)
        float trq = (s != null && s.hasValue(CanSensors.TYPE_EFFECTIVE_TORQUE)) ? s.getValue(CanSensors.TYPE_EFFECTIVE_TORQUE, 0f) : 0f;
        boolean hasTrq = (s != null && s.hasValue(CanSensors.TYPE_EFFECTIVE_TORQUE));
        drawMfdCard(canvas, x, y, w, ch, I18n.t("PAR MOTOR", "TORQUE"),
                hasTrq ? String.format(Locale.US, "%.0f", trq) : "---", "N·m",
                clamp01(Math.abs(trq) / 400f), nismoRed, cardBg, cardBd, mainTxt, mutedTxt);

        // Tarjeta 2: Presión de aceite
        float oilPsi = (s != null && s.hasValue(CanSensors.TYPE_ENGINE_OIL_PRESSURE))
                ? s.getValue(CanSensors.TYPE_ENGINE_OIL_PRESSURE, 0f) * 145.04f : 0f;
        boolean hasOil = (s != null && s.hasValue(CanSensors.TYPE_ENGINE_OIL_PRESSURE));
        int oilCol = (hasOil && oilPsi < 10f && dispRpm > 900f) ? nismoRed : cyan;
        drawMfdCard(canvas, x, y + ch + gap, w, ch, I18n.t("PRES. ACEITE", "OIL PRESS"),
                hasOil ? String.format(Locale.US, "%.0f", oilPsi) : "---", "PSI",
                clamp01(oilPsi / 90f), oilCol, cardBg, cardBd, mainTxt, mutedTxt);

        // Tarjeta 3: Dual Acelerador / Freno
        float y3 = y + (ch + gap) * 2f;
        drawChamferRect(canvas, x, y3, x + w, y3 + ch, 8f, cardBg, cardBd, 1.4f);
        fillPaint.setColor(nismoRed);
        canvas.drawRect(x, y3 + 8f, x + 3.5f, y3 + ch - 8f, fillPaint);

        float thr = (s != null && s.hasValue(CanSensors.TYPE_ACCELERATOR_PEDAL_POSITION))
                ? Math.min(100f, s.getValue(CanSensors.TYPE_ACCELERATOR_PEDAL_POSITION, 0f)) : 0f;
        float brk = (s != null && s.hasValue(CanSensors.TYPE_BRAKE_PEDAL_POSITION))
                ? Math.min(254f, Math.max(0f, s.getValue(CanSensors.TYPE_BRAKE_PEDAL_POSITION, 0f))) : 0f;
        float brkPct = (brk / 254f) * 100f;

        textBold.setTextAlign(Paint.Align.LEFT);
        textBold.setTextSize(10f);
        textBold.setColor(mutedTxt);
        canvas.drawText(I18n.t("ACELERADOR / FRENO", "THROTTLE / BRAKE"), x + 12f, y3 + 20f, textBold);

        drawSlimBar(canvas, x + 12f, y3 + 34f, w - 24f, 10f, "THR",
                String.format(Locale.US, "%.0f%%", thr), thr / 100f, thr > 75f ? amber : green, mainTxt, mutedTxt);
        drawSlimBar(canvas, x + 12f, y3 + 66f, w - 24f, 10f, "BRK",
                String.format(Locale.US, "%.0f%%", brkPct), brkPct / 100f, nismoRed, mainTxt, mutedTxt);
    }

    private void drawMfdCard(Canvas canvas, float x, float y, float w, float h,
                             String title, String val, String unit, float frac, int barCol,
                             int cardBg, int cardBd, int mainTxt, int mutedTxt) {
        drawChamferRect(canvas, x, y, x + w, y + h, 8f, cardBg, cardBd, 1.4f);
        fillPaint.setColor(barCol);
        canvas.drawRect(x, y + 8f, x + 3.5f, y + h - 8f, fillPaint);

        textBold.setTextAlign(Paint.Align.LEFT);
        textBold.setTextSize(10.5f);
        textBold.setColor(mutedTxt);
        canvas.drawText(title, x + 12f, y + 20f, textBold);

        textMono.setTextAlign(Paint.Align.LEFT);
        textMono.setTextSize(28f);
        textMono.setColor(mainTxt);
        canvas.drawText(val, x + 12f, y + 54f, textMono);

        textBold.setTextAlign(Paint.Align.RIGHT);
        textBold.setTextSize(11.5f);
        textBold.setColor(mutedTxt);
        canvas.drawText(unit, x + w - 12f, y + 54f, textBold);

        fillPaint.setColor(nightMode ? Color.rgb(32, 36, 46) : Color.rgb(210, 218, 228));
        canvas.drawRect(x + 12f, y + h - 22f, x + w - 12f, y + h - 11f, fillPaint);
        if (frac > 0.01f) {
            fillPaint.setColor(barCol);
            canvas.drawRect(x + 12f, y + h - 22f, x + 12f + (w - 24f) * frac, y + h - 11f, fillPaint);
        }
    }

    private void drawRightDynamics(Canvas canvas, float x, float y, float w, float h, CanSensors s,
                                   int cardBg, int cardBd, int mainTxt, int mutedTxt,
                                   int nismoRed, int amber, int cyan) {
        float gCardH = h * 0.56f;
        drawChamferRect(canvas, x, y, x + w, y + gCardH, 8f, cardBg, cardBd, 1.4f);

        textBold.setTextAlign(Paint.Align.LEFT);
        textBold.setTextSize(10.5f);
        textBold.setColor(mutedTxt);
        canvas.drawText(I18n.t("FUERZA G", "G-FORCE"), x + 12f, y + 20f, textBold);

        float gTotal = (float) Math.sqrt(dispLatG * dispLatG + dispLonG * dispLonG);
        textMono.setTextAlign(Paint.Align.RIGHT);
        textMono.setTextSize(12.5f);
        textMono.setColor(nismoRed);
        canvas.drawText(String.format(Locale.US, "%.2f G", gTotal), x + w - 12f, y + 20f, textMono);

        float gcx = x + w * 0.5f;
        float gcy = y + gCardH * 0.55f;
        float gr = Math.min(w * 0.34f, gCardH * 0.34f);

        strokePaint.setStrokeWidth(1.2f);
        strokePaint.setColor(nightMode ? Color.rgb(52, 60, 72) : Color.rgb(168, 178, 192));
        canvas.drawCircle(gcx, gcy, gr, strokePaint);
        canvas.drawCircle(gcx, gcy, gr * 0.5f, strokePaint);
        canvas.drawLine(gcx - gr - 4f, gcy, gcx + gr + 4f, gcy, strokePaint);
        canvas.drawLine(gcx, gcy - gr - 4f, gcx, gcy + gr + 4f, strokePaint);

        float gx = Math.max(-1f, Math.min(1f, dispLatG));
        float gy = Math.max(-1f, Math.min(1f, dispLonG));
        float dotX = gcx + gx * gr;
        float dotY = gcy - gy * gr;
        fillPaint.setColor(Color.argb(90, 232, 18, 30));
        canvas.drawCircle(dotX, dotY, 10f, fillPaint);
        fillPaint.setColor(nismoRed);
        canvas.drawCircle(dotX, dotY, 5f, fillPaint);

        // Tarjeta inferior: Temperaturas + Volante
        float tY = y + gCardH + 10f;
        float tH = h - gCardH - 10f;
        drawChamferRect(canvas, x, tY, x + w, tY + tH, 8f, cardBg, cardBd, 1.4f);

        boolean hasCool = (s != null && s.hasValue(CanSensors.TYPE_ENGINE_COOLANT_TEMPERATURE));
        boolean hasOil  = (s != null && s.hasValue(CanSensors.TYPE_ENGINE_OIL_TEMPERATURE));
        drawSlimBar(canvas, x + 12f, tY + 24f, w - 24f, 9f,
                I18n.t("REFRIG.", "COOLANT"),
                hasCool ? String.format(Locale.US, "%.0f °C", dispCoolant) : "---",
                clamp01((dispCoolant - 50f) / 80f),
                dispCoolant >= 108f ? nismoRed : (dispCoolant >= 100f ? amber : cyan), mainTxt, mutedTxt);

        drawSlimBar(canvas, x + 12f, tY + 62f, w - 24f, 9f,
                I18n.t("ACEITE °C", "OIL TEMP"),
                hasOil ? String.format(Locale.US, "%.0f °C", dispOilTemp) : "---",
                clamp01((dispOilTemp - 50f) / 100f),
                dispOilTemp >= 122f ? nismoRed : (dispOilTemp >= 112f ? amber : cyan), mainTxt, mutedTxt);

        String steerStr = "---°";
        if (s != null && s.hasValue(CanSensors.TYPE_STEERING_ANGLE)) {
            float ang = s.getValue(CanSensors.TYPE_STEERING_ANGLE, 0f);
            String dir = ang > 2f ? I18n.t("D", "R") : (ang < -2f ? I18n.t("I", "L") : "");
            steerStr = String.format(Locale.US, "%.0f° %s", Math.abs(ang), dir).trim();
        }
        textBold.setTextAlign(Paint.Align.LEFT);
        textBold.setTextSize(10f);
        textBold.setColor(mutedTxt);
        canvas.drawText(I18n.t("VOLANTE", "STEERING"), x + 12f, tY + tH - 14f, textBold);
        textMono.setTextAlign(Paint.Align.RIGHT);
        textMono.setTextSize(13f);
        textMono.setColor(mainTxt);
        canvas.drawText(steerStr, x + w - 12f, tY + tH - 13f, textMono);
    }

    private void drawSlimBar(Canvas canvas, float x, float y, float w, float h,
                             String lbl, String val, float frac, int col, int mainTxt, int mutedTxt) {
        textBold.setTextAlign(Paint.Align.LEFT);
        textBold.setTextSize(10f);
        textBold.setColor(mutedTxt);
        canvas.drawText(lbl, x, y - 5f, textBold);

        textMono.setTextAlign(Paint.Align.RIGHT);
        textMono.setTextSize(12f);
        textMono.setColor(mainTxt);
        canvas.drawText(val, x + w, y - 5f, textMono);

        fillPaint.setColor(nightMode ? Color.rgb(32, 36, 46) : Color.rgb(210, 218, 228));
        canvas.drawRect(x, y, x + w, y + h, fillPaint);
        float f = clamp01(frac);
        if (f > 0.01f) {
            fillPaint.setColor(col);
            canvas.drawRect(x, y, x + w * f, y + h, fillPaint);
        }
    }

    private void drawBottomStrip(Canvas canvas, float w, float h, float topY, CanSensors s,
                                 int mainTxt, int mutedTxt, int nismoRed, int green, int amber) {
        fillPaint.setColor(nightMode ? Color.rgb(12, 14, 20) : Color.rgb(218, 224, 234));
        canvas.drawRect(0f, topY, w, h, fillPaint);
        fillPaint.setColor(nismoRed);
        canvas.drawRect(0f, topY, w, topY + 1.5f, fillPaint);

        String odo = (s != null && s.hasValue(CanSensors.TYPE_DISTANCETOTALIZER))
                ? String.format(Locale.US, "ODO %.0f km", s.getValue(CanSensors.TYPE_DISTANCETOTALIZER, 0f)) : "ODO ---";
        String dte = (s != null && s.hasValue(CanSensors.TYPE_DISTANCE_TO_EMPTY)
                && s.getValue(CanSensors.TYPE_DISTANCE_TO_EMPTY, 0f) < 6553f)
                ? String.format(Locale.US, "DTE %.0f km", s.getValue(CanSensors.TYPE_DISTANCE_TO_EMPTY, 0f)) : "DTE ---";
        String avg = (s != null && s.hasValue(CanSensors.TYPE_AVERAGE_OF_FUEL_CONSUMPTION)
                && s.getValue(CanSensors.TYPE_AVERAGE_OF_FUEL_CONSUMPTION, 0f) > 0f)
                ? String.format(Locale.US, "AVG %.1f km/L", s.getValue(CanSensors.TYPE_AVERAGE_OF_FUEL_CONSUMPTION, 0f)) : "AVG ---";
        String gps = (s != null && s.hasGps)
                ? String.format(Locale.US, "GPS %.0f km/h", s.gpsSpeedKmh) : "GPS ---";

        textMono.setTextAlign(Paint.Align.LEFT);
        textMono.setTextSize(12f);
        textMono.setColor(mainTxt);
        canvas.drawText(odo + "   |   " + dte + "   |   " + avg + "   |   " + gps, 16f, topY + 22f, textMono);

        // Badges a la derecha
        float bx = w - 16f;
        textBold.setTextAlign(Paint.Align.RIGHT);
        textBold.setTextSize(11f);
        if (s != null) {
            if (s.isHandBrakeOn()) {
                textBold.setColor(nismoRed);
                canvas.drawText("[PARK]", bx, topY + 22f, textBold);
                bx -= 62f;
            }
            if (s.isFuelLow()) {
                textBold.setColor(amber);
                canvas.drawText("[FUEL]", bx, topY + 22f, textBold);
                bx -= 62f;
            }
            if (s.isHeadlightsOn()) {
                textBold.setColor(green);
                canvas.drawText(I18n.t("[LUZ]", "[LIGHTS]"), bx, topY + 22f, textBold);
            }
        }
    }

    private void drawChamferRect(Canvas canvas, float l, float t, float r, float b, float c,
                                 int fillCol, int borderCol, float strokeW) {
        tmpPath.reset();
        tmpPath.moveTo(l + c, t);
        tmpPath.lineTo(r - c, t);
        tmpPath.lineTo(r, t + c);
        tmpPath.lineTo(r, b - c);
        tmpPath.lineTo(r - c, b);
        tmpPath.lineTo(l + c, b);
        tmpPath.lineTo(l, b - c);
        tmpPath.lineTo(l, t + c);
        tmpPath.close();

        fillPaint.setColor(fillCol);
        canvas.drawPath(tmpPath, fillPaint);
        strokePaint.setStrokeWidth(strokeW);
        strokePaint.setColor(borderCol);
        canvas.drawPath(tmpPath, strokePaint);
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }
}
