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
 *  - Arcos laterales en forma de paréntesis luminosos (izq: Tacómetro 0..8 x1000 RPM con zona roja,
 *    der: Velocidad 0..260 km/h) con resplandor Andon.
 *  - Escenario central abierto con silueta minimalista de la Pathfinder R52,
 *    giro de ruedas en vivo, micro-etiquetas TPMS en las 4 esquinas, marcha grande
 *    y línea de horizonte con perspectiva sutil.
 *  - Barra inferior integrada con 2 medidores analógicos de temperatura (refrigerante C–H,
 *    aceite C–H) y cuadrícula 2×2 de telemetría (presión aceite, acelerador, volante, consumo).
 */
public class EnhancedClusterView extends View implements ClusterSkin {

    private static final float BOTTOM_BAR_H = 98f;

    private boolean nightMode = true;
    private CanSensors sensors;
    private long blinkTick = 0;

    private float dispSpeed   = 0f;
    private float dispRpm     = 0f;
    private float dispSteer   = 0f;
    private float dispCoolant = 50f;
    private float dispOilTemp = 50f;

    private final RectF leftArcRect  = new RectF();
    private final RectF rightArcRect = new RectF();
    private final RectF tmpRect      = new RectF();
    private final RectF miniArcRect  = new RectF();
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
    private final Paint miniTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint miniArcPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint miniGlowPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint miniNeedlePaint= new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint miniHubPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);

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
        tickPaint.setStrokeWidth(1.4f);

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

        miniTrackPaint.setStyle(Paint.Style.STROKE);
        miniTrackPaint.setStrokeCap(Paint.Cap.BUTT);
        miniTrackPaint.setStrokeWidth(5f);

        miniArcPaint.setStyle(Paint.Style.STROKE);
        miniArcPaint.setStrokeCap(Paint.Cap.BUTT);
        miniArcPaint.setStrokeWidth(5f);

        miniGlowPaint.setStyle(Paint.Style.STROKE);
        miniGlowPaint.setStrokeCap(Paint.Cap.BUTT);
        miniGlowPaint.setStrokeWidth(10f);

        miniNeedlePaint.setStyle(Paint.Style.FILL);
        miniHubPaint.setStyle(Paint.Style.FILL);
    }

    @Override
    public View getView() {
        return this;
    }

    @Override
    public String getButtonLabel() {
        return "ENHANCED";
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
            float targetStr = s.hasValue(CanSensors.TYPE_STEERING_ANGLE)
                    ? s.getValue(CanSensors.TYPE_STEERING_ANGLE, 0f) : 0f;
            float targetCool = s.hasValue(CanSensors.TYPE_ENGINE_COOLANT_TEMPERATURE)
                    ? s.getValue(CanSensors.TYPE_ENGINE_COOLANT_TEMPERATURE, 50f) : 50f;
            float targetOil = s.hasValue(CanSensors.TYPE_ENGINE_OIL_TEMPERATURE)
                    ? s.getValue(CanSensors.TYPE_ENGINE_OIL_TEMPERATURE, 50f) : 50f;

            dispSpeed   += (targetSpd - dispSpeed) * 0.28f;
            dispRpm     += (targetRpm - dispRpm) * 0.28f;
            dispSteer   += (targetStr - dispSteer) * 0.25f;
            dispCoolant += (targetCool - dispCoolant) * 0.22f;
            dispOilTemp += (targetOil - dispOilTemp) * 0.22f;
        }
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float mainH = h - BOTTOM_BAR_H;
        float r = Math.min(w * 0.29f, mainH * 0.60f);

        // Arco izquierdo (paréntesis abierto a la derecha — Tacómetro)
        float lcx = w * 0.285f;
        float cy  = mainH * 0.51f;
        leftArcRect.set(lcx - r, cy - r, lcx + r, cy + r);

        // Arco derecho (paréntesis abierto a la izquierda — Velocímetro)
        float rcx = w * 0.715f;
        rightArcRect.set(rcx - r, cy - r, rcx + r, cy + r);

        trackPaint.setStrokeWidth(11f);
        glowPaint.setStrokeWidth(22f);
        activeArcPaint.setStrokeWidth(11f);
        redArcPaint.setStrokeWidth(11f);

        bigNumPaint.setTextSize(46f);
        unitPaint.setTextSize(13f);
        titlePaint.setTextSize(11f);
        gearPaint.setTextSize(26f);
        smallMonoPaint.setTextSize(11.5f);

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

        float mainH = h - BOTTOM_BAR_H;
        CanSensors s = this.sensors;

        int mainTxt  = nightMode ? Color.rgb(244, 248, 255) : Color.rgb(16, 24, 34);
        int mutedTxt = nightMode ? Color.rgb(122, 144, 168) : Color.rgb(88, 102, 120);
        int cyan     = nightMode ? Color.rgb(56, 212, 255)  : Color.rgb(0, 134, 178);
        int copper   = nightMode ? Color.rgb(232, 126, 58)  : Color.rgb(198, 92, 30);
        int red      = nightMode ? Color.rgb(236, 60, 54)   : Color.rgb(208, 38, 38);
        int green    = nightMode ? Color.rgb(56, 214, 132)  : Color.rgb(24, 152, 84);
        int amber    = nightMode ? Color.rgb(246, 174, 46)  : Color.rgb(204, 122, 14);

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
        canvas.drawLine(cx - 86f, mainH - 10f, cx - 36f, 64f, horizonPaint);
        canvas.drawLine(cx + 86f, mainH - 10f, cx + 36f, 64f, horizonPaint);

        trackPaint.setColor(nightMode ? Color.rgb(20, 30, 42) : Color.rgb(206, 216, 228));
        float midY = mainH * 0.52f;

        // 3. Arco Izquierdo — TACÓMETRO (0..8000 RPM, de 126° hacia arriba +108° hasta 234°)
        float rpmFrac = Math.max(0f, Math.min(1f, dispRpm / 8000f));
        boolean hasRpm = s != null && s.hasEffectiveRpm();

        canvas.drawArc(leftArcRect, 126f, 108f, false, trackPaint);
        // Zona roja superior (6500..8000 RPM -> 213.75°..234°)
        redArcPaint.setColor(red);
        canvas.drawArc(leftArcRect, 213.75f, 20.25f, false, redArcPaint);

        if (hasRpm && rpmFrac > 0.005f) {
            int rpmCol = (dispRpm >= 6500f) ? red : (dispRpm >= 4800f ? copper : cyan);
            glowPaint.setColor(Color.argb(46, Color.red(rpmCol), Color.green(rpmCol), Color.blue(rpmCol)));
            activeArcPaint.setColor(rpmCol);
            canvas.drawArc(leftArcRect, 126f, 108f * rpmFrac, false, glowPaint);
            canvas.drawArc(leftArcRect, 126f, 108f * rpmFrac, false, activeArcPaint);
        }

        // Lectura digital grande izquierda (RPM)
        float lTextX = w * 0.165f;
        titlePaint.setTextAlign(Paint.Align.CENTER);
        titlePaint.setColor(copper);
        canvas.drawText(I18n.t("MOTOR", "ENGINE"), lTextX, midY - 44f, titlePaint);

        bigNumPaint.setTextAlign(Paint.Align.CENTER);
        bigNumPaint.setColor(mainTxt);
        canvas.drawText(hasRpm ? String.format(Locale.US, "%.0f", dispRpm) : "---",
                lTextX, midY + 12f, bigNumPaint);

        unitPaint.setTextAlign(Paint.Align.CENTER);
        unitPaint.setColor(mutedTxt);
        canvas.drawText("RPM", lTextX, midY + 33f, unitPaint);

        if (s != null) {
            boolean hasTrq = s.hasValue(CanSensors.TYPE_EFFECTIVE_TORQUE);
            boolean estRpm = s.isRpmDerived();
            if (hasTrq || estRpm) {
                String rpmNote;
                if (hasTrq && estRpm) {
                    rpmNote = String.format(Locale.US, "%.0f N·m · EST", s.getValue(CanSensors.TYPE_EFFECTIVE_TORQUE, 0f));
                } else if (hasTrq) {
                    rpmNote = String.format(Locale.US, "%.0f N·m", s.getValue(CanSensors.TYPE_EFFECTIVE_TORQUE, 0f));
                } else {
                    rpmNote = "EST";
                }
                smallMonoPaint.setTextAlign(Paint.Align.CENTER);
                smallMonoPaint.setColor(copper);
                canvas.drawText(rpmNote, lTextX, midY + 53f, smallMonoPaint);
            }
        }

        // 4. Arco Derecho — VELOCIDAD (0..260 km/h, de 54° hacia arriba -108° hasta -54°)
        float spdFrac = Math.max(0f, Math.min(1f, dispSpeed / 260f));
        boolean hasSpd = s != null && (s.hasValue(CanSensors.TYPE_VEHICLE_SPEED) || s.hasGps);

        canvas.drawArc(rightArcRect, 54f, -108f, false, trackPaint);
        if (hasSpd && spdFrac > 0.005f) {
            glowPaint.setColor(nightMode ? Color.argb(46, 56, 212, 255) : Color.argb(34, 0, 134, 178));
            activeArcPaint.setColor(cyan);
            canvas.drawArc(rightArcRect, 54f, -108f * spdFrac, false, glowPaint);
            canvas.drawArc(rightArcRect, 54f, -108f * spdFrac, false, activeArcPaint);
        }

        // Lectura digital grande derecha (Velocidad)
        float rTextX = w * 0.835f;
        titlePaint.setColor(copper);
        canvas.drawText(I18n.t("VELOCIDAD", "SPEED"), rTextX, midY - 44f, titlePaint);

        bigNumPaint.setColor(mainTxt);
        canvas.drawText(hasSpd ? String.format(Locale.US, "%.0f", dispSpeed) : "---",
                rTextX, midY + 12f, bigNumPaint);

        unitPaint.setColor(mutedTxt);
        canvas.drawText("km/h", rTextX, midY + 33f, unitPaint);

        if (s != null && s.hasGps) {
            smallMonoPaint.setTextAlign(Paint.Align.CENTER);
            smallMonoPaint.setColor(cyan);
            canvas.drawText(String.format(Locale.US, "GPS %.0f km/h", s.gpsSpeedKmh),
                    rTextX, midY + 53f, smallMonoPaint);
        }

        // 5. Escenario Central: Marcha + Testigos + Silueta Pathfinder R52 con ruedas y micro-TPMS
        String gearTxt = "--";
        String gearRaw = "";
        if (s != null && s.hasValue(CanSensors.TYPE_GEAR_POSITION)) {
            float g = s.getValue(CanSensors.TYPE_GEAR_POSITION, 0f);
            gearTxt = CanSensors.formatGear(g);
            gearRaw = "CAN:" + Math.round(g);
        }
        gearPaint.setTextAlign(Paint.Align.CENTER);
        gearPaint.setColor(copper);
        canvas.drawText(gearTxt, cx, 32f, gearPaint);
        if (gearRaw.length() > 0) {
            smallMonoPaint.setTextAlign(Paint.Align.CENTER);
            smallMonoPaint.setColor(mutedTxt);
            canvas.drawText(gearRaw, cx, 47f, smallMonoPaint);
        }

        // Testigos discretos arriba de la silueta si están activos
        if (s != null) {
            StringBuilder badges = new StringBuilder();
            if (s.isHandBrakeOn()) badges.append("[PARK] ");
            if (s.isFuelLow())     badges.append("[FUEL] ");
            if (s.isHeadlightsOn()) badges.append(I18n.t("[LUZ]", "[LIGHTS]"));
            String bStr = badges.toString().trim();
            if (bStr.length() > 0) {
                smallMonoPaint.setTextAlign(Paint.Align.CENTER);
                smallMonoPaint.setColor(bStr.indexOf("PARK") >= 0 || bStr.indexOf("FUEL") >= 0 ? red : cyan);
                canvas.drawText(bStr, cx, 63f, smallMonoPaint);
            }
        }

        // Silueta mini SUV en el centro
        float carW = 64f;
        float carH = 138f;
        float carCy = mainH * 0.54f;
        float carL = cx - carW * 0.5f;
        float carR = cx + carW * 0.5f;
        float carT = carCy - carH * 0.5f;
        float carB = carCy + carH * 0.5f;

        float wheelTurn = Math.max(-30f, Math.min(30f, dispSteer / 16.0f));
        drawMiniWheel(canvas, carL - 5f, carT + 28f, 10f, 24f, wheelTurn, cyan);
        drawMiniWheel(canvas, carR + 5f, carT + 28f, 10f, 24f, wheelTurn, cyan);
        drawMiniWheel(canvas, carL - 5f, carB - 28f, 10f, 24f, 0f,        cyan);
        drawMiniWheel(canvas, carR + 5f, carB - 28f, 10f, 24f, 0f,        cyan);

        carFillPaint.setColor(nightMode ? Color.rgb(16, 24, 36) : Color.rgb(206, 216, 230));
        carEdgePaint.setColor(cyan);
        tmpRect.set(carL, carT, carR, carB);
        canvas.drawRoundRect(tmpRect, 17f, 17f, carFillPaint);
        canvas.drawRoundRect(tmpRect, 17f, 17f, carEdgePaint);

        // Techo/parabrisas sutil
        carFillPaint.setColor(nightMode ? Color.rgb(10, 16, 26) : Color.rgb(154, 172, 194));
        tmpRect.set(carL + 9f, carT + 31f, carR - 9f, carB - 26f);
        canvas.drawRoundRect(tmpRect, 8f, 8f, carFillPaint);

        // Micro-etiquetas TPMS al lado de cada llanta
        drawMicroTpms(canvas, carL - 15f, carT + 32f, s, CanSensors.TYPE_TIRE_PRESSURE_DATA_FL, Paint.Align.RIGHT, green, copper, mutedTxt);
        drawMicroTpms(canvas, carR + 15f, carT + 32f, s, CanSensors.TYPE_TIRE_PRESSURE_DATA_FR, Paint.Align.LEFT,  green, copper, mutedTxt);
        drawMicroTpms(canvas, carL - 15f, carB - 22f, s, CanSensors.TYPE_TIRE_PRESSURE_DATA_RL, Paint.Align.RIGHT, green, copper, mutedTxt);
        drawMicroTpms(canvas, carR + 15f, carB - 22f, s, CanSensors.TYPE_TIRE_PRESSURE_DATA_RR, Paint.Align.LEFT,  green, copper, mutedTxt);

        // Odómetro y DTE debajo de la silueta
        smallMonoPaint.setTextAlign(Paint.Align.CENTER);
        smallMonoPaint.setColor(mutedTxt);
        String odoStr = (s != null && s.hasValue(CanSensors.TYPE_DISTANCETOTALIZER))
                ? String.format(Locale.US, "%.0f km", s.getValue(CanSensors.TYPE_DISTANCETOTALIZER, 0f)) : "--- km";
        String dteStr = (s != null && s.hasValue(CanSensors.TYPE_DISTANCE_TO_EMPTY))
                ? String.format(Locale.US, "DTE %.0f km", s.getValue(CanSensors.TYPE_DISTANCE_TO_EMPTY, 0f)) : "DTE ---";
        canvas.drawText(odoStr + "   |   " + dteStr, cx, carB + 22f, smallMonoPaint);

        // 6. Barra inferior Horizon: 2 medidores analógicos de temperatura (Refrig, Aceite) + 2x2 telemetría
        dividerPaint.setColor(nightMode ? Color.argb(120, 42, 58, 78) : Color.argb(140, 162, 176, 194));
        canvas.drawLine(10f, mainH, w - 10f, mainH, dividerPaint);

        float dialAreaW = w * 0.46f;
        float dialSlotW = dialAreaW * 0.5f;

        boolean hasCool = s != null && s.hasValue(CanSensors.TYPE_ENGINE_COOLANT_TEMPERATURE);
        boolean hasOil  = s != null && s.hasValue(CanSensors.TYPE_ENGINE_OIL_TEMPERATURE);

        String coolTxt = hasCool
                ? String.format(Locale.US, "%.0f °C", s.getValue(CanSensors.TYPE_ENGINE_COOLANT_TEMPERATURE, 0f))
                : "--- °C";
        String oilTxt  = hasOil
                ? String.format(Locale.US, "%.0f °C", s.getValue(CanSensors.TYPE_ENGINE_OIL_TEMPERATURE, 0f))
                : "--- °C";

        drawBottomMiniDial(canvas, 0f, mainH, dialSlotW, BOTTOM_BAR_H,
                I18n.t("REFRIG.", "COOLANT"), "C", "H",
                dispCoolant, 50f, 130f, 100f, 108f, hasCool, coolTxt,
                cyan, green, amber, red, mutedTxt, mainTxt);

        canvas.drawLine(dialSlotW, mainH + 8f, dialSlotW, h - 8f, dividerPaint);

        drawBottomMiniDial(canvas, dialSlotW, mainH, dialSlotW, BOTTOM_BAR_H,
                I18n.t("ACEITE °C", "OIL TEMP"), "C", "H",
                dispOilTemp, 50f, 150f, 112f, 122f, hasOil, oilTxt,
                cyan, green, amber, red, mutedTxt, mainTxt);

        canvas.drawLine(dialAreaW, mainH + 8f, dialAreaW, h - 8f, dividerPaint);

        // Cuadrícula 2x2 derecha: Presión aceite, Acelerador, Volante, Consumo
        String[] labels = new String[] {
            I18n.t("PRES. ACEITE", "OIL PRESS."),
            I18n.t("ACELERADOR", "THROTTLE"),
            I18n.t("VOLANTE", "STEERING"),
            I18n.t("CONSUMO", "FUEL ECON")
        };
        String[] vals = new String[] { "--- PSI", "--- %", "---°", "--- km/L" };
        int[] cols    = new int[] { mainTxt, mainTxt, mainTxt, mainTxt };

        if (s != null) {
            if (s.hasValue(CanSensors.TYPE_ENGINE_OIL_PRESSURE)) {
                float psi = s.getValue(CanSensors.TYPE_ENGINE_OIL_PRESSURE, 0f) * 145.04f;
                vals[0] = String.format(Locale.US, "%.0f PSI", psi);
                cols[0] = (psi < 10f && dispRpm > 900f) ? red : cyan;
            }
            if (s.hasValue(CanSensors.TYPE_ACCELERATOR_PEDAL_POSITION)) {
                float acc = Math.min(100f, s.getValue(CanSensors.TYPE_ACCELERATOR_PEDAL_POSITION, 0f));
                vals[1] = String.format(Locale.US, "%.0f %%", acc);
                cols[1] = acc > 70f ? copper : mainTxt;
            }
            if (s.hasValue(CanSensors.TYPE_STEERING_ANGLE)) {
                float ang = s.getValue(CanSensors.TYPE_STEERING_ANGLE, 0f);
                String dir = ang > 2f ? I18n.t("D", "R") : (ang < -2f ? I18n.t("I", "L") : "");
                vals[2] = String.format(Locale.US, "%.0f° %s", Math.abs(ang), dir).trim();
            }
            if (s.hasValue(CanSensors.TYPE_AVERAGE_OF_FUEL_CONSUMPTION)) {
                float avg = s.getValue(CanSensors.TYPE_AVERAGE_OF_FUEL_CONSUMPTION, 0f);
                vals[3] = (avg > 0f && avg < 400f) ? String.format(Locale.US, "%.1f km/L", avg) : "--- km/L";
                cols[3] = green;
            }
        }

        float gridW = w - dialAreaW;
        float colW  = gridW * 0.5f;
        float rowH  = BOTTOM_BAR_H * 0.5f;
        canvas.drawLine(dialAreaW + colW, mainH + 8f, dialAreaW + colW, h - 8f, dividerPaint);
        canvas.drawLine(dialAreaW + 8f, mainH + rowH, w - 8f, mainH + rowH, dividerPaint);

        for (int i = 0; i < 4; i++) {
            int row = i / 2;
            int col = i % 2;
            float cellCx = dialAreaW + colW * (col + 0.5f);
            float cellTop = mainH + rowH * row;

            titlePaint.setTextAlign(Paint.Align.CENTER);
            titlePaint.setTextSize(9.5f);
            titlePaint.setColor(mutedTxt);
            canvas.drawText(labels[i], cellCx, cellTop + 17f, titlePaint);

            smallMonoPaint.setTextAlign(Paint.Align.CENTER);
            smallMonoPaint.setTextSize(14f);
            smallMonoPaint.setColor(cols[i]);
            canvas.drawText(vals[i], cellCx, cellTop + 37f, smallMonoPaint);
        }
        titlePaint.setTextSize(11f);
        smallMonoPaint.setTextSize(11.5f);
    }

    private void drawBottomMiniDial(Canvas canvas, float x, float y, float w, float h,
                                    String label, String leftLbl, String rightLbl,
                                    float val, float minV, float maxV,
                                    float warnV, float dangerV,
                                    boolean hasSig, String valText,
                                    int cyan, int green, int amber, int red, int mutedTxt, int mainTxt) {
        float dcx = x + w * 0.5f;
        float dcy = y + h * 0.72f;
        float r   = Math.min(w * 0.36f, (dcy - (y + 18f)) * 0.92f);
        miniArcRect.set(dcx - r, dcy - r, dcx + r, dcy + r);

        // Título
        titlePaint.setTextAlign(Paint.Align.CENTER);
        titlePaint.setTextSize(9.5f);
        titlePaint.setColor(mutedTxt);
        canvas.drawText(label, dcx, y + 14f, titlePaint);

        // Pista base
        miniTrackPaint.setColor(nightMode ? Color.rgb(22, 32, 44) : Color.rgb(206, 216, 228));
        canvas.drawArc(miniArcRect, 180f, 180f, false, miniTrackPaint);

        // Zonas fría, ámbar y roja
        float span = maxV - minV;
        miniArcPaint.setColor(Color.argb(145, Color.red(cyan), Color.green(cyan), Color.blue(cyan)));
        canvas.drawArc(miniArcRect, 180f, 180f * 0.14f, false, miniArcPaint);
        float wf = Math.max(0f, Math.min(1f, (warnV - minV) / span));
        float df = Math.max(0f, Math.min(1f, (dangerV - minV) / span));
        miniArcPaint.setColor(amber);
        canvas.drawArc(miniArcRect, 180f + 180f * wf, 180f * Math.max(0f, df - wf), false, miniArcPaint);
        miniArcPaint.setColor(red);
        canvas.drawArc(miniArcRect, 180f + 180f * df, 180f * Math.max(0f, 1f - df), false, miniArcPaint);

        // Color activo según valor
        float clamped = Math.max(minV, Math.min(maxV, val));
        float norm = hasSig ? (clamped - minV) / span : 0f;
        int col = mainTxt;
        if (hasSig) {
            col = (clamped >= dangerV) ? red : (clamped >= warnV ? amber : (clamped <= minV + span * 0.15f ? cyan : green));
        }

        if (hasSig && norm > 0.01f) {
            miniGlowPaint.setColor(Color.argb(46, Color.red(col), Color.green(col), Color.blue(col)));
            miniArcPaint.setColor(col);
            canvas.drawArc(miniArcRect, 180f, 180f * norm, false, miniGlowPaint);
            canvas.drawArc(miniArcRect, 180f, 180f * norm, false, miniArcPaint);
        }

        // Marcas
        tickPaint.setColor(nightMode ? Color.rgb(196, 212, 232) : Color.rgb(34, 46, 62));
        for (int i = 0; i <= 4; i++) {
            double rad = Math.toRadians(180f + 45f * i);
            float cos = (float) Math.cos(rad);
            float sin = (float) Math.sin(rad);
            canvas.drawLine(dcx + cos * (r * 0.72f), dcy + sin * (r * 0.72f),
                            dcx + cos * (r * 0.90f), dcy + sin * (r * 0.90f), tickPaint);
        }

        // Etiquetas C/H
        titlePaint.setTextSize(9.5f);
        titlePaint.setColor(cyan);
        canvas.drawText(leftLbl, dcx - r - 8f, dcy + 2f, titlePaint);
        titlePaint.setColor(red);
        canvas.drawText(rightLbl, dcx + r + 8f, dcy + 2f, titlePaint);

        // Aguja
        canvas.save();
        canvas.rotate(180f + 180f * norm, dcx, dcy);
        tmpPath.reset();
        tmpPath.moveTo(dcx + r * 0.06f, dcy - 2.2f);
        tmpPath.lineTo(dcx + r * 0.84f, dcy);
        tmpPath.lineTo(dcx + r * 0.06f, dcy + 2.2f);
        tmpPath.close();
        miniNeedlePaint.setColor(nightMode ? Color.rgb(236, 112, 46) : Color.rgb(212, 82, 26));
        canvas.drawPath(tmpPath, miniNeedlePaint);
        canvas.restore();

        // Hub central
        miniHubPaint.setColor(nightMode ? Color.rgb(12, 16, 24) : Color.rgb(240, 244, 250));
        canvas.drawCircle(dcx, dcy, 4.8f, miniHubPaint);
        canvas.drawCircle(dcx, dcy, 2.0f, miniNeedlePaint);

        // Valor numérico debajo
        smallMonoPaint.setTextAlign(Paint.Align.CENTER);
        smallMonoPaint.setTextSize(12.5f);
        smallMonoPaint.setColor(col);
        canvas.drawText(valText, dcx, y + h - 5f, smallMonoPaint);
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
