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
 * Vista 2 — Vista de Águila / TPMS estilo "Timeless Japanese Futurism":
 *  - Fondo obsidiana con patrón geométrico Kumiko ultra-sutil y anillos radar Andon.
 *  - Silueta superior de la Pathfinder R52 con contorno luminoso cian, ruedas delanteras
 *    girando en el sentido real (positivo = derecha, negativo = izquierda), puertas abiertas
 *    (DOOR_SW 50) y direccionales (FLASH_INDICATOR 51).
 *  - 4 módulos flotantes TPMS sin cajas pesadas (borde hairline + barra lateral de acento).
 *  - Visor lateral de Fuerza G + estado compacto del vehículo y diagnóstico HB(45)/ST.
 */
public class EagleTpmsView extends View {

    private boolean nightMode = true;
    private CanSensors sensors;
    private long blinkTick = 0;

    private float dispSteerDeg = 0f;
    private float dispLatG = 0f;
    private float dispLonG = 0f;

    private final Paint bgPaint       = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint kumikoPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint radarPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bodyFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bodyEdgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glassPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tirePaint     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tireEdgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cardBgPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cardBdPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint accentBarPaint= new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint txtTitle      = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint txtBig        = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint txtSub        = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint txtStatus     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint txtBadge      = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint alertPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gGridPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gDotPaint     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gHaloPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF tmpRect = new RectF();
    private final Path tmpPath  = new Path();

    public EagleTpmsView(Context ctx) {
        super(ctx);
        initPaints();
    }

    private void initPaints() {
        bgPaint.setStyle(Paint.Style.FILL);
        kumikoPaint.setStyle(Paint.Style.STROKE);
        kumikoPaint.setStrokeWidth(1.0f);
        radarPaint.setStyle(Paint.Style.STROKE);
        radarPaint.setStrokeWidth(1.1f);

        bodyFillPaint.setStyle(Paint.Style.FILL);
        bodyEdgePaint.setStyle(Paint.Style.STROKE);
        bodyEdgePaint.setStrokeWidth(2.0f);
        glassPaint.setStyle(Paint.Style.FILL);

        tirePaint.setStyle(Paint.Style.FILL);
        tireEdgePaint.setStyle(Paint.Style.STROKE);
        tireEdgePaint.setStrokeWidth(2.2f);

        cardBgPaint.setStyle(Paint.Style.FILL);
        cardBdPaint.setStyle(Paint.Style.STROKE);
        cardBdPaint.setStrokeWidth(1.2f);
        accentBarPaint.setStyle(Paint.Style.FILL);

        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(1.5f);

        txtTitle.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        txtTitle.setTextSize(11.5f);

        txtBig.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        txtBig.setTextSize(29f);

        txtSub.setTypeface(Typeface.MONOSPACE);
        txtSub.setTextSize(11.5f);

        txtStatus.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        txtStatus.setTextSize(11.5f);

        txtBadge.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        txtBadge.setTextSize(10.5f);

        alertPaint.setStyle(Paint.Style.FILL);

        gGridPaint.setStyle(Paint.Style.STROKE);
        gGridPaint.setStrokeWidth(1.2f);
        gDotPaint.setStyle(Paint.Style.FILL);
        gDotPaint.setColor(Color.rgb(232, 126, 58)); // Cobre Akatsuki
        gHaloPaint.setStyle(Paint.Style.FILL);
        gHaloPaint.setColor(Color.argb(72, 232, 126, 58));
    }

    public void setNightMode(boolean night) {
        if (this.nightMode != night) {
            this.nightMode = night;
            updateShaders();
            invalidate();
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateShaders();
    }

    private void updateShaders() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (nightMode) {
            bgPaint.setShader(new LinearGradient(
                    0, 0, 0, h,
                    new int[] { Color.rgb(6, 9, 14), Color.rgb(10, 15, 22), Color.rgb(5, 7, 11) },
                    new float[] { 0f, 0.5f, 1f },
                    Shader.TileMode.CLAMP));
        } else {
            bgPaint.setShader(new LinearGradient(
                    0, 0, 0, h,
                    new int[] { Color.rgb(236, 241, 247), Color.rgb(246, 249, 253), Color.rgb(228, 234, 242) },
                    new float[] { 0f, 0.5f, 1f },
                    Shader.TileMode.CLAMP));
        }
    }

    public void updateFromSensors(CanSensors s) {
        this.sensors = s;
        this.blinkTick++;
        if (s != null) {
            float targetSteer = s.hasValue(CanSensors.TYPE_STEERING_ANGLE)
                    ? s.getValue(CanSensors.TYPE_STEERING_ANGLE, 0f) : 0f;
            float targetLat = s.hasValue(CanSensors.TYPE_TRANSVERSAL_ACCELERATION)
                    ? s.getValue(CanSensors.TYPE_TRANSVERSAL_ACCELERATION, 0f) : 0f;
            float targetLon = s.hasValue(CanSensors.TYPE_LONGITUDINAL_ACCELERATION)
                    ? s.getValue(CanSensors.TYPE_LONGITUDINAL_ACCELERATION, 0f) : 0f;

            dispSteerDeg += (targetSteer - dispSteerDeg) * 0.25f;
            dispLatG += (targetLat - dispLatG) * 0.25f;
            dispLonG += (targetLon - dispLonG) * 0.25f;
        }
        invalidate();
    }

    private int statusColor(float psi, boolean hasSig, boolean lowBit, boolean flatBit) {
        if (flatBit) return Color.rgb(236, 60, 54);
        if (lowBit)  return Color.rgb(236, 156, 48);
        if (!hasSig || psi <= 0.1f) return Color.rgb(98, 118, 138);
        if (psi < 24.0f) return Color.rgb(236, 60, 54);
        if (psi < 28.0f || psi > 45.0f) return Color.rgb(236, 156, 48);
        return nightMode ? Color.rgb(52, 214, 142) : Color.rgb(22, 154, 92);
    }

    private String statusText(float psi, boolean hasSig, boolean lowBit, boolean flatBit) {
        if (flatBit) return I18n.t("PONCHADA", "FLAT TIRE");
        if (lowBit)  return I18n.t("PRESIÓN BAJA", "LOW PRESSURE");
        if (!hasSig) return I18n.t("SIN SEÑAL CAN", "NO CAN SIGNAL");
        if (psi <= 0.1f) return I18n.t("ESPERANDO RODAJE", "DRIVE TO READ");
        if (psi < 24.0f) return I18n.t("CRÍTICA", "CRITICAL");
        if (psi < 28.0f) return I18n.t("BAJA", "LOW");
        if (psi > 45.0f) return I18n.t("ALTA", "HIGH");
        return "NORMAL";
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        // 1. Fondo obsidiana + patrón Kumiko ultra-sutil
        canvas.drawRect(0, 0, w, h, bgPaint);
        kumikoPaint.setColor(nightMode ? Color.argb(13, 100, 175, 220) : Color.argb(18, 80, 110, 145));
        for (int x = -h; x < w + h; x += 52) {
            canvas.drawLine(x, 0, x + h * 0.5f, h, kumikoPaint);
            canvas.drawLine(x, h, x + h * 0.5f, 0, kumikoPaint);
        }

        CanSensors s = this.sensors;
        boolean hasFL = s != null && s.hasValue(CanSensors.TYPE_TIRE_PRESSURE_DATA_FL);
        boolean hasFR = s != null && s.hasValue(CanSensors.TYPE_TIRE_PRESSURE_DATA_FR);
        boolean hasRL = s != null && s.hasValue(CanSensors.TYPE_TIRE_PRESSURE_DATA_RL);
        boolean hasRR = s != null && s.hasValue(CanSensors.TYPE_TIRE_PRESSURE_DATA_RR);

        float pFL = hasFL ? s.getValue(CanSensors.TYPE_TIRE_PRESSURE_DATA_FL, 0f) : 0f;
        float pFR = hasFR ? s.getValue(CanSensors.TYPE_TIRE_PRESSURE_DATA_FR, 0f) : 0f;
        float pRL = hasRL ? s.getValue(CanSensors.TYPE_TIRE_PRESSURE_DATA_RL, 0f) : 0f;
        float pRR = hasRR ? s.getValue(CanSensors.TYPE_TIRE_PRESSURE_DATA_RR, 0f) : 0f;

        int lowMask  = (s != null && s.hasValue(CanSensors.TYPE_LOW_TIRE_PRESSURE))
                ? Math.round(s.getValue(CanSensors.TYPE_LOW_TIRE_PRESSURE, 0f)) : 0;
        int flatMask = (s != null && s.hasValue(CanSensors.TYPE_FLAT_TIRE))
                ? Math.round(s.getValue(CanSensors.TYPE_FLAT_TIRE, 0f)) : 0;
        int doorMask = (s != null && s.hasValue(CanSensors.TYPE_DOOR_SW))
                ? Math.round(s.getValue(CanSensors.TYPE_DOOR_SW, 0f)) : 0;
        int flashMask = (s != null && s.hasValue(CanSensors.TYPE_FLASH_INDICATOR))
                ? Math.round(s.getValue(CanSensors.TYPE_FLASH_INDICATOR, 0f)) : 0;
        boolean lightsOn = s != null && s.hasValue(CanSensors.TYPE_ILLUMI)
                && s.getValue(CanSensors.TYPE_ILLUMI, 0f) >= 0.5f;
        boolean hasHb = s != null && s.hasValue(CanSensors.TYPE_HAND_BRAKE);
        float hbRaw = hasHb ? s.getValue(CanSensors.TYPE_HAND_BRAKE, 0f) : -1f;
        boolean handBrake = hasHb && hbRaw >= 0.5f;
        int vehState = (s != null) ? s.vehicleRestrictionState : -1;

        int colFL = statusColor(pFL, hasFL, (lowMask & 1) != 0, (flatMask & 1) != 0);
        int colFR = statusColor(pFR, hasFR, (lowMask & 2) != 0, (flatMask & 2) != 0);
        int colRR = statusColor(pRR, hasRR, (lowMask & 4) != 0, (flatMask & 4) != 0);
        int colRL = statusColor(pRL, hasRL, (lowMask & 8) != 0, (flatMask & 8) != 0);

        int cyan   = nightMode ? Color.rgb(56, 212, 255) : Color.rgb(0, 134, 178);
        int copper = nightMode ? Color.rgb(232, 126, 58) : Color.rgb(198, 92, 30);

        float cx = w * 0.435f;
        float cy = h * 0.485f;
        float carW = Math.min(w * 0.168f, 132f);
        float carH = Math.min(h * 0.72f, 294f);

        float carL = cx - carW * 0.5f;
        float carR = cx + carW * 0.5f;
        float carT = cy - carH * 0.5f;
        float carB = cy + carH * 0.5f;

        // 2. Anillos radar sutiles alrededor de la Pathfinder
        radarPaint.setColor(nightMode ? Color.argb(34, 56, 212, 255) : Color.argb(38, 0, 134, 178));
        canvas.drawCircle(cx, cy, carH * 0.44f, radarPaint);
        canvas.drawCircle(cx, cy, carH * 0.58f, radarPaint);

        // Angulo visual ruedas delanteras (Nissan CAN: + = derecha, - = izquierda)
        float wheelTurn = Math.max(-32f, Math.min(32f, dispSteerDeg / 16.0f));

        float tireW = carW * 0.185f;
        float tireH = carH * 0.185f;
        float frontY = carT + carH * 0.21f;
        float rearY  = carB - carH * 0.21f;
        float leftWheelX  = carL - tireW * 0.38f;
        float rightWheelX = carR + tireW * 0.38f;

        // 3. Haz de faros suaves si ILLUMI == 1
        if (lightsOn) {
            alertPaint.setColor(Color.argb(38, 170, 232, 255));
            tmpPath.reset();
            tmpPath.moveTo(carL + carW * 0.14f, carT + 6f);
            tmpPath.lineTo(carL - carW * 0.32f, Math.max(4f, carT - 42f));
            tmpPath.lineTo(carL + carW * 0.42f, Math.max(4f, carT - 42f));
            tmpPath.close();
            canvas.drawPath(tmpPath, alertPaint);

            tmpPath.reset();
            tmpPath.moveTo(carR - carW * 0.14f, carT + 6f);
            tmpPath.lineTo(carR - carW * 0.42f, Math.max(4f, carT - 42f));
            tmpPath.lineTo(carR + carW * 0.32f, Math.max(4f, carT - 42f));
            tmpPath.close();
            canvas.drawPath(tmpPath, alertPaint);
        }

        // 4. Ruedas
        drawWheel(canvas, leftWheelX,  frontY, tireW, tireH, wheelTurn, colFL);
        drawWheel(canvas, rightWheelX, frontY, tireW, tireH, wheelTurn, colFR);
        drawWheel(canvas, leftWheelX,  rearY,  tireW, tireH, 0f,        colRL);
        drawWheel(canvas, rightWheelX, rearY,  tireW, tireH, 0f,        colRR);

        // 5. Silueta minimalista de la Pathfinder R52 con contorno cian luminoso
        bodyFillPaint.setColor(nightMode ? Color.rgb(16, 23, 34) : Color.rgb(206, 216, 230));
        bodyEdgePaint.setColor(cyan);
        tmpRect.set(carL, carT, carR, carB);
        canvas.drawRoundRect(tmpRect, carW * 0.28f, carW * 0.24f, bodyFillPaint);
        canvas.drawRoundRect(tmpRect, carW * 0.28f, carW * 0.24f, bodyEdgePaint);

        // Espejos laterales
        tmpRect.set(carL - 11f, carT + carH * 0.27f, carL + 2f, carT + carH * 0.33f);
        canvas.drawRoundRect(tmpRect, 4f, 4f, bodyFillPaint);
        canvas.drawRoundRect(tmpRect, 4f, 4f, bodyEdgePaint);
        tmpRect.set(carR - 2f, carT + carH * 0.27f, carR + 11f, carT + carH * 0.33f);
        canvas.drawRoundRect(tmpRect, 4f, 4f, bodyFillPaint);
        canvas.drawRoundRect(tmpRect, 4f, 4f, bodyEdgePaint);

        // Planos de cristal / techo panorámico
        glassPaint.setColor(nightMode ? Color.rgb(9, 15, 24) : Color.rgb(142, 160, 184));
        tmpRect.set(carL + carW * 0.14f, carT + carH * 0.24f, carR - carW * 0.14f, carT + carH * 0.40f);
        canvas.drawRoundRect(tmpRect, 12f, 10f, glassPaint);

        tmpRect.set(carL + carW * 0.18f, carT + carH * 0.43f, carR - carW * 0.18f, carB - carH * 0.24f);
        canvas.drawRoundRect(tmpRect, 8f, 8f, glassPaint);

        tmpRect.set(carL + carW * 0.16f, carB - carH * 0.20f, carR - carW * 0.16f, carB - carH * 0.09f);
        canvas.drawRoundRect(tmpRect, 10f, 8f, glassPaint);

        // 6. Puertas abiertas (DOOR_SW)
        if (doorMask != 0) {
            alertPaint.setColor(copper);
            if ((doorMask & 1) != 0) canvas.drawCircle(carL - 12f, carT + carH * 0.42f, 7f, alertPaint);
            if ((doorMask & 2) != 0) canvas.drawCircle(carR + 12f, carT + carH * 0.42f, 7f, alertPaint);
            if ((doorMask & 4) != 0) canvas.drawCircle(carL - 12f, carT + carH * 0.62f, 7f, alertPaint);
            if ((doorMask & 8) != 0) canvas.drawCircle(carR + 12f, carT + carH * 0.62f, 7f, alertPaint);
            if ((doorMask & 16) != 0) {
                tmpRect.set(carL + 16f, carB + 4f, carR - 16f, carB + 11f);
                canvas.drawRoundRect(tmpRect, 3f, 3f, alertPaint);
            }
        }

        // 7. Direccionales parpadeantes (FLASH_INDICATOR)
        boolean blinkOn = ((blinkTick / 6) % 2) == 0;
        if (flashMask != 0 && blinkOn) {
            alertPaint.setColor(Color.rgb(255, 192, 42));
            boolean leftBlink  = (flashMask & 1) != 0 || (flashMask & 4) != 0;
            boolean rightBlink = (flashMask & 2) != 0 || (flashMask & 4) != 0;
            if (leftBlink) {
                canvas.drawCircle(carL + 10f, carT + 10f, 6.5f, alertPaint);
                canvas.drawCircle(carL + 10f, carB - 10f, 6.5f, alertPaint);
            }
            if (rightBlink) {
                canvas.drawCircle(carR - 10f, carT + 10f, 6.5f, alertPaint);
                canvas.drawCircle(carR - 10f, carB - 10f, 6.5f, alertPaint);
            }
        }

        // 8. 4 Módulos HUD TPMS flotantes (borde hairline + barra de acento)
        float cardW = Math.min(w * 0.252f, 198f);
        float cardH = 108f;
        float leftCardX  = 16f;
        float rightCardX = cx + carW * 0.5f + 34f;
        float topCardY   = 26f;
        float botCardY   = h - cardH - 36f;

        drawTpmsPod(canvas, leftCardX,  topCardY, cardW, cardH, I18n.t("DEL. IZQ  FL", "FRONT L  FL"), pFL, hasFL,
                (lowMask & 1) != 0, (flatMask & 1) != 0, colFL, leftWheelX - tireW * 0.5f, frontY, true);
        drawTpmsPod(canvas, rightCardX, topCardY, cardW, cardH, I18n.t("DEL. DER  FR", "FRONT R  FR"), pFR, hasFR,
                (lowMask & 2) != 0, (flatMask & 2) != 0, colFR, rightWheelX + tireW * 0.5f, frontY, false);
        drawTpmsPod(canvas, leftCardX,  botCardY, cardW, cardH, I18n.t("TRAS. IZQ  RL", "REAR L  RL"), pRL, hasRL,
                (lowMask & 8) != 0, (flatMask & 8) != 0, colRL, leftWheelX - tireW * 0.5f, rearY, true);
        drawTpmsPod(canvas, rightCardX, botCardY, cardW, cardH, I18n.t("TRAS. DER  RR", "REAR R  RR"), pRR, hasRR,
                (lowMask & 4) != 0, (flatMask & 4) != 0, colRR, rightWheelX + tireW * 0.5f, rearY, false);

        // 9. Panel lateral derecho (Fuerza G + testigos con holgura limpia)
        float gPanelX = rightCardX + cardW + 14f;
        float gPanelW = w - gPanelX - 12f;
        if (gPanelW >= 100f) {
            drawSideScope(canvas, gPanelX, topCardY, gPanelW, botCardY + cardH - topCardY,
                    doorMask, flashMask, hasHb, handBrake, vehState, lightsOn, cyan, copper);
        }

        // 10. Pie discreto de telemetría cruda
        txtSub.setTextAlign(Paint.Align.CENTER);
        txtSub.setColor(nightMode ? Color.rgb(112, 134, 158) : Color.rgb(78, 94, 112));
        String steerDir = dispSteerDeg > 2f ? I18n.t("D", "R") : (dispSteerDeg < -2f ? I18n.t("I", "L") : "");
        String foot = String.format(Locale.US,
                "%s %.0f°%s  |  %s:0x%02X  |  HB(45):%s  ST:%s  |  LOW(35):0x%X  FLAT(34):0x%X",
                I18n.t("VOL:", "STR:"), Math.abs(dispSteerDeg), steerDir,
                I18n.t("PUERTAS(50)", "DOORS(50)"), doorMask,
                hasHb ? String.format(Locale.US, "%.0f", hbRaw) : I18n.t("N/D", "N/A"),
                vehState >= 0 ? String.valueOf(vehState) : "-",
                lowMask, flatMask);
        canvas.drawText(foot, w * 0.5f, h - 10f, txtSub);
    }

    private void drawWheel(Canvas canvas, float wx, float wy, float tw, float th, float angleDeg, int rimColor) {
        canvas.save();
        canvas.rotate(angleDeg, wx, wy);
        tirePaint.setColor(nightMode ? Color.rgb(12, 16, 22) : Color.rgb(38, 46, 58));
        tireEdgePaint.setColor(rimColor);
        tmpRect.set(wx - tw * 0.5f, wy - th * 0.5f, wx + tw * 0.5f, wy + th * 0.5f);
        canvas.drawRoundRect(tmpRect, 5f, 5f, tirePaint);
        canvas.drawRoundRect(tmpRect, 5f, 5f, tireEdgePaint);
        canvas.restore();
    }

    private void drawTpmsPod(Canvas canvas, float x, float y, float cw, float ch,
                             String title, float psi, boolean hasSig,
                             boolean lowBit, boolean flatBit, int accentColor,
                             float wheelX, float wheelY, boolean isLeft) {
        // Línea HUD elegante hacia la llanta
        linePaint.setColor(Color.argb(175, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));
        float anchorX = isLeft ? (x + cw) : x;
        float anchorY = y + ch * 0.5f;
        canvas.drawLine(anchorX, anchorY, wheelX, wheelY, linePaint);
        alertPaint.setColor(accentColor);
        canvas.drawCircle(anchorX, anchorY, 3.0f, alertPaint);

        // Panel translúcido minimalista + borde hairline + barra de acento lateral
        cardBgPaint.setColor(nightMode ? Color.argb(195, 11, 16, 24) : Color.argb(230, 248, 251, 255));
        cardBdPaint.setColor(nightMode ? Color.argb(110, 56, 82, 108) : Color.argb(135, 160, 176, 196));
        tmpRect.set(x, y, x + cw, y + ch);
        canvas.drawRoundRect(tmpRect, 6f, 6f, cardBgPaint);
        canvas.drawRoundRect(tmpRect, 6f, 6f, cardBdPaint);

        accentBarPaint.setColor(accentColor);
        if (isLeft) {
            tmpRect.set(x + cw - 3.5f, y + 8f, x + cw, y + ch - 8f);
        } else {
            tmpRect.set(x, y + 8f, x + 3.5f, y + ch - 8f);
        }
        canvas.drawRoundRect(tmpRect, 2f, 2f, accentBarPaint);

        float padL = isLeft ? (x + 12f) : (x + 14f);

        txtTitle.setTextAlign(Paint.Align.LEFT);
        txtTitle.setColor(nightMode ? Color.rgb(138, 160, 186) : Color.rgb(74, 90, 108));
        canvas.drawText(title, padL, y + 21f, txtTitle);

        txtBig.setTextAlign(Paint.Align.LEFT);
        txtBig.setColor(nightMode ? Color.rgb(246, 250, 255) : Color.rgb(16, 24, 34));
        String psiStr = (hasSig && psi > 0.1f)
                ? String.format(Locale.US, "%.1f PSI", psi)
                : "--.- PSI";
        canvas.drawText(psiStr, padL, y + 56f, txtBig);

        txtSub.setTextAlign(Paint.Align.LEFT);
        txtSub.setColor(nightMode ? Color.rgb(122, 144, 168) : Color.rgb(86, 102, 120));
        String metricStr = (hasSig && psi > 0.1f)
                ? String.format(Locale.US, "%.0f kPa  |  %.2f bar", psi * 6.89476f, psi * 0.0689476f)
                : I18n.t("kPa / bar pendiente", "kPa / bar pending");
        canvas.drawText(metricStr, padL, y + 77f, txtSub);

        txtStatus.setTextAlign(Paint.Align.LEFT);
        txtStatus.setColor(accentColor);
        canvas.drawText(statusText(psi, hasSig, lowBit, flatBit), padL, y + 96f, txtStatus);
    }

    private void drawSideScope(Canvas canvas, float x, float y, float pw, float ph,
                               int doorMask, int flashMask,
                               boolean hasHb, boolean handBrake, int vehState,
                               boolean lightsOn, int cyan, int copper) {
        cardBgPaint.setColor(nightMode ? Color.argb(185, 10, 15, 23) : Color.argb(230, 246, 250, 255));
        cardBdPaint.setColor(nightMode ? Color.argb(95, 56, 82, 108) : Color.argb(135, 160, 176, 196));
        tmpRect.set(x, y, x + pw, y + ph);
        canvas.drawRoundRect(tmpRect, 6f, 6f, cardBgPaint);
        canvas.drawRoundRect(tmpRect, 6f, 6f, cardBdPaint);

        txtTitle.setTextAlign(Paint.Align.CENTER);
        txtTitle.setColor(copper);
        canvas.drawText(I18n.t("FUERZA G", "G-FORCE"), x + pw * 0.5f, y + 22f, txtTitle);

        float gcx = x + pw * 0.5f;
        float gcy = y + 84f;
        float gr  = Math.min(pw * 0.39f, 48f);

        gGridPaint.setColor(nightMode ? Color.argb(120, 56, 212, 255) : Color.argb(120, 0, 134, 178));
        canvas.drawCircle(gcx, gcy, gr, gGridPaint);
        gGridPaint.setColor(nightMode ? Color.argb(65, 92, 128, 160) : Color.argb(80, 120, 140, 162));
        canvas.drawCircle(gcx, gcy, gr * 0.5f, gGridPaint);
        canvas.drawLine(gcx - gr, gcy, gcx + gr, gcy, gGridPaint);
        canvas.drawLine(gcx, gcy - gr, gcx, gcy + gr, gGridPaint);

        float clampedLat = Math.max(-1.0f, Math.min(1.0f, dispLatG));
        float clampedLon = Math.max(-1.0f, Math.min(1.0f, dispLonG));
        float dx = gcx + clampedLat * gr;
        float dy = gcy - clampedLon * gr;
        canvas.drawCircle(dx, dy, 12f, gHaloPaint);
        canvas.drawCircle(dx, dy, 5.5f, gDotPaint);

        txtSub.setTextAlign(Paint.Align.CENTER);
        txtSub.setColor(nightMode ? Color.rgb(198, 216, 236) : Color.rgb(30, 40, 54));
        canvas.drawText(String.format(Locale.US, "L:%+.2f  A:%+.2f", dispLatG, dispLonG),
                gcx, gcy + gr + 18f, txtSub);

        float sy = gcy + gr + 46f;
        int muted = nightMode ? Color.rgb(108, 128, 150) : Color.rgb(92, 108, 126);
        int green = nightMode ? Color.rgb(52, 214, 142)  : Color.rgb(22, 154, 92);

        String hbLabel;
        int hbColor;
        if (!hasHb) {
            hbLabel = (vehState >= 0) ? ("PKB(ST): " + vehState) : I18n.t("PKB: N/D", "PKB: N/A");
            hbColor = muted;
        } else if (handBrake) {
            hbLabel = I18n.t("FRENO MANO: ON", "PARK BRAKE: ON");
            hbColor = Color.rgb(236, 60, 54);
        } else {
            hbLabel = I18n.t("FRENO MANO: OFF", "PARK BRAKE: OFF");
            hbColor = muted;
        }
        drawMiniBadge(canvas, gcx, sy,       hbLabel, hbColor);
        drawMiniBadge(canvas, gcx, sy + 24f, lightsOn  ? I18n.t("FAROS: ON", "LIGHTS: ON") : I18n.t("FAROS: OFF", "LIGHTS: OFF"), lightsOn ? cyan : muted);
        drawMiniBadge(canvas, gcx, sy + 48f, doorMask != 0 ? I18n.t("PUERTA ABIERTA", "DOOR OPEN") : I18n.t("PUERTAS: OK", "DOORS: OK"), doorMask != 0 ? copper : green);
        drawMiniBadge(canvas, gcx, sy + 72f, flashMask != 0 ? I18n.t("DIR/HAZARD: ON", "TURN/HAZARD: ON") : I18n.t("DIRECCIONAL: OFF", "TURN SIG: OFF"), flashMask != 0 ? Color.rgb(255, 192, 42) : muted);
    }

    private void drawMiniBadge(Canvas canvas, float cx, float y, String label, int color) {
        txtBadge.setTextAlign(Paint.Align.CENTER);
        txtBadge.setColor(color);
        canvas.drawText(label, cx, y, txtBadge);
    }
}
