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
 * Vista "Enhanced" estilo Nissan 2025 (Pathfinder R53 / Ariya / Murano):
 *  - Arcos laterales en forma de paréntesis luminosos (izq: Velocidad 0..240 km/h,
 *    der: Tacómetro 0..8 x1000 RPM con zona roja) con resplandor Andon.
 *  - Escenario central abierto con silueta minimalista de la Pathfinder R52,
 *    giro de ruedas en vivo, micro-etiquetas TPMS en las 4 esquinas, marcha grande
 *    y línea de horizonte con perspectiva sutil.
 *  - Barra inferior integrada con 6 métricas críticas sin cajas pesadas.
 */
public class EnhancedClusterView extends View {

    private boolean nightMode = true;
    private CanSensors sensors;
    private long blinkTick = 0;

    private float dispSpeed = 0f;
    private float dispRpm   = 0f;
    private float dispSteer = 0f;

    private final RectF leftArcRect  = new RectF();
    private final RectF rightArcRect = new RectF();
    private final RectF tmpRect      = new RectF();
    private final Path tmpPath       = new Path();

    private final Paint bgPaint        = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint kumikoPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint horizonPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint      = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activeArcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint redArcPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint      = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bigNumPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint unitPaint      = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint titlePaint     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gearPaint      = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint smallMonoPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint carFillPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint carEdgePaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wheelPaint     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wheelRimPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dividerPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint alertPaint     = new Paint(Paint.ANTI_ALIAS_FLAG);

    public EnhancedClusterView(Context ctx) {
        super(ctx);
        initPaints();
    }

    private void initPaints() {
        bgPaint.setStyle(Paint.Style.FILL);
        kumikoPaint.setStyle(Paint.Style.STROKE);
        kumikoPaint.setStrokeWidth(1.0f);

        horizonPaint.setStyle(Paint.Style.STROKE);
        horizonPaint.setStrokeWidth(1.6f);

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeCap(Paint.Cap.BUTT);

        glowPaint.setStyle(Paint.Style.STROKE);
        glowPaint.setStrokeCap(Paint.Cap.BUTT);

        activeArcPaint.setStyle(Paint.Style.STROKE);
        activeArcPaint.setStrokeCap(Paint.Cap.BUTT);

        redArcPaint.setStyle(Paint.Style.STROKE);
        redArcPaint.setStrokeCap(Paint.Cap.BUTT);

        tickPaint.setStyle(Paint.Style.STROKE);
        tickPaint.setStrokeWidth(1.6f);

        bigNumPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        unitPaint.setTypeface(Typeface.SANS_SERIF);
        titlePaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        gearPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        smallMonoPaint.setTypeface(Typeface.MONOSPACE);

        carFillPaint.setStyle(Paint.Style.FILL);
        carEdgePaint.setStyle(Paint.Style.STROKE);
        carEdgePaint.setStrokeWidth(2.0f);

        wheelPaint.setStyle(Paint.Style.FILL);
        wheelRimPaint.setStyle(Paint.Style.STROKE);
        wheelRimPaint.setStrokeWidth(2.0f);

        dividerPaint.setStyle(Paint.Style.STROKE);
        dividerPaint.setStrokeWidth(1.2f);

        alertPaint.setStyle(Paint.Style.FILL);
    }

    public void setNightMode(boolean night) {
        if (this.nightMode != night) {
            this.nightMode = night;
            updateShaders();
            invalidate();
        }
    }

    public void updateFromSensors(CanSensors s) {
        this.sensors = s;
        this.blinkTick++;
        if (s != null) {
            float targetSpd = s.hasValue(CanSensors.TYPE_VEHICLE_SPEED)
                    ? s.getValue(CanSensors.TYPE_VEHICLE_SPEED, 0f)
                    : (s.hasGps ? s.gpsSpeedKmh : 0f);
            float targetRpm = s.hasValue(CanSensors.TYPE_ENGINE_RPM)
                    ? s.getValue(CanSensors.TYPE_ENGINE_RPM, 0f) : 0f;
            float targetStr = s.hasValue(CanSensors.TYPE_STEERING_ANGLE)
                    ? s.getValue(CanSensors.TYPE_STEERING_ANGLE, 0f) : 0f;

            dispSpeed += (targetSpd - dispSpeed) * 0.28f;
            dispRpm   += (targetRpm - dispRpm) * 0.28f;
            dispSteer += (targetStr - dispSteer) * 0.25f;
        }
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float mainH = h - 62f;
        float r = Math.min(w * 0.29f, mainH * 0.62f);

        // Arco izquierdo (paréntesis abierto a la derecha)
        float lcx = w * 0.285f;
        float cy  = mainH * 0.51f;
        leftArcRect.set(lcx - r, cy - r, lcx + r, cy + r);

        // Arco derecho (paréntesis abierto a la izquierda)
        float rcx = w * 0.715f;
        rightArcRect.set(rcx - r, cy - r, rcx + r, cy + r);

        trackPaint.setStrokeWidth(11f);
        glowPaint.setStrokeWidth(22f);
        activeArcPaint.setStrokeWidth(11f);
        redArcPaint.setStrokeWidth(11f);

        bigNumPaint.setTextSize(48f);
        unitPaint.setTextSize(13f);
        titlePaint.setTextSize(11.5f);
        gearPaint.setTextSize(28f);
        smallMonoPaint.setTextSize(12f);

        updateShaders();
    }

    private void updateShaders() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (nightMode) {
            bgPaint.setShader(new LinearGradient(
                    0, 0, 0, h,
                    new int[] { Color.rgb(6, 9, 14), Color.rgb(10, 16, 24), Color.rgb(5, 7, 11) },
                    new float[] { 0f, 0.52f, 1f },
                    Shader.TileMode.CLAMP));
        } else {
            bgPaint.setShader(new LinearGradient(
                    0, 0, 0, h,
                    new int[] { Color.rgb(236, 241, 247), Color.rgb(246, 249, 253), Color.rgb(228, 234, 242) },
                    new float[] { 0f, 0.52f, 1f },
                    Shader.TileMode.CLAMP));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float mainH = h - 62f;
        CanSensors s = this.sensors;

        int mainTxt  = nightMode ? Color.rgb(244, 248, 255) : Color.rgb(16, 24, 34);
        int mutedTxt = nightMode ? Color.rgb(122, 144, 168) : Color.rgb(88, 102, 120);
        int cyan     = nightMode ? Color.rgb(56, 212, 255)  : Color.rgb(0, 134, 178);
        int copper   = nightMode ? Color.rgb(232, 126, 58)  : Color.rgb(198, 92, 30);
        int red      = nightMode ? Color.rgb(236, 60, 54)   : Color.rgb(208, 38, 38);
        int green    = nightMode ? Color.rgb(56, 214, 132)  : Color.rgb(24, 152, 84);

        // 1. Fondo y textura geométrica Kumiko ultra-sutil
        canvas.drawRect(0, 0, w, h, bgPaint);
        kumikoPaint.setColor(nightMode ? Color.argb(14, 120, 180, 220) : Color.argb(18, 80, 110, 145));
        for (int x = -h; x < w + h; x += 48) {
            canvas.drawLine(x, 0, x + mainH * 0.5f, mainH, kumikoPaint);
            canvas.drawLine(x, mainH, x + mainH * 0.5f, 0, kumikoPaint);
        }

        // 2. Líneas de perspectiva "Horizon" en el escenario central
        horizonPaint.setColor(nightMode ? Color.argb(72, 56, 212, 255) : Color.argb(72, 0, 134, 178));
        float cx = w * 0.5f;
        canvas.drawLine(cx - 88f, mainH - 12f, cx - 36f, 68f, horizonPaint);
        canvas.drawLine(cx + 88f, mainH - 12f, cx + 36f, 68f, horizonPaint);

        // 3. Arco Izquierdo — VELOCIDAD (de abajo 132° hacia arriba 228°, sweep = +96°)
        float spdFrac = Math.max(0f, Math.min(1f, dispSpeed / 240f));
        boolean hasSpd = s != null && (s.hasValue(CanSensors.TYPE_VEHICLE_SPEED) || s.hasGps);

        trackPaint.setColor(nightMode ? Color.rgb(20, 30, 42) : Color.rgb(206, 216, 228));
        glowPaint.setColor(nightMode ? Color.argb(46, 56, 212, 255) : Color.argb(34, 0, 134, 178));
        activeArcPaint.setColor(cyan);

        canvas.drawArc(leftArcRect, 126f, 108f, false, trackPaint);
        if (hasSpd && spdFrac > 0.005f) {
            canvas.drawArc(leftArcRect, 126f, 108f * spdFrac, false, glowPaint);
            canvas.drawArc(leftArcRect, 126f, 108f * spdFrac, false, activeArcPaint);
        }

        // Lectura digital grande izquierda (Velocidad)
        float lTextX = w * 0.165f;
        float midY   = mainH * 0.52f;
        titlePaint.setTextAlign(Paint.Align.CENTER);
        titlePaint.setColor(copper);
        canvas.drawText(I18n.t("VELOCIDAD", "SPEED"), lTextX, midY - 46f, titlePaint);

        bigNumPaint.setTextAlign(Paint.Align.CENTER);
        bigNumPaint.setColor(mainTxt);
        canvas.drawText(hasSpd ? String.format(Locale.US, "%.0f", dispSpeed) : "---",
                lTextX, midY + 12f, bigNumPaint);

        unitPaint.setTextAlign(Paint.Align.CENTER);
        unitPaint.setColor(mutedTxt);
        canvas.drawText("km/h", lTextX, midY + 34f, unitPaint);

        if (s != null && s.hasGps) {
            smallMonoPaint.setTextAlign(Paint.Align.CENTER);
            smallMonoPaint.setColor(cyan);
            canvas.drawText(String.format(Locale.US, "GPS %.0f km/h", s.gpsSpeedKmh),
                    lTextX, midY + 56f, smallMonoPaint);
        }

        // 4. Arco Derecho — TACÓMETRO (de abajo 54° hacia arriba -54°, sweep = -108°)
        float rpmFrac = Math.max(0f, Math.min(1f, dispRpm / 8000f));
        boolean hasRpm = s != null && s.hasValue(CanSensors.TYPE_ENGINE_RPM);

        canvas.drawArc(rightArcRect, 54f, -108f, false, trackPaint);
        // Zona roja superior (6500..8000 RPM)
        redArcPaint.setColor(red);
        canvas.drawArc(rightArcRect, -33.75f, -20.25f, false, redArcPaint);

        if (hasRpm && rpmFrac > 0.005f) {
            int rpmCol = (dispRpm >= 6500f) ? red : (dispRpm >= 4800f ? copper : cyan);
            glowPaint.setColor(Color.argb(46, Color.red(rpmCol), Color.green(rpmCol), Color.blue(rpmCol)));
            activeArcPaint.setColor(rpmCol);
            canvas.drawArc(rightArcRect, 54f, -108f * rpmFrac, false, glowPaint);
            canvas.drawArc(rightArcRect, 54f, -108f * rpmFrac, false, activeArcPaint);
        }

        // Lectura digital grande derecha (RPM)
        float rTextX = w * 0.835f;
        titlePaint.setColor(copper);
        canvas.drawText(I18n.t("MOTOR", "ENGINE"), rTextX, midY - 46f, titlePaint);

        bigNumPaint.setColor(mainTxt);
        canvas.drawText(hasRpm ? String.format(Locale.US, "%.0f", dispRpm) : "---",
                rTextX, midY + 12f, bigNumPaint);

        unitPaint.setColor(mutedTxt);
        canvas.drawText("RPM", rTextX, midY + 34f, unitPaint);

        if (s != null && s.hasValue(CanSensors.TYPE_EFFECTIVE_TORQUE)) {
            smallMonoPaint.setTextAlign(Paint.Align.CENTER);
            smallMonoPaint.setColor(copper);
            canvas.drawText(String.format(Locale.US, "%.0f N·m", s.getValue(CanSensors.TYPE_EFFECTIVE_TORQUE, 0f)),
                    rTextX, midY + 56f, smallMonoPaint);
        }

        // 5. Escenario Central: Marcha + Silueta Pathfinder R52 con ruedas y micro-TPMS
        String gearTxt = "--";
        String gearRaw = "";
        if (s != null && s.hasValue(CanSensors.TYPE_GEAR_POSITION)) {
            float g = s.getValue(CanSensors.TYPE_GEAR_POSITION, 0f);
            gearTxt = CanSensors.formatGear(g);
            gearRaw = "CAN:" + Math.round(g);
        }
        gearPaint.setTextAlign(Paint.Align.CENTER);
        gearPaint.setColor(copper);
        canvas.drawText(gearTxt, cx, 36f, gearPaint);
        if (gearRaw.length() > 0) {
            smallMonoPaint.setTextAlign(Paint.Align.CENTER);
            smallMonoPaint.setColor(mutedTxt);
            canvas.drawText(gearRaw, cx, 52f, smallMonoPaint);
        }

        // Silueta mini SUV en el centro
        float carW = 68f;
        float carH = 148f;
        float carCy = mainH * 0.54f;
        float carL = cx - carW * 0.5f;
        float carR = cx + carW * 0.5f;
        float carT = carCy - carH * 0.5f;
        float carB = carCy + carH * 0.5f;

        float wheelTurn = Math.max(-30f, Math.min(30f, dispSteer / 16.0f));
        drawMiniWheel(canvas, carL - 5f, carT + 30f, 11f, 26f, wheelTurn, cyan);
        drawMiniWheel(canvas, carR + 5f, carT + 30f, 11f, 26f, wheelTurn, cyan);
        drawMiniWheel(canvas, carL - 5f, carB - 30f, 11f, 26f, 0f,        cyan);
        drawMiniWheel(canvas, carR + 5f, carB - 30f, 11f, 26f, 0f,        cyan);

        carFillPaint.setColor(nightMode ? Color.rgb(16, 24, 36) : Color.rgb(206, 216, 230));
        carEdgePaint.setColor(cyan);
        tmpRect.set(carL, carT, carR, carB);
        canvas.drawRoundRect(tmpRect, 18f, 18f, carFillPaint);
        canvas.drawRoundRect(tmpRect, 18f, 18f, carEdgePaint);

        // Techo/parabrisas sutil
        carFillPaint.setColor(nightMode ? Color.rgb(10, 16, 26) : Color.rgb(154, 172, 194));
        tmpRect.set(carL + 10f, carT + 34f, carR - 10f, carB - 28f);
        canvas.drawRoundRect(tmpRect, 8f, 8f, carFillPaint);

        // Micro-etiquetas TPMS al lado de cada llanta
        drawMicroTpms(canvas, carL - 16f, carT + 34f, s, CanSensors.TYPE_TIRE_PRESSURE_DATA_FL, Paint.Align.RIGHT, green, copper, mutedTxt);
        drawMicroTpms(canvas, carR + 16f, carT + 34f, s, CanSensors.TYPE_TIRE_PRESSURE_DATA_FR, Paint.Align.LEFT,  green, copper, mutedTxt);
        drawMicroTpms(canvas, carL - 16f, carB - 24f, s, CanSensors.TYPE_TIRE_PRESSURE_DATA_RL, Paint.Align.RIGHT, green, copper, mutedTxt);
        drawMicroTpms(canvas, carR + 16f, carB - 24f, s, CanSensors.TYPE_TIRE_PRESSURE_DATA_RR, Paint.Align.LEFT,  green, copper, mutedTxt);

        // Odómetro y DTE debajo de la silueta
        smallMonoPaint.setTextAlign(Paint.Align.CENTER);
        smallMonoPaint.setColor(mutedTxt);
        String odoStr = (s != null && s.hasValue(CanSensors.TYPE_DISTANCETOTALIZER))
                ? String.format(Locale.US, "%.0f km", s.getValue(CanSensors.TYPE_DISTANCETOTALIZER, 0f)) : "--- km";
        String dteStr = (s != null && s.hasValue(CanSensors.TYPE_DISTANCE_TO_EMPTY))
                ? String.format(Locale.US, "DTE %.0f km", s.getValue(CanSensors.TYPE_DISTANCE_TO_EMPTY, 0f)) : "DTE ---";
        canvas.drawText(odoStr + "   |   " + dteStr, cx, carB + 26f, smallMonoPaint);

        // 6. Barra inferior minimalista Horizon (6 métricas vitales separadas por líneas finas)
        dividerPaint.setColor(nightMode ? Color.argb(120, 42, 58, 78) : Color.argb(140, 162, 176, 194));
        canvas.drawLine(14f, mainH, w - 14f, mainH, dividerPaint);

        String[] labels = new String[] {
            I18n.t("REFRIG.", "COOLANT"),
            I18n.t("ACEITE °C", "OIL TEMP"),
            I18n.t("PRES. ACEITE", "OIL PRESS."),
            I18n.t("ACELERADOR", "THROTTLE"),
            I18n.t("VOLANTE", "STEERING"),
            I18n.t("CONSUMO", "FUEL ECON")
        };
        String[] vals   = new String[] { "---", "---", "---", "---", "---", "---" };
        int[] cols      = new int[] { mainTxt, mainTxt, mainTxt, mainTxt, mainTxt, mainTxt };

        if (s != null) {
            if (s.hasValue(CanSensors.TYPE_ENGINE_COOLANT_TEMPERATURE)) {
                float c = s.getValue(CanSensors.TYPE_ENGINE_COOLANT_TEMPERATURE, 0f);
                vals[0] = String.format(Locale.US, "%.0f °C", c);
                cols[0] = (c >= 108f) ? red : (c >= 100f ? copper : (c < 50f ? cyan : green));
            }
            if (s.hasValue(CanSensors.TYPE_ENGINE_OIL_TEMPERATURE)) {
                float o = s.getValue(CanSensors.TYPE_ENGINE_OIL_TEMPERATURE, 0f);
                vals[1] = String.format(Locale.US, "%.0f °C", o);
                cols[1] = (o >= 122f) ? red : (o >= 112f ? copper : green);
            }
            if (s.hasValue(CanSensors.TYPE_ENGINE_OIL_PRESSURE)) {
                float psi = s.getValue(CanSensors.TYPE_ENGINE_OIL_PRESSURE, 0f) * 145.04f;
                vals[2] = String.format(Locale.US, "%.0f PSI", psi);
                cols[2] = cyan;
            }
            if (s.hasValue(CanSensors.TYPE_ACCELERATOR_PEDAL_POSITION)) {
                float acc = Math.min(100f, s.getValue(CanSensors.TYPE_ACCELERATOR_PEDAL_POSITION, 0f));
                vals[3] = String.format(Locale.US, "%.0f %%", acc);
                cols[3] = acc > 70f ? copper : mainTxt;
            }
            if (s.hasValue(CanSensors.TYPE_STEERING_ANGLE)) {
                float ang = s.getValue(CanSensors.TYPE_STEERING_ANGLE, 0f);
                String dir = ang > 2f ? I18n.t("D", "R") : (ang < -2f ? I18n.t("I", "L") : "");
                vals[4] = String.format(Locale.US, "%.0f° %s", Math.abs(ang), dir).trim();
            }
            if (s.hasValue(CanSensors.TYPE_AVERAGE_OF_FUEL_CONSUMPTION)) {
                float avg = s.getValue(CanSensors.TYPE_AVERAGE_OF_FUEL_CONSUMPTION, 0f);
                vals[5] = (avg > 0f && avg < 400f) ? String.format(Locale.US, "%.1f km/L", avg) : "--- km/L";
                cols[5] = green;
            }
        }

        float cellW = w / 6.0f;
        for (int i = 0; i < 6; i++) {
            float cellCx = cellW * (i + 0.5f);
            if (i > 0) {
                canvas.drawLine(cellW * i, mainH + 10f, cellW * i, h - 10f, dividerPaint);
            }
            titlePaint.setTextAlign(Paint.Align.CENTER);
            titlePaint.setColor(mutedTxt);
            canvas.drawText(labels[i], cellCx, mainH + 22f, titlePaint);

            smallMonoPaint.setTextAlign(Paint.Align.CENTER);
            smallMonoPaint.setTextSize(15f);
            smallMonoPaint.setColor(cols[i]);
            canvas.drawText(vals[i], cellCx, mainH + 46f, smallMonoPaint);
            smallMonoPaint.setTextSize(12f);
        }
    }

    private void drawMiniWheel(Canvas canvas, float wx, float wy, float tw, float th, float angle, int rimColor) {
        canvas.save();
        canvas.rotate(angle, wx, wy);
        wheelPaint.setColor(nightMode ? Color.rgb(12, 16, 22) : Color.rgb(42, 50, 62));
        wheelRimPaint.setColor(rimColor);
        tmpRect.set(wx - tw * 0.5f, wy - th * 0.5f, wx + tw * 0.5f, wy + th * 0.5f);
        canvas.drawRoundRect(tmpRect, 3f, 3f, wheelPaint);
        canvas.drawRoundRect(tmpRect, 3f, 3f, wheelRimPaint);
        canvas.restore();
    }

    private void drawMicroTpms(Canvas canvas, float x, float y, CanSensors s, int type,
                               Paint.Align align, int okCol, int warnCol, int mutedCol) {
        smallMonoPaint.setTextAlign(align);
        if (s != null && s.hasValue(type)) {
            float p = s.getValue(type, 0f);
            if (p > 0.1f) {
                smallMonoPaint.setColor((p < 28f || p > 45f) ? warnCol : okCol);
                canvas.drawText(String.format(Locale.US, "%.1f", p), x, y, smallMonoPaint);
                return;
            }
        }
        smallMonoPaint.setColor(mutedCol);
        canvas.drawText("--", x, y, smallMonoPaint);
    }
}
