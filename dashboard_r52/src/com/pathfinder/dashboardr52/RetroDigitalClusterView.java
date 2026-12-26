package com.pathfinder.dashboardr52;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

import java.util.Locale;

/**
 * Skin "80s VFD" — Homenaje al tablero digital fluorescente (VFD) del Nissan 300ZX Z31 de los 80s.
 *  - Fondo fósforo obsidiana-verde con trama sutil de rejilla.
 *  - Tacómetro superior izquierdo estilo "palo de hockey" de 32 bloques VFD luminosos.
 *  - Velocímetro digital 7-segmentos procedural (0..260 km/h) con segmentos fantasma apagados.
 *  - Banco inferior de 4 módulos VFD (Refrigerante, Aceite °C, Presión Aceite y Métricas).
 *  - Tira inferior retro de viaje y testigos iluminados.
 *
 * Compatible 100 % con Android 2.3.7 (API 10).
 */
public class RetroDigitalClusterView extends View implements ClusterSkin {

    private static final float BOT_STRIP_H = 34f;

    // Mapa estándar de 7 segmentos: a, b, c, d, e, f, g
    private static final int[] SEG_MASKS = new int[] {
        0x3F, // 0
        0x06, // 1
        0x5B, // 2
        0x4F, // 3
        0x66, // 4
        0x6D, // 5
        0x7D, // 6
        0x07, // 7
        0x7F, // 8
        0x6F  // 9
    };

    private static final String[] GEAR_LIST = new String[] { "P", "R", "N", "D", "S", "L" };

    private boolean nightMode = true;
    private CanSensors sensors;

    private float dispSpeed   = 0f;
    private float dispRpm     = 0f;
    private float dispCoolant = 50f;
    private float dispOilTemp = 50f;

    private final RectF tmpRect = new RectF();
    private final Path tmpPath  = new Path();

    private final Paint fillPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textBold    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textMono    = new Paint(Paint.ANTI_ALIAS_FLAG);

    public RetroDigitalClusterView(Context ctx) {
        super(ctx);
        initPaints();
    }

    private void initPaints() {
        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(1.4f);
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(1.0f);
        textBold.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        textMono.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
    }

    @Override
    public View getView() {
        return this;
    }

    @Override
    public String getButtonLabel() {
        return "80s VFD";
    }

    @Override
    public void refreshLanguage() {
        invalidate();
    }

    @Override
    public void setNightMode(boolean night) {
        if (this.nightMode != night) {
            this.nightMode = night;
            invalidate();
        }
    }

    @Override
    public void updateFromSensors(CanSensors s) {
        this.sensors = s;
        if (s != null) {
            float targetSpd = s.hasValue(CanSensors.TYPE_VEHICLE_SPEED)
                    ? s.getValue(CanSensors.TYPE_VEHICLE_SPEED, 0f)
                    : (s.hasGps ? s.gpsSpeedKmh : 0f);
            float targetRpm = s.hasEffectiveRpm() ? s.getEffectiveRpm() : 0f;
            float targetCool = s.hasValue(CanSensors.TYPE_ENGINE_COOLANT_TEMPERATURE)
                    ? s.getValue(CanSensors.TYPE_ENGINE_COOLANT_TEMPERATURE, 50f) : 50f;
            float targetOil = s.hasValue(CanSensors.TYPE_ENGINE_OIL_TEMPERATURE)
                    ? s.getValue(CanSensors.TYPE_ENGINE_OIL_TEMPERATURE, 50f) : 50f;

            dispSpeed   += (targetSpd - dispSpeed) * 0.30f;
            dispRpm     += (targetRpm - dispRpm) * 0.30f;
            dispCoolant += (targetCool - dispCoolant) * 0.22f;
            dispOilTemp += (targetOil - dispOilTemp) * 0.22f;
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) return;

        float mainH = h - BOT_STRIP_H;
        CanSensors s = this.sensors;

        int bgCol     = nightMode ? Color.rgb(4, 10, 8) : Color.rgb(218, 228, 226);
        int panelCol  = nightMode ? Color.rgb(7, 16, 13) : Color.rgb(232, 240, 238);
        int vfdGreen  = nightMode ? Color.rgb(34, 244, 174) : Color.rgb(10, 142, 98);
        int vfdCyan   = nightMode ? Color.rgb(54, 228, 255) : Color.rgb(0, 128, 166);
        int vfdAmber  = nightMode ? Color.rgb(255, 192, 42) : Color.rgb(198, 122, 10);
        int vfdRed    = nightMode ? Color.rgb(255, 56, 48) : Color.rgb(206, 36, 32);
        int ghostSeg  = nightMode ? Color.rgb(16, 32, 26) : Color.rgb(196, 210, 206);
        int frameCol  = nightMode ? Color.argb(120, 34, 244, 174) : Color.argb(125, 18, 126, 92);
        int mutedTxt  = nightMode ? Color.rgb(92, 164, 138) : Color.rgb(58, 98, 86);

        // 1. Fondo fósforo con rejilla VFD ultra-sutil
        canvas.drawColor(bgCol);
        gridPaint.setColor(nightMode ? Color.argb(14, 34, 244, 174) : Color.argb(16, 10, 110, 76));
        for (float y = 0f; y < mainH; y += 16f) {
            canvas.drawLine(0f, y, w, y, gridPaint);
        }

        float pad = 12f;
        float topH = mainH * 0.56f;

        // 2. Superior-Izquierda: Tacómetro "Palo de Hockey" Z31 (32 bloques)
        float tachW = w * 0.58f;
        drawHockeyStickTach(canvas, pad, pad, tachW - pad, topH - pad,
                s, panelCol, frameCol, vfdGreen, vfdAmber, vfdRed, ghostSeg, mutedTxt);

        // 3. Superior-Derecha: Velocímetro 7-segmentos + tira de marchas
        float spdX = tachW + 10f;
        float spdW = w - spdX - pad;
        drawSevenSegSpeed(canvas, spdX, pad, spdW, topH - pad,
                s, panelCol, frameCol, vfdGreen, vfdCyan, vfdAmber, ghostSeg, mutedTxt);

        // 4. Banco inferior de 4 módulos VFD
        float bankY = topH + 10f;
        float bankH = mainH - bankY - pad;
        drawLowerGaugeBank(canvas, pad, bankY, w - pad * 2f, bankH,
                s, panelCol, frameCol, vfdGreen, vfdCyan, vfdAmber, vfdRed, ghostSeg, mutedTxt);

        // 5. Tira inferior retro de viaje + testigos
        drawRetroBottomStrip(canvas, w, h, mainH, s, vfdGreen, vfdAmber, vfdRed, mutedTxt);
    }

    private void drawHockeyStickTach(Canvas canvas, float x, float y, float w, float h, CanSensors s,
                                     int panelCol, int frameCol, int vfdGreen, int vfdAmber, int vfdRed,
                                     int ghostSeg, int mutedTxt) {
        fillPaint.setColor(panelCol);
        tmpRect.set(x, y, x + w, y + h);
        canvas.drawRoundRect(tmpRect, 6f, 6f, fillPaint);
        strokePaint.setColor(frameCol);
        canvas.drawRoundRect(tmpRect, 6f, 6f, strokePaint);

        boolean hasRpm = (s != null && s.hasEffectiveRpm());
        float rpmFrac = hasRpm ? clamp01(dispRpm / 8000f) : 0f;

        textBold.setTextAlign(Paint.Align.LEFT);
        textBold.setTextSize(11.5f);
        textBold.setColor(mutedTxt);
        canvas.drawText("RPM x1000", x + 14f, y + 20f, textBold);

        textMono.setTextAlign(Paint.Align.RIGHT);
        textMono.setTextSize(22f);
        textMono.setColor(hasRpm && dispRpm >= 6500f ? vfdRed : vfdGreen);
        canvas.drawText(hasRpm ? String.format(Locale.US, "%.0f", dispRpm) : "---",
                x + w - 14f, y + 28f, textMono);

        // 32 bloques estilo "palo de hockey": 0..11 suben en diagonal, 12..31 avanzan en horizontal
        int segs = 32;
        float startX = x + 20f;
        float endX = x + w - 20f;
        float baseBotY = y + h - 26f;
        float flatTopY = y + 48f;
        float flatBotY = y + h - 54f;
        float segGap = 3.5f;
        float segW = (endX - startX - segGap * (segs - 1)) / segs;

        for (int i = 0; i < segs; i++) {
            float sx = startX + i * (segW + segGap);
            float tTop;
            float tBot;
            if (i < 12) {
                float u = i / 11f;
                tBot = baseBotY + (flatBotY - baseBotY) * u;
                tTop = (baseBotY - 22f) + (flatTopY - (baseBotY - 22f)) * u;
            } else {
                tBot = flatBotY;
                tTop = flatTopY;
            }

            boolean lit = hasRpm && ((i + 0.5f) / segs) <= rpmFrac;
            int col;
            if (i >= 26) col = vfdRed;
            else if (i >= 20) col = vfdAmber;
            else col = vfdGreen;

            fillPaint.setColor(lit ? col : (i >= 26 ? Color.argb(48, 255, 56, 48) : ghostSeg));

            // Paralelogramo inclinado retro
            tmpPath.reset();
            tmpPath.moveTo(sx + 3f, tTop);
            tmpPath.lineTo(sx + segW + 3f, tTop);
            tmpPath.lineTo(sx + segW, tBot);
            tmpPath.lineTo(sx, tBot);
            tmpPath.close();
            canvas.drawPath(tmpPath, fillPaint);

            // Etiquetas 0..8 debajo de cada 4 bloques
            if (i % 4 == 0) {
                int labelNum = i / 4;
                textBold.setTextAlign(Paint.Align.CENTER);
                textBold.setTextSize(10.5f);
                textBold.setColor(labelNum >= 6 ? vfdRed : mutedTxt);
                canvas.drawText(String.valueOf(labelNum), sx + segW * 0.5f, tBot + 16f, textBold);
            }
        }
        // Etiqueta final "8"
        textBold.setTextAlign(Paint.Align.CENTER);
        textBold.setTextSize(10.5f);
        textBold.setColor(vfdRed);
        canvas.drawText("8", endX - segW * 0.5f, flatBotY + 16f, textBold);
    }

    private void drawSevenSegSpeed(Canvas canvas, float x, float y, float w, float h, CanSensors s,
                                   int panelCol, int frameCol, int vfdGreen, int vfdCyan, int vfdAmber,
                                   int ghostSeg, int mutedTxt) {
        fillPaint.setColor(panelCol);
        tmpRect.set(x, y, x + w, y + h);
        canvas.drawRoundRect(tmpRect, 6f, 6f, fillPaint);
        strokePaint.setColor(frameCol);
        canvas.drawRoundRect(tmpRect, 6f, 6f, strokePaint);

        boolean hasSpd = (s != null && (s.hasValue(CanSensors.TYPE_VEHICLE_SPEED) || s.hasGps));
        int spdInt = Math.max(0, Math.min(999, Math.round(dispSpeed)));

        textBold.setTextAlign(Paint.Align.LEFT);
        textBold.setTextSize(11.5f);
        textBold.setColor(mutedTxt);
        canvas.drawText(I18n.t("VELOCIDAD", "SPEED"), x + 14f, y + 20f, textBold);

        textBold.setTextAlign(Paint.Align.RIGHT);
        textBold.setTextSize(12.5f);
        textBold.setColor(vfdCyan);
        canvas.drawText("km/h", x + w - 14f, y + 20f, textBold);

        // 3 dígitos 7-segmentos procedurales
        float digW = Math.min(58f, (w - 64f) / 3f);
        float digH = Math.min(104f, h - 84f);
        float digGap = 14f;
        float totalW = digW * 3f + digGap * 2f;
        float dx0 = x + (w - totalW) * 0.5f;
        float dy0 = y + 36f;

        int d1 = spdInt / 100;
        int d2 = (spdInt / 10) % 10;
        int d3 = spdInt % 10;

        drawSevenSegDigit(canvas, dx0, dy0, digW, digH, hasSpd && spdInt >= 100 ? d1 : -1, vfdGreen, ghostSeg);
        drawSevenSegDigit(canvas, dx0 + digW + digGap, dy0, digW, digH, hasSpd && spdInt >= 10 ? d2 : -1, vfdGreen, ghostSeg);
        drawSevenSegDigit(canvas, dx0 + (digW + digGap) * 2f, dy0, digW, digH, hasSpd ? d3 : -1, vfdGreen, ghostSeg);

        // Tira clásica iluminada de marchas P R N D S L
        String curGear = (s != null && s.hasValue(CanSensors.TYPE_GEAR_POSITION))
                ? CanSensors.formatGear(s.getValue(CanSensors.TYPE_GEAR_POSITION, 0f)) : "";
        float gy = y + h - 18f;
        float step = (w - 36f) / GEAR_LIST.length;
        textBold.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < GEAR_LIST.length; i++) {
            float gx = x + 18f + step * (i + 0.5f);
            boolean active = GEAR_LIST[i].equals(curGear);
            if (active) {
                tmpRect.set(gx - 15f, gy - 16f, gx + 15f, gy + 6f);
                fillPaint.setColor(vfdAmber);
                canvas.drawRoundRect(tmpRect, 3f, 3f, fillPaint);
                textBold.setTextSize(14f);
                textBold.setColor(nightMode ? Color.rgb(6, 12, 10) : Color.WHITE);
            } else {
                textBold.setTextSize(13f);
                textBold.setColor(ghostSeg);
            }
            canvas.drawText(GEAR_LIST[i], gx, gy, textBold);
        }
    }

    private void drawSevenSegDigit(Canvas canvas, float x, float y, float w, float h,
                                   int digit, int onCol, int offCol) {
        int mask = (digit >= 0 && digit <= 9) ? SEG_MASKS[digit] : 0;
        float t = Math.max(6f, w * 0.16f);
        float skew = w * 0.08f; // Leve inclinación itálica retro
        float midY = y + h * 0.5f;

        // a (arriba)
        drawHSeg(canvas, x + t * 0.7f + skew, y, w - t * 1.4f, t, (mask & 0x01) != 0 ? onCol : offCol);
        // g (centro)
        drawHSeg(canvas, x + t * 0.7f + skew * 0.5f, midY - t * 0.5f, w - t * 1.4f, t, (mask & 0x40) != 0 ? onCol : offCol);
        // d (abajo)
        drawHSeg(canvas, x + t * 0.7f, y + h - t, w - t * 1.4f, t, (mask & 0x08) != 0 ? onCol : offCol);

        // f (izq sup)
        drawVSeg(canvas, x + skew * 0.5f, y + t * 0.7f, t, h * 0.5f - t, skew * 0.5f, (mask & 0x20) != 0 ? onCol : offCol);
        // b (der sup)
        drawVSeg(canvas, x + w - t + skew * 0.5f, y + t * 0.7f, t, h * 0.5f - t, skew * 0.5f, (mask & 0x02) != 0 ? onCol : offCol);
        // e (izq inf)
        drawVSeg(canvas, x, midY + t * 0.3f, t, h * 0.5f - t, skew * 0.5f, (mask & 0x10) != 0 ? onCol : offCol);
        // c (der inf)
        drawVSeg(canvas, x + w - t, midY + t * 0.3f, t, h * 0.5f - t, skew * 0.5f, (mask & 0x04) != 0 ? onCol : offCol);
    }

    private void drawHSeg(Canvas canvas, float x, float y, float w, float t, int col) {
        fillPaint.setColor(col);
        tmpPath.reset();
        tmpPath.moveTo(x, y + t * 0.5f);
        tmpPath.lineTo(x + t * 0.45f, y);
        tmpPath.lineTo(x + w - t * 0.45f, y);
        tmpPath.lineTo(x + w, y + t * 0.5f);
        tmpPath.lineTo(x + w - t * 0.45f, y + t);
        tmpPath.lineTo(x + t * 0.45f, y + t);
        tmpPath.close();
        canvas.drawPath(tmpPath, fillPaint);
    }

    private void drawVSeg(Canvas canvas, float x, float y, float t, float h, float skewTop, int col) {
        fillPaint.setColor(col);
        tmpPath.reset();
        tmpPath.moveTo(x + skewTop + t * 0.5f, y);
        tmpPath.lineTo(x + skewTop + t, y + t * 0.45f);
        tmpPath.lineTo(x + t, y + h - t * 0.45f);
        tmpPath.lineTo(x + t * 0.5f, y + h);
        tmpPath.lineTo(x, y + h - t * 0.45f);
        tmpPath.lineTo(x + skewTop, y + t * 0.45f);
        tmpPath.close();
        canvas.drawPath(tmpPath, fillPaint);
    }

    private void drawLowerGaugeBank(Canvas canvas, float x, float y, float w, float h, CanSensors s,
                                    int panelCol, int frameCol, int vfdGreen, int vfdCyan, int vfdAmber,
                                    int vfdRed, int ghostSeg, int mutedTxt) {
        float gap = 10f;
        float barModW = w * 0.165f;
        float rightModW = w - (barModW * 3f + gap * 3f);

        boolean hasCool = (s != null && s.hasValue(CanSensors.TYPE_ENGINE_COOLANT_TEMPERATURE));
        drawVerticalVfdBar(canvas, x, y, barModW, h, I18n.t("REFRIG.", "COOL"),
                hasCool ? String.format(Locale.US, "%.0f°C", dispCoolant) : "---",
                hasCool ? clamp01((dispCoolant - 50f) / 80f) : 0f,
                7, 8, panelCol, frameCol, vfdGreen, vfdAmber, vfdRed, ghostSeg, mutedTxt);

        boolean hasOilT = (s != null && s.hasValue(CanSensors.TYPE_ENGINE_OIL_TEMPERATURE));
        drawVerticalVfdBar(canvas, x + (barModW + gap), y, barModW, h, I18n.t("ACEITE", "OIL °C"),
                hasOilT ? String.format(Locale.US, "%.0f°C", dispOilTemp) : "---",
                hasOilT ? clamp01((dispOilTemp - 50f) / 100f) : 0f,
                7, 8, panelCol, frameCol, vfdGreen, vfdAmber, vfdRed, ghostSeg, mutedTxt);

        boolean hasOilP = (s != null && s.hasValue(CanSensors.TYPE_ENGINE_OIL_PRESSURE));
        float oilPsi = hasOilP ? s.getValue(CanSensors.TYPE_ENGINE_OIL_PRESSURE, 0f) * 145.04f : 0f;
        drawVerticalVfdBar(canvas, x + (barModW + gap) * 2f, y, barModW, h, I18n.t("PRES. AC", "OIL PSI"),
                hasOilP ? String.format(Locale.US, "%.0f", oilPsi) : "---",
                hasOilP ? clamp01(oilPsi / 90f) : 0f,
                8, 9, panelCol, frameCol, vfdCyan, vfdAmber, vfdRed, ghostSeg, mutedTxt);

        // Módulo 4: 3 barras horizontales VFD (Acelerador, Consumo, Eco)
        float mx = x + (barModW + gap) * 3f;
        fillPaint.setColor(panelCol);
        tmpRect.set(mx, y, mx + rightModW, y + h);
        canvas.drawRoundRect(tmpRect, 6f, 6f, fillPaint);
        strokePaint.setColor(frameCol);
        canvas.drawRoundRect(tmpRect, 6f, 6f, strokePaint);

        float thr = (s != null && s.hasValue(CanSensors.TYPE_ACCELERATOR_PEDAL_POSITION))
                ? Math.min(100f, s.getValue(CanSensors.TYPE_ACCELERATOR_PEDAL_POSITION, 0f)) : 0f;
        boolean hasThr = (s != null && s.hasValue(CanSensors.TYPE_ACCELERATOR_PEDAL_POSITION));

        float avg = (s != null && s.hasValue(CanSensors.TYPE_AVERAGE_OF_FUEL_CONSUMPTION))
                ? s.getValue(CanSensors.TYPE_AVERAGE_OF_FUEL_CONSUMPTION, 0f) : 0f;
        boolean hasAvg = (avg > 0f && avg < 400f);

        float eco = (s != null && s.hasValue(CanSensors.TYPE_ECO_MODE))
                ? s.getValue(CanSensors.TYPE_ECO_MODE, 0f) : 0f;
        boolean hasEco = (s != null && s.hasValue(CanSensors.TYPE_ECO_MODE));

        float rowH = h / 3f;
        drawHorizontalVfdSegBar(canvas, mx + 12f, y + 10f, rightModW - 24f, rowH - 12f,
                I18n.t("ACELERADOR", "THROTTLE"),
                hasThr ? String.format(Locale.US, "%.0f%%", thr) : "---",
                hasThr ? clamp01(thr / 100f) : 0f, vfdAmber, ghostSeg, mutedTxt);
        drawHorizontalVfdSegBar(canvas, mx + 12f, y + rowH + 6f, rightModW - 24f, rowH - 12f,
                I18n.t("CONSUMO", "FUEL ECON"),
                hasAvg ? String.format(Locale.US, "%.1f km/L", avg) : "---",
                hasAvg ? clamp01(avg / 20f) : 0f, vfdGreen, ghostSeg, mutedTxt);
        drawHorizontalVfdSegBar(canvas, mx + 12f, y + rowH * 2f + 2f, rightModW - 24f, rowH - 12f,
                "ECO SCORE",
                hasEco ? String.format(Locale.US, "%.0f/100", eco) : "---",
                hasEco ? clamp01(eco / 100f) : 0f, vfdCyan, ghostSeg, mutedTxt);
    }

    private void drawVerticalVfdBar(Canvas canvas, float x, float y, float w, float h,
                                    String label, String valStr, float frac,
                                    int amberIdx, int redIdx,
                                    int panelCol, int frameCol, int baseCol, int amberCol, int redCol,
                                    int ghostSeg, int mutedTxt) {
        fillPaint.setColor(panelCol);
        tmpRect.set(x, y, x + w, y + h);
        canvas.drawRoundRect(tmpRect, 6f, 6f, fillPaint);
        strokePaint.setColor(frameCol);
        canvas.drawRoundRect(tmpRect, 6f, 6f, strokePaint);

        textBold.setTextAlign(Paint.Align.CENTER);
        textBold.setTextSize(10.5f);
        textBold.setColor(mutedTxt);
        canvas.drawText(label, x + w * 0.5f, y + 18f, textBold);

        int segs = 10;
        float topY = y + 26f;
        float botY = y + h - 26f;
        float gap = 3f;
        float segH = (botY - topY - gap * (segs - 1)) / segs;
        float barW = Math.min(48f, w - 34f);
        float barX = x + (w - barW) * 0.5f;

        for (int i = 0; i < segs; i++) {
            float sy = botY - (i + 1) * segH - i * gap;
            boolean lit = ((i + 0.5f) / segs) <= frac;
            int col = (i >= redIdx) ? redCol : (i >= amberIdx ? amberCol : baseCol);
            fillPaint.setColor(lit ? col : ghostSeg);
            canvas.drawRect(barX, sy, barX + barW, sy + segH, fillPaint);
        }

        textMono.setTextAlign(Paint.Align.CENTER);
        textMono.setTextSize(13f);
        textMono.setColor(frac >= (redIdx / (float) segs) ? redCol : baseCol);
        canvas.drawText(valStr, x + w * 0.5f, y + h - 8f, textMono);
    }

    private void drawHorizontalVfdSegBar(Canvas canvas, float x, float y, float w, float h,
                                         String label, String valStr, float frac,
                                         int onCol, int ghostSeg, int mutedTxt) {
        textBold.setTextAlign(Paint.Align.LEFT);
        textBold.setTextSize(10f);
        textBold.setColor(mutedTxt);
        canvas.drawText(label, x, y + 9f, textBold);

        textMono.setTextAlign(Paint.Align.RIGHT);
        textMono.setTextSize(11.5f);
        textMono.setColor(onCol);
        canvas.drawText(valStr, x + w, y + 9f, textMono);

        int segs = 18;
        float segGap = 3f;
        float segW = (w - segGap * (segs - 1)) / segs;
        float by = y + 14f;
        float bh = Math.max(8f, h - 14f);
        for (int i = 0; i < segs; i++) {
            boolean lit = ((i + 0.5f) / segs) <= frac;
            fillPaint.setColor(lit ? onCol : ghostSeg);
            canvas.drawRect(x + i * (segW + segGap), by, x + i * (segW + segGap) + segW, by + bh, fillPaint);
        }
    }

    private void drawRetroBottomStrip(Canvas canvas, float w, float h, float topY, CanSensors s,
                                      int vfdGreen, int vfdAmber, int vfdRed, int mutedTxt) {
        fillPaint.setColor(nightMode ? Color.rgb(6, 14, 11) : Color.rgb(206, 218, 214));
        canvas.drawRect(0f, topY, w, h, fillPaint);
        fillPaint.setColor(vfdGreen);
        canvas.drawRect(0f, topY, w, topY + 1.4f, fillPaint);

        String odo = (s != null && s.hasValue(CanSensors.TYPE_DISTANCETOTALIZER))
                ? String.format(Locale.US, "ODO %.0fkm", s.getValue(CanSensors.TYPE_DISTANCETOTALIZER, 0f)) : "ODO ---";
        String dte = (s != null && s.hasValue(CanSensors.TYPE_DISTANCE_TO_EMPTY)
                && s.getValue(CanSensors.TYPE_DISTANCE_TO_EMPTY, 0f) < 6553f)
                ? String.format(Locale.US, "DTE %.0fkm", s.getValue(CanSensors.TYPE_DISTANCE_TO_EMPTY, 0f)) : "DTE ---";
        String steer = (s != null && s.hasValue(CanSensors.TYPE_STEERING_ANGLE))
                ? String.format(Locale.US, "STR %.0f°", s.getValue(CanSensors.TYPE_STEERING_ANGLE, 0f)) : "STR ---";

        float minTpms = getLowestTpms(s);
        String tpmsStr = (minTpms > 0.1f) ? String.format(Locale.US, "TPMS %.1f", minTpms) : "TPMS ---";

        textMono.setTextAlign(Paint.Align.LEFT);
        textMono.setTextSize(12f);
        textMono.setColor(mutedTxt);
        canvas.drawText(odo + "  |  " + dte + "  |  " + steer + "  |  " + tpmsStr, 14f, topY + 22f, textMono);

        float lx = w - 14f;
        textBold.setTextAlign(Paint.Align.RIGHT);
        textBold.setTextSize(11f);
        if (s != null) {
            if (s.isHandBrakeOn()) {
                textBold.setColor(vfdRed);
                canvas.drawText("PARK", lx, topY + 22f, textBold);
                lx -= 52f;
            }
            if (s.isFuelLow()) {
                textBold.setColor(vfdAmber);
                canvas.drawText("FUEL", lx, topY + 22f, textBold);
                lx -= 52f;
            }
            if (s.isHeadlightsOn()) {
                textBold.setColor(vfdGreen);
                canvas.drawText(I18n.t("LUZ", "LIGHTS"), lx, topY + 22f, textBold);
            }
        }
    }

    private float getLowestTpms(CanSensors s) {
        if (s == null) return 0f;
        int[] types = new int[] {
            CanSensors.TYPE_TIRE_PRESSURE_DATA_FL,
            CanSensors.TYPE_TIRE_PRESSURE_DATA_FR,
            CanSensors.TYPE_TIRE_PRESSURE_DATA_RL,
            CanSensors.TYPE_TIRE_PRESSURE_DATA_RR
        };
        float best = Float.MAX_VALUE;
        for (int i = 0; i < types.length; i++) {
            if (s.hasValue(types[i])) {
                float p = s.getValue(types[i], 0f);
                if (p > 0.1f && p < best) best = p;
            }
        }
        return best == Float.MAX_VALUE ? 0f : best;
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }
}
