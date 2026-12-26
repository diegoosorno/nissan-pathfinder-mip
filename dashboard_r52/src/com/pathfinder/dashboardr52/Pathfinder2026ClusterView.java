package com.pathfinder.dashboardr52;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Skin "PF 2026" — Inspirada en el clúster digital de 12.3" de la Nissan Pathfinder 2026 (R53).
 *  - Dos diales elípticos 3D inclinados en perspectiva (izq: Tacómetro 0..8, der: Velocímetro 0..260 km/h)
 *    con banda exterior segmentada plateada, bisel interno grafito y media luna roja luminosa.
 *  - Escenario central interactivo (tocar para cambiar página: ADAS / TPMS / TELEMETRÍA) con
 *    carretera en perspectiva, ondas ProPILOT y vista trasera 3D procedural de la Pathfinder
 *    (con luces de freno y direccionales sincronizadas con el bus CAN).
 *  - Barra superior con testigos verdes de luces, temperatura, reloj y escudo Safety Shield / ICC.
 *  - Barra inferior con indicadores lineales C-H (refrigerante y aceite), odómetro, DTE y MPH.
 *
 * Compatible 100 % con Android 2.3.7 (API 10). Cero asignaciones de Paint/Path/RectF/Shader en onDraw.
 */
public class Pathfinder2026ClusterView extends View implements ClusterSkin {

    private static final float BOTTOM_BAR_H = 74f;
    private static final int PAGE_ADAS = 0;
    private static final int PAGE_TPMS = 1;
    private static final int PAGE_DATA = 2;

    private boolean nightMode = true;
    private CanSensors sensors;
    private long blinkTick = 0;
    private int centerPage = PAGE_ADAS;

    private float dispSpeed   = 0f;
    private float dispRpm     = 0f;
    private float dispSteer   = 0f;
    private float dispCoolant = 50f;
    private float dispOilTemp = 50f;

    private final SimpleDateFormat clockFmt = new SimpleDateFormat("h:mm a", Locale.US);
    private final Date tmpDate = new Date();
    private String cachedClock = "12:00 PM";
    private int clockTick = 0;

    // Geometría pre-asignada
    private final RectF leftOuterRect  = new RectF();
    private final RectF leftMidRect    = new RectF();
    private final RectF leftInnerRect  = new RectF();
    private final RectF rightOuterRect = new RectF();
    private final RectF rightMidRect   = new RectF();
    private final RectF rightInnerRect = new RectF();
    private final RectF tmpRect        = new RectF();
    private final RectF tmpRect2       = new RectF();
    private final Path tmpPath         = new Path();
    private final Path tmpPath2        = new Path();

    // Pinceles pre-asignados
    private final Paint bgPaint         = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint canopyPaint     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint asphaltPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint laneFillPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint       = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint        = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcGlowPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint suvBodyPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint suvGlassPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint suvShadowPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dividerPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint       = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textBoldPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textMonoPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tailGlowPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float cachedW = 0f;
    private float cachedH = 0f;
    private float cachedMainH = 0f;

    public Pathfinder2026ClusterView(Context ctx) {
        super(ctx);
        initPaints();
        cachedClock = clockFmt.format(tmpDate);
    }

    private void initPaints() {
        bgPaint.setStyle(Paint.Style.FILL);
        canopyPaint.setStyle(Paint.Style.FILL);
        asphaltPaint.setStyle(Paint.Style.FILL);
        laneFillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setStyle(Paint.Style.FILL);
        suvBodyPaint.setStyle(Paint.Style.FILL);
        suvGlassPaint.setStyle(Paint.Style.FILL);
        suvShadowPaint.setStyle(Paint.Style.FILL);
        tailGlowPaint.setStyle(Paint.Style.FILL);

        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.BUTT);

        arcGlowPaint.setStyle(Paint.Style.STROKE);
        arcGlowPaint.setStrokeCap(Paint.Cap.BUTT);

        dividerPaint.setStyle(Paint.Style.STROKE);
        dividerPaint.setStrokeWidth(1.2f);

        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        textBoldPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        textMonoPaint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
    }

    @Override
    public View getView() {
        return this;
    }

    @Override
    public String getButtonLabel() {
        return "PF 2026";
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
        this.clockTick++;
        if (clockTick >= 20) {
            clockTick = 0;
            tmpDate.setTime(System.currentTimeMillis());
            cachedClock = clockFmt.format(tmpDate);
        }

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
            dispCoolant += (targetCool - dispCoolant) * 0.20f;
            dispOilTemp += (targetOil - dispOilTemp) * 0.20f;
        }
        invalidate();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_UP) {
            float w = getWidth();
            float x = event.getX();
            float y = event.getY();
            if (w > 0f && y < getHeight() - BOTTOM_BAR_H) {
                if (x >= w * 0.26f && x < w * 0.36f) {
                    centerPage = (centerPage + 2) % 3;
                    invalidate();
                    return true;
                } else if (x >= w * 0.36f && x <= w * 0.74f) {
                    centerPage = (centerPage + 1) % 3;
                    invalidate();
                    return true;
                }
            }
        }
        return true;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        cachedW = w;
        cachedH = h;
        cachedMainH = h - BOTTOM_BAR_H;

        float rx = w * 0.064f;
        float ry = cachedMainH * 0.365f;
        float ly = cachedMainH * 0.535f;
        float lx = w * 0.145f;
        float rcx = w * 0.855f;

        leftOuterRect.set(lx - rx, ly - ry, lx + rx, ly + ry);
        leftMidRect.set(lx - (rx - 12f), ly - (ry - 18f), lx + (rx - 12f), ly + (ry - 18f));
        leftInnerRect.set(lx - (rx - 22f), ly - (ry - 32f), lx + (rx - 22f), ly + (ry - 32f));

        rightOuterRect.set(rcx - rx, ly - ry, rcx + rx, ly + ry);
        rightMidRect.set(rcx - (rx - 12f), ly - (ry - 18f), rcx + (rx - 12f), ly + (ry - 18f));
        rightInnerRect.set(rcx - (rx - 22f), ly - (ry - 32f), rcx + (rx - 22f), ly + (ry - 32f));

        updateShaders();
    }

    private void updateShaders() {
        int w = (int) cachedW;
        int h = (int) cachedH;
        if (w <= 0 || h <= 0) return;

        float cx = w * 0.5f;
        float mainH = cachedMainH;

        if (nightMode) {
            bgPaint.setShader(new LinearGradient(
                    0, 0, 0, h,
                    new int[] { Color.rgb(6, 8, 12), Color.rgb(4, 5, 8), Color.rgb(2, 3, 5) },
                    new float[] { 0f, 0.55f, 1f },
                    Shader.TileMode.CLAMP));
            canopyPaint.setShader(new RadialGradient(
                    cx, -h * 0.18f, w * 0.58f,
                    new int[] { Color.rgb(40, 48, 58), Color.rgb(16, 20, 28), Color.rgb(4, 5, 8) },
                    new float[] { 0f, 0.52f, 1f },
                    Shader.TileMode.CLAMP));
            asphaltPaint.setShader(new RadialGradient(
                    cx, mainH * 0.72f, w * 0.28f,
                    new int[] { Color.rgb(46, 52, 60), Color.rgb(20, 24, 30), Color.argb(0, 6, 8, 12) },
                    new float[] { 0f, 0.58f, 1f },
                    Shader.TileMode.CLAMP));
            laneFillPaint.setShader(new LinearGradient(
                    0, 56f, 0, mainH,
                    new int[] { Color.argb(0, 12, 16, 22), Color.argb(175, 44, 50, 58), Color.argb(225, 22, 26, 32) },
                    new float[] { 0f, 0.42f, 1f },
                    Shader.TileMode.CLAMP));
            suvBodyPaint.setShader(new LinearGradient(
                    0, mainH * 0.46f, 0, mainH * 0.90f,
                    new int[] { Color.rgb(244, 247, 250), Color.rgb(214, 220, 228), Color.rgb(142, 150, 160) },
                    new float[] { 0f, 0.62f, 1f },
                    Shader.TileMode.CLAMP));
            suvGlassPaint.setShader(new LinearGradient(
                    cx - 40f, mainH * 0.52f, cx + 40f, mainH * 0.72f,
                    new int[] { Color.rgb(52, 62, 74), Color.rgb(16, 20, 26), Color.rgb(34, 42, 52) },
                    new float[] { 0f, 0.55f, 1f },
                    Shader.TileMode.CLAMP));
            suvShadowPaint.setShader(new RadialGradient(
                    cx, mainH * 0.89f, 76f,
                    new int[] { Color.argb(220, 0, 0, 0), Color.argb(120, 0, 0, 0), Color.argb(0, 0, 0, 0) },
                    new float[] { 0f, 0.65f, 1f },
                    Shader.TileMode.CLAMP));
        } else {
            bgPaint.setShader(new LinearGradient(
                    0, 0, 0, h,
                    new int[] { Color.rgb(228, 234, 242), Color.rgb(244, 248, 252), Color.rgb(218, 226, 236) },
                    new float[] { 0f, 0.55f, 1f },
                    Shader.TileMode.CLAMP));
            canopyPaint.setShader(new RadialGradient(
                    cx, -h * 0.18f, w * 0.58f,
                    new int[] { Color.rgb(252, 254, 255), Color.rgb(236, 242, 248), Color.rgb(222, 230, 240) },
                    new float[] { 0f, 0.55f, 1f },
                    Shader.TileMode.CLAMP));
            asphaltPaint.setShader(new RadialGradient(
                    cx, mainH * 0.72f, w * 0.28f,
                    new int[] { Color.rgb(180, 190, 204), Color.rgb(210, 218, 228), Color.argb(0, 228, 234, 242) },
                    new float[] { 0f, 0.58f, 1f },
                    Shader.TileMode.CLAMP));
            laneFillPaint.setShader(new LinearGradient(
                    0, 56f, 0, mainH,
                    new int[] { Color.argb(0, 200, 208, 220), Color.argb(175, 134, 144, 158), Color.argb(225, 102, 112, 126) },
                    new float[] { 0f, 0.42f, 1f },
                    Shader.TileMode.CLAMP));
            suvBodyPaint.setShader(new LinearGradient(
                    0, mainH * 0.46f, 0, mainH * 0.90f,
                    new int[] { Color.rgb(252, 253, 255), Color.rgb(228, 234, 242), Color.rgb(168, 178, 190) },
                    new float[] { 0f, 0.62f, 1f },
                    Shader.TileMode.CLAMP));
            suvGlassPaint.setShader(new LinearGradient(
                    cx - 40f, mainH * 0.52f, cx + 40f, mainH * 0.72f,
                    new int[] { Color.rgb(88, 104, 124), Color.rgb(34, 44, 56), Color.rgb(66, 80, 98) },
                    new float[] { 0f, 0.55f, 1f },
                    Shader.TileMode.CLAMP));
            suvShadowPaint.setShader(new RadialGradient(
                    cx, mainH * 0.89f, 76f,
                    new int[] { Color.argb(145, 20, 26, 36), Color.argb(72, 20, 26, 36), Color.argb(0, 20, 26, 36) },
                    new float[] { 0f, 0.65f, 1f },
                    Shader.TileMode.CLAMP));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) return;

        float mainH = h - BOTTOM_BAR_H;
        float cx = w * 0.5f;
        CanSensors s = this.sensors;

        int mainTxt    = nightMode ? Color.rgb(246, 249, 254) : Color.rgb(16, 22, 32);
        int mutedTxt   = nightMode ? Color.rgb(162, 172, 184) : Color.rgb(80, 92, 108);
        int crimson    = Color.rgb(228, 30, 40);
        int green      = nightMode ? Color.rgb(46, 224, 112) : Color.rgb(22, 152, 74);
        int amber      = nightMode ? Color.rgb(252, 172, 38) : Color.rgb(208, 118, 12);
        int cyan       = nightMode ? Color.rgb(72, 206, 255) : Color.rgb(0, 128, 176);

        // 1. Fondo obsidiana + resplandor superior curvo tipo bóveda
        canvas.drawRect(0f, 0f, w, h, bgPaint);
        canvas.drawRect(0f, 0f, w, mainH, canopyPaint);

        // 2. Barra de estado superior centrada
        drawTopStatusBar(canvas, w, cx, s, mainTxt, mutedTxt, green, amber);

        // 3. Escenario central (debajo de los bordes de los diales)
        drawCenterStage(canvas, w, mainH, cx, s, mainTxt, mutedTxt, crimson, green, amber, cyan);

        // 4. Dial izquierdo 3D inclinado — Tacómetro (0..8 x1000r/min)
        drawLeftTachometer(canvas, w, mainH, s, mainTxt, mutedTxt, crimson, amber);

        // 5. Dial derecho 3D inclinado — Velocímetro (0..260 km/h)
        drawRightSpeedometer(canvas, w, mainH, s, mainTxt, mutedTxt, crimson, amber);

        // 6. Barra inferior con C-H refrigerante, odómetro, DTE, C-H aceite y MPH
        drawBottomBar(canvas, w, h, mainH, cx, s, mainTxt, mutedTxt, crimson, amber, cyan);
    }

    private void drawTopStatusBar(Canvas canvas, float w, float cx, CanSensors s,
                                  int mainTxt, int mutedTxt, int green, int amber) {
        float y = 24f;
        boolean lightsOn = (s != null && s.isHeadlightsOn());
        boolean anyAlert = hasAnyVehicleAlert(s);

        // Iconos de luces (faros + cuartos) en verde esmeralda si están encendidas
        int lightCol = lightsOn ? green : (nightMode ? Color.rgb(66, 74, 84) : Color.rgb(164, 174, 186));
        drawHeadlightIcon(canvas, cx - 122f, y - 5f, lightCol);
        drawParkingLampIcon(canvas, cx - 96f, y - 5f, lightCol);

        // Temperatura refrigerante (como el campo de temperatura superior en la foto)
        boolean hasCool = (s != null && s.hasValue(CanSensors.TYPE_ENGINE_COOLANT_TEMPERATURE));
        String tempStr = hasCool
                ? String.format(Locale.US, "%.0f°C", dispCoolant)
                : "--°C";
        textBoldPaint.setTextAlign(Paint.Align.CENTER);
        textBoldPaint.setTextSize(17.5f);
        textBoldPaint.setColor(mainTxt);
        canvas.drawText(tempStr, cx - 34f, y, textBoldPaint);

        // Reloj digital
        textBoldPaint.setTextSize(17.5f);
        canvas.drawText(cachedClock, cx + 46f, y, textBoldPaint);

        // Icono Safety Shield / ICC
        int iccCol = anyAlert ? amber : (s != null && s.getActiveRealCount() > 0 ? mainTxt : mutedTxt);
        drawSafetyShieldIcon(canvas, cx + 124f, y - 6f, iccCol);
    }

    private void drawHeadlightIcon(Canvas canvas, float x, float y, int col) {
        strokePaint.setColor(col);
        strokePaint.setStrokeWidth(1.9f);
        tmpRect.set(x - 4f, y - 6f, x + 7f, y + 6f);
        canvas.drawArc(tmpRect, -90f, 180f, true, strokePaint);
        for (int i = -1; i <= 1; i++) {
            float ly = y + i * 4f;
            canvas.drawLine(x - 11f, ly + 0.8f, x - 6f, ly, strokePaint);
        }
    }

    private void drawParkingLampIcon(Canvas canvas, float x, float y, int col) {
        strokePaint.setColor(col);
        strokePaint.setStrokeWidth(1.8f);
        tmpRect.set(x - 9f, y - 5f, x - 1f, y + 5f);
        canvas.drawArc(tmpRect, 90f, 180f, true, strokePaint);
        tmpRect.set(x + 1f, y - 5f, x + 9f, y + 5f);
        canvas.drawArc(tmpRect, -90f, 180f, true, strokePaint);
        canvas.drawLine(x - 13f, y - 3f, x - 10f, y - 2f, strokePaint);
        canvas.drawLine(x - 13f, y + 0f, x - 10f, y + 0f, strokePaint);
        canvas.drawLine(x - 13f, y + 3f, x - 10f, y + 2f, strokePaint);
        canvas.drawLine(x + 10f, y - 2f, x + 13f, y - 3f, strokePaint);
        canvas.drawLine(x + 10f, y + 0f, x + 13f, y + 0f, strokePaint);
        canvas.drawLine(x + 10f, y + 2f, x + 13f, y + 3f, strokePaint);
    }

    private void drawSafetyShieldIcon(Canvas canvas, float x, float y, int col) {
        strokePaint.setColor(col);
        strokePaint.setStrokeWidth(1.7f);
        // Anillo exterior
        tmpRect.set(x - 10f, y - 8f, x + 10f, y + 9f);
        canvas.drawArc(tmpRect, 155f, 230f, false, strokePaint);
        // Silueta mini auto
        tmpPath.reset();
        tmpPath.moveTo(x - 5.5f, y + 2f);
        tmpPath.lineTo(x - 4f, y - 3.5f);
        tmpPath.lineTo(x + 4f, y - 3.5f);
        tmpPath.lineTo(x + 5.5f, y + 2f);
        tmpPath.close();
        canvas.drawPath(tmpPath, strokePaint);
        canvas.drawLine(x - 5.5f, y + 2f, x - 5.5f, y + 5.5f, strokePaint);
        canvas.drawLine(x + 5.5f, y + 2f, x + 5.5f, y + 5.5f, strokePaint);
        canvas.drawLine(x - 5.5f, y + 3.5f, x + 5.5f, y + 3.5f, strokePaint);
    }

    private void drawLeftTachometer(Canvas canvas, float w, float mainH, CanSensors s,
                                    int mainTxt, int mutedTxt, int crimson, int amber) {
        float lx = w * 0.145f;
        float ly = mainH * 0.535f;
        float rx = w * 0.064f;
        float ry = mainH * 0.365f;

        boolean hasRpm = (s != null && s.hasEffectiveRpm());
        float rpmFrac = hasRpm ? clamp01(dispRpm / 8000f) : 0f;

        // Fondo interior oscuro del bisel 3D
        fillPaint.setColor(nightMode ? Color.rgb(10, 12, 16) : Color.rgb(206, 214, 224));
        canvas.drawOval(leftOuterRect, fillPaint);

        // Banda exterior segmentada plateada (100° -> 260° = +160°)
        int silverBand = nightMode ? Color.rgb(226, 232, 240) : Color.rgb(72, 82, 96);
        int redlineCol = crimson;
        float startDeg = 100f;
        float totalSweep = 160f;
        int numSegs = 16; // 0.5 x1000 RPM por segmento
        float segSweep = totalSweep / numSegs;

        arcPaint.setStrokeWidth(15f);
        for (int i = 0; i < numSegs; i++) {
            float sDeg = startDeg + i * segSweep + 0.9f;
            float sw = segSweep - 1.8f;
            boolean isRed = (i >= 13); // 6.5..8.0 x1000 RPM
            if (isRed) {
                arcPaint.setColor(redlineCol);
            } else {
                boolean lit = hasRpm && ((i + 0.5f) / numSegs) <= rpmFrac;
                arcPaint.setColor(lit ? (nightMode ? Color.WHITE : Color.rgb(22, 32, 46)) : silverBand);
            }
            canvas.drawArc(leftOuterRect, sDeg, sw, false, arcPaint);
        }

        // Anillo medio bisel gunmetal
        arcPaint.setStrokeWidth(6f);
        arcPaint.setColor(nightMode ? Color.rgb(54, 60, 68) : Color.rgb(156, 166, 178));
        canvas.drawArc(leftMidRect, 96f, 168f, false, arcPaint);

        // Media luna roja interior luminosa (104° sweep +152°)
        arcGlowPaint.setStrokeWidth(22f);
        arcGlowPaint.setColor(Color.argb(nightMode ? 68 : 42, 228, 30, 40));
        canvas.drawArc(leftInnerRect, 104f, 152f, false, arcGlowPaint);

        arcPaint.setStrokeWidth(11f);
        arcPaint.setColor(Color.argb(nightMode ? 210 : 185, 228, 30, 40));
        canvas.drawArc(leftInnerRect, 104f, 152f, false, arcPaint);

        // Realce activo + aguja / marcador luminoso
        if (hasRpm && rpmFrac > 0.005f) {
            arcPaint.setStrokeWidth(11f);
            arcPaint.setColor(nightMode ? Color.rgb(255, 92, 86) : Color.rgb(200, 16, 26));
            canvas.drawArc(leftInnerRect, 104f, 152f * rpmFrac, false, arcPaint);
        }
        float needleDeg = startDeg + totalSweep * rpmFrac;
        double rad = Math.toRadians(needleDeg);
        float cos = (float) Math.cos(rad);
        float sin = (float) Math.sin(rad);
        strokePaint.setStrokeWidth(3.4f);
        strokePaint.setColor(nightMode ? Color.WHITE : Color.rgb(20, 26, 36));
        canvas.drawLine(lx + cos * (rx - 28f), ly + sin * (ry - 40f),
                        lx + cos * (rx + 6f),  ly + sin * (ry + 7f), strokePaint);
        strokePaint.setStrokeWidth(2.0f);
        strokePaint.setColor(crimson);
        canvas.drawLine(lx + cos * (rx - 28f), ly + sin * (ry - 40f),
                        lx + cos * (rx + 6f),  ly + sin * (ry + 7f), strokePaint);

        // Etiquetas 0, 2, 4, 6, 8 en el borde exterior izquierdo
        textBoldPaint.setTextSize(13f);
        textBoldPaint.setTextAlign(Paint.Align.CENTER);
        for (int v = 0; v <= 8; v += 2) {
            float frac = v / 8f;
            double r = Math.toRadians(startDeg + totalSweep * frac);
            float tx = lx + (float) Math.cos(r) * (rx + 18f);
            float ty = ly + (float) Math.sin(r) * (ry + 16f) + 4.5f;
            textBoldPaint.setColor(v >= 6 ? crimson : mainTxt);
            canvas.drawText(String.valueOf(v), tx, ty, textBoldPaint);
        }

        // Lectura digital anidada a la derecha del dial izquierdo
        float textX = w * 0.228f;
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(11f);
        textPaint.setColor(mutedTxt);
        canvas.drawText("x1000r/min", textX, ly - 52f, textPaint);

        // Marcha grande
        String gearTxt = "--";
        float rawGear = 0f;
        if (s != null && s.hasValue(CanSensors.TYPE_GEAR_POSITION)) {
            rawGear = s.getValue(CanSensors.TYPE_GEAR_POSITION, 0f);
            gearTxt = CanSensors.formatGear(rawGear);
        }
        textBoldPaint.setTextAlign(Paint.Align.CENTER);
        textBoldPaint.setTextSize(40f);
        textBoldPaint.setColor(mainTxt);
        canvas.drawText(gearTxt, textX, ly - 4f, textBoldPaint);

        // Etiqueta enmarcada [AUTO] / [ECO] / [SPORT] / [MANUAL]
        String modeTxt = "AUTO";
        int gInt = Math.round(rawGear);
        if (gInt >= 16 && gInt <= 22) {
            modeTxt = "MANUAL";
        } else if (gInt == 5 || (s != null && s.hasValue(CanSensors.TYPE_ACCELERATOR_PEDAL_POSITION)
                && s.getValue(CanSensors.TYPE_ACCELERATOR_PEDAL_POSITION, 0f) > 70f)) {
            modeTxt = "SPORT";
        } else if (gInt == 4 && s != null && s.hasValue(CanSensors.TYPE_ECO_MODE)
                && s.getValue(CanSensors.TYPE_ECO_MODE, 0f) >= 75f) {
            modeTxt = "ECO";
        }
        float bw = modeTxt.length() > 5 ? 62f : 50f;
        tmpRect.set(textX - bw * 0.5f, ly + 12f, textX + bw * 0.5f, ly + 31f);
        strokePaint.setStrokeWidth(1.4f);
        strokePaint.setColor(modeTxt.equals("SPORT") ? crimson : (modeTxt.equals("ECO") ? Color.rgb(46, 224, 112) : mainTxt));
        canvas.drawRoundRect(tmpRect, 3.5f, 3.5f, strokePaint);
        textBoldPaint.setTextSize(10.5f);
        textBoldPaint.setColor(strokePaint.getColor());
        canvas.drawText(modeTxt, textX, ly + 25.5f, textBoldPaint);

        // Nota sutil de Torque o EST
        if (s != null && s.hasValue(CanSensors.TYPE_EFFECTIVE_TORQUE)) {
            textMonoPaint.setTextAlign(Paint.Align.CENTER);
            textMonoPaint.setTextSize(10.5f);
            textMonoPaint.setColor(mutedTxt);
            canvas.drawText(String.format(Locale.US, "%.0f N·m", s.getValue(CanSensors.TYPE_EFFECTIVE_TORQUE, 0f)),
                    textX, ly + 49f, textMonoPaint);
        } else if (s != null && s.isRpmDerived()) {
            textMonoPaint.setTextAlign(Paint.Align.CENTER);
            textMonoPaint.setTextSize(10.5f);
            textMonoPaint.setColor(amber);
            canvas.drawText("EST RPM", textX, ly + 49f, textMonoPaint);
        }

        // Testigo inferior-izquierdo: aceite + PARK
        boolean oilLow = false;
        if (s != null && s.hasValue(CanSensors.TYPE_ENGINE_OIL_PRESSURE)) {
            float psi = s.getValue(CanSensors.TYPE_ENGINE_OIL_PRESSURE, 0f) * 145.04f;
            oilLow = (psi < 10f && dispRpm > 900f);
        }
        if (oilLow || s == null || !s.hasRealValue(CanSensors.TYPE_ENGINE_OIL_PRESSURE)) {
            int oilCol = oilLow ? crimson : (nightMode ? Color.argb(65, 228, 30, 40) : Color.argb(60, 140, 150, 162));
            if (oilLow) drawOilCanIcon(canvas, w * 0.252f, mainH - 18f, oilCol);
        }
        if (s != null && s.isHandBrakeOn()) {
            tmpRect.set(w * 0.21f, mainH - 31f, w * 0.268f, mainH - 12f);
            fillPaint.setColor(crimson);
            canvas.drawRoundRect(tmpRect, 3f, 3f, fillPaint);
            textBoldPaint.setTextAlign(Paint.Align.CENTER);
            textBoldPaint.setTextSize(9.5f);
            textBoldPaint.setColor(Color.WHITE);
            canvas.drawText("PARK", w * 0.239f, mainH - 18f, textBoldPaint);
        }
    }

    private void drawRightSpeedometer(Canvas canvas, float w, float mainH, CanSensors s,
                                      int mainTxt, int mutedTxt, int crimson, int amber) {
        float rcx = w * 0.855f;
        float ry = mainH * 0.365f;
        float rx = w * 0.064f;
        float ly = mainH * 0.535f;

        boolean hasSpd = (s != null && (s.hasValue(CanSensors.TYPE_VEHICLE_SPEED) || s.hasGps));
        float spdFrac = hasSpd ? clamp01(dispSpeed / 260f) : 0f;

        // Fondo interior oscuro del bisel 3D
        fillPaint.setColor(nightMode ? Color.rgb(10, 12, 16) : Color.rgb(206, 214, 224));
        canvas.drawOval(rightOuterRect, fillPaint);

        // Banda exterior segmentada plateada (80° -> -80° = -160°)
        int silverBand = nightMode ? Color.rgb(226, 232, 240) : Color.rgb(72, 82, 96);
        float startDeg = 80f;
        float totalSweep = -160f;
        int numSegs = 13; // 20 km/h por segmento
        float segSweep = totalSweep / numSegs;

        arcPaint.setStrokeWidth(15f);
        for (int i = 0; i < numSegs; i++) {
            float sDeg = startDeg + i * segSweep - 1.0f;
            float sw = segSweep + 2.0f;
            boolean lit = hasSpd && ((i + 0.5f) / numSegs) <= spdFrac;
            arcPaint.setColor(lit ? (nightMode ? Color.WHITE : Color.rgb(22, 32, 46)) : silverBand);
            canvas.drawArc(rightOuterRect, sDeg, sw, false, arcPaint);
        }

        // Anillo medio bisel gunmetal
        arcPaint.setStrokeWidth(6f);
        arcPaint.setColor(nightMode ? Color.rgb(54, 60, 68) : Color.rgb(156, 166, 178));
        canvas.drawArc(rightMidRect, 84f, -168f, false, arcPaint);

        // Media luna roja interior luminosa (76° sweep -152°)
        arcGlowPaint.setStrokeWidth(22f);
        arcGlowPaint.setColor(Color.argb(nightMode ? 68 : 42, 228, 30, 40));
        canvas.drawArc(rightInnerRect, 76f, -152f, false, arcGlowPaint);

        arcPaint.setStrokeWidth(11f);
        arcPaint.setColor(Color.argb(nightMode ? 210 : 185, 228, 30, 40));
        canvas.drawArc(rightInnerRect, 76f, -152f, false, arcPaint);

        // Realce activo + aguja luminosa
        if (hasSpd && spdFrac > 0.005f) {
            arcPaint.setStrokeWidth(11f);
            arcPaint.setColor(nightMode ? Color.rgb(255, 92, 86) : Color.rgb(200, 16, 26));
            canvas.drawArc(rightInnerRect, 76f, -152f * spdFrac, false, arcPaint);
        }
        float needleDeg = startDeg + totalSweep * spdFrac;
        double rad = Math.toRadians(needleDeg);
        float cos = (float) Math.cos(rad);
        float sin = (float) Math.sin(rad);
        strokePaint.setStrokeWidth(3.4f);
        strokePaint.setColor(nightMode ? Color.WHITE : Color.rgb(20, 26, 36));
        canvas.drawLine(rcx + cos * (rx - 28f), ly + sin * (ry - 40f),
                        rcx + cos * (rx + 6f),  ly + sin * (ry + 7f), strokePaint);
        strokePaint.setStrokeWidth(2.0f);
        strokePaint.setColor(crimson);
        canvas.drawLine(rcx + cos * (rx - 28f), ly + sin * (ry - 40f),
                        rcx + cos * (rx + 6f),  ly + sin * (ry + 7f), strokePaint);

        // Lectura digital anidada a la izquierda del dial derecho
        float textX = w * 0.772f;
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(11.5f);
        textPaint.setColor(mutedTxt);
        canvas.drawText("km/h", textX, ly - 48f, textPaint);

        textBoldPaint.setTextAlign(Paint.Align.CENTER);
        textBoldPaint.setTextSize(42f);
        textBoldPaint.setColor(mainTxt);
        canvas.drawText(hasSpd ? String.format(Locale.US, "%.0f", dispSpeed) : "---",
                textX, ly + 4f, textBoldPaint);

        // Barra horizontal estilo distancia ICC + lectura secundaria (GPS o km/L)
        float barY = ly + 22f;
        fillPaint.setColor(nightMode ? Color.rgb(200, 210, 222) : Color.rgb(70, 80, 94));
        canvas.drawRect(textX - 18f, barY, textX + 18f, barY + 2.2f, fillPaint);
        canvas.drawRect(textX - 14f, barY + 4.5f, textX + 14f, barY + 6.5f, fillPaint);
        canvas.drawRect(textX - 10f, barY + 8.8f, textX + 10f, barY + 10.6f, fillPaint);

        String secStr = "";
        if (s != null && s.hasGps) {
            secStr = String.format(Locale.US, "GPS %.0f", s.gpsSpeedKmh);
        } else if (s != null && s.hasValue(CanSensors.TYPE_AVERAGE_OF_FUEL_CONSUMPTION)) {
            float avg = s.getValue(CanSensors.TYPE_AVERAGE_OF_FUEL_CONSUMPTION, 0f);
            if (avg > 0f && avg < 400f) secStr = String.format(Locale.US, "%.1f km/L", avg);
        }
        if (secStr.length() > 0) {
            textMonoPaint.setTextAlign(Paint.Align.CENTER);
            textMonoPaint.setTextSize(10.5f);
            textMonoPaint.setColor(mutedTxt);
            canvas.drawText(secStr, textX, ly + 50f, textMonoPaint);
        }

        // Testigos inferiores derechos: TPMS y Puerta abierta
        boolean tpmsWarn = isTpmsAlert(s);
        boolean doorOpen = (s != null && s.hasValue(CanSensors.TYPE_DOOR_SW)
                && Math.round(s.getValue(CanSensors.TYPE_DOOR_SW, 0f)) != 0);
        if (tpmsWarn) {
            drawTpmsIcon(canvas, w * 0.742f, mainH - 18f, amber);
        }
        if (doorOpen) {
            drawDoorIcon(canvas, w * 0.778f, mainH - 18f, crimson);
        }
    }

    private void drawCenterStage(Canvas canvas, float w, float mainH, float cx, CanSensors s,
                                 int mainTxt, int mutedTxt, int crimson, int green, int amber, int cyan) {
        // Chevrons < y >
        strokePaint.setStrokeWidth(2.0f);
        strokePaint.setColor(nightMode ? Color.argb(195, 232, 238, 246) : Color.argb(195, 36, 48, 62));
        float chY = 58f;
        float lx = w * 0.285f;
        float rx = w * 0.715f;
        canvas.drawLine(lx + 5f, chY - 6f, lx - 2f, chY, strokePaint);
        canvas.drawLine(lx - 2f, chY, lx + 5f, chY + 6f, strokePaint);
        canvas.drawLine(rx - 5f, chY - 6f, rx + 2f, chY, strokePaint);
        canvas.drawLine(rx + 2f, chY, rx - 5f, chY + 6f, strokePaint);

        // Indicador vertical de 3 páginas a la derecha del escenario
        float dotX = w * 0.70f;
        for (int i = 0; i < 3; i++) {
            float dotY = mainH * 0.44f + i * 14f;
            if (i == centerPage) {
                fillPaint.setColor(mainTxt);
                canvas.drawCircle(dotX, dotY, 3.6f, fillPaint);
            } else {
                fillPaint.setColor(nightMode ? Color.argb(85, 200, 212, 224) : Color.argb(95, 80, 94, 110));
                canvas.drawCircle(dotX, dotY, 2.4f, fillPaint);
            }
        }

        if (centerPage == PAGE_ADAS) {
            drawAdasRoadAndSuv(canvas, w, mainH, cx, s, crimson, amber);
        } else if (centerPage == PAGE_TPMS) {
            drawCenterTpmsPage(canvas, w, mainH, cx, s, mainTxt, mutedTxt, green, amber, crimson, cyan);
        } else {
            drawCenterTelemetryPage(canvas, w, mainH, cx, s, mainTxt, mutedTxt, green, amber, crimson, cyan);
        }

        // Pill inferior [OK] MENÚ
        float pillY = mainH - 22f;
        String okLbl = "OK";
        String menuLbl = I18n.t("MENÚ", "MENU");
        String pageLbl = (centerPage == PAGE_ADAS ? "ADAS" : (centerPage == PAGE_TPMS ? "TPMS" : "DATA"));

        tmpRect.set(cx - 56f, pillY - 9f, cx - 32f, pillY + 7f);
        fillPaint.setColor(nightMode ? Color.rgb(220, 228, 236) : Color.rgb(42, 54, 68));
        canvas.drawRoundRect(tmpRect, 3f, 3f, fillPaint);

        textBoldPaint.setTextAlign(Paint.Align.CENTER);
        textBoldPaint.setTextSize(9.5f);
        textBoldPaint.setColor(nightMode ? Color.rgb(16, 20, 26) : Color.WHITE);
        canvas.drawText(okLbl, cx - 44f, pillY + 2.5f, textBoldPaint);

        textBoldPaint.setTextAlign(Paint.Align.LEFT);
        textBoldPaint.setTextSize(11.5f);
        textBoldPaint.setColor(mainTxt);
        canvas.drawText(menuLbl + " · " + pageLbl, cx - 26f, pillY + 3f, textBoldPaint);
    }

    private void drawAdasRoadAndSuv(Canvas canvas, float w, float mainH, float cx, CanSensors s,
                                    int crimson, int amber) {
        // Superficie suave radial bajo la carretera
        tmpRect.set(cx - w * 0.24f, mainH * 0.44f, cx + w * 0.24f, mainH * 1.02f);
        canvas.drawOval(tmpRect, asphaltPaint);

        // Carretera en perspectiva con leve desplazamiento por ángulo de volante
        float steerOffset = Math.max(-28f, Math.min(28f, dispSteer * 0.08f));
        float farY = 70f;
        float nearY = mainH - 8f;
        float farHalfW = 19f;
        float nearHalfW = 104f;
        float farCx = cx + steerOffset;

        // Pavimento central
        tmpPath.reset();
        tmpPath.moveTo(farCx - farHalfW, farY);
        tmpPath.lineTo(farCx + farHalfW, farY);
        tmpPath.lineTo(cx + nearHalfW, nearY);
        tmpPath.lineTo(cx - nearHalfW, nearY);
        tmpPath.close();
        canvas.drawPath(tmpPath, laneFillPaint);

        // Bordes oscuros de carril
        strokePaint.setStrokeWidth(7.5f);
        strokePaint.setColor(nightMode ? Color.rgb(16, 18, 24) : Color.rgb(68, 76, 88));
        canvas.drawLine(farCx - farHalfW - 4f, farY, cx - nearHalfW - 8f, nearY, strokePaint);
        canvas.drawLine(farCx + farHalfW + 4f, farY, cx + nearHalfW + 8f, nearY, strokePaint);

        // Líneas blancas interiores de carril
        strokePaint.setStrokeWidth(2.4f);
        strokePaint.setColor(nightMode ? Color.argb(215, 224, 232, 240) : Color.argb(230, 248, 250, 252));
        canvas.drawLine(farCx - farHalfW + 2f, farY, cx - nearHalfW + 4f, nearY, strokePaint);
        canvas.drawLine(farCx + farHalfW - 2f, farY, cx + nearHalfW - 4f, nearY, strokePaint);

        // Ondas translúcidas ADAS / ProPILOT delante del SUV
        for (int i = 0; i < 3; i++) {
            float t = 0.24f + i * 0.105f;
            float wy = farY + (nearY - farY) * t;
            float wx = farCx + (cx - farCx) * t;
            float hw = farHalfW + (nearHalfW - farHalfW) * t * 0.72f;
            float bh = 10f + i * 3f;
            fillPaint.setColor(Color.argb(nightMode ? (130 - i * 18) : (165 - i * 24), 226, 232, 240));
            tmpPath2.reset();
            tmpPath2.moveTo(wx - hw * 0.85f, wy);
            tmpPath2.lineTo(wx + hw * 0.85f, wy);
            tmpPath2.lineTo(wx + hw * 0.94f, wy + bh);
            tmpPath2.lineTo(wx - hw * 0.94f, wy + bh);
            tmpPath2.close();
            canvas.drawPath(tmpPath2, fillPaint);
        }

        // Vista trasera 3D procedural de la Nissan Pathfinder 2026 (blanca perla)
        float suvW = 128f;
        float suvTop = mainH * 0.485f;
        float suvBot = mainH * 0.885f;
        float suvL = cx - suvW * 0.5f;
        float suvR = cx + suvW * 0.5f;

        boolean lightsOn = (s != null && s.isHeadlightsOn());
        boolean braking = (s != null && s.hasValue(CanSensors.TYPE_BRAKE_PEDAL_POSITION)
                && s.getValue(CanSensors.TYPE_BRAKE_PEDAL_POSITION, 0f) > 5f);
        int flashMask = (s != null && s.hasValue(CanSensors.TYPE_FLASH_INDICATOR))
                ? Math.round(s.getValue(CanSensors.TYPE_FLASH_INDICATOR, 0f)) : 0;
        boolean blinkOn = ((blinkTick / 6) % 2) == 0;

        // Sombra en el suelo
        tmpRect.set(suvL - 10f, suvBot - 14f, suvR + 10f, suvBot + 18f);
        canvas.drawOval(tmpRect, suvShadowPaint);

        // Llantas traseras
        fillPaint.setColor(Color.rgb(18, 20, 24));
        tmpRect.set(suvL + 4f, suvBot - 22f, suvL + 24f, suvBot + 4f);
        canvas.drawRoundRect(tmpRect, 5f, 5f, fillPaint);
        tmpRect.set(suvR - 24f, suvBot - 22f, suvR - 4f, suvBot + 4f);
        canvas.drawRoundRect(tmpRect, 5f, 5f, fillPaint);

        // Espejos laterales
        fillPaint.setColor(nightMode ? Color.rgb(220, 226, 232) : Color.rgb(240, 244, 248));
        tmpRect.set(suvL - 10f, suvTop + 26f, suvL + 5f, suvTop + 39f);
        canvas.drawRoundRect(tmpRect, 4f, 4f, fillPaint);
        tmpRect.set(suvR - 5f, suvTop + 26f, suvR + 10f, suvTop + 39f);
        canvas.drawRoundRect(tmpRect, 4f, 4f, fillPaint);

        // Rieles del techo
        fillPaint.setColor(Color.rgb(52, 58, 66));
        canvas.drawRect(suvL + 16f, suvTop - 2f, suvL + 22f, suvTop + 14f, fillPaint);
        canvas.drawRect(suvR - 22f, suvTop - 2f, suvR - 16f, suvTop + 14f, fillPaint);

        // Carrocería principal sculpted SUV
        tmpPath.reset();
        tmpPath.moveTo(suvL + 18f, suvTop);
        tmpPath.lineTo(suvR - 18f, suvTop);
        tmpPath.lineTo(suvR - 4f, suvTop + 46f);
        tmpPath.lineTo(suvR, suvBot - 18f);
        tmpPath.lineTo(suvR - 6f, suvBot - 6f);
        tmpPath.lineTo(suvL + 6f, suvBot - 6f);
        tmpPath.lineTo(suvL, suvBot - 18f);
        tmpPath.lineTo(suvL + 4f, suvTop + 46f);
        tmpPath.close();
        canvas.drawPath(tmpPath, suvBodyPaint);

        // Contorno sutil metálico
        strokePaint.setStrokeWidth(1.2f);
        strokePaint.setColor(nightMode ? Color.argb(120, 255, 255, 255) : Color.argb(120, 72, 82, 96));
        canvas.drawPath(tmpPath, strokePaint);

        // Spoiler superior + 3ra luz de freno
        fillPaint.setColor(nightMode ? Color.rgb(240, 244, 248) : Color.rgb(248, 250, 252));
        tmpRect.set(suvL + 15f, suvTop + 8f, suvR - 15f, suvTop + 18f);
        canvas.drawRoundRect(tmpRect, 5f, 5f, fillPaint);
        fillPaint.setColor(braking ? Color.rgb(255, 36, 42) : Color.rgb(92, 24, 28));
        canvas.drawRect(cx - 18f, suvTop + 13f, cx + 18f, suvTop + 16.5f, fillPaint);

        // Medallón trasero tintado con reflejo y limpiaparabrisas
        tmpPath2.reset();
        tmpPath2.moveTo(suvL + 18f, suvTop + 20f);
        tmpPath2.lineTo(suvR - 18f, suvTop + 20f);
        tmpPath2.lineTo(suvR - 10f, suvTop + 56f);
        tmpPath2.lineTo(suvL + 10f, suvTop + 56f);
        tmpPath2.close();
        canvas.drawPath(tmpPath2, suvGlassPaint);
        // Limpiaparabrisas
        strokePaint.setStrokeWidth(2.2f);
        strokePaint.setColor(Color.rgb(22, 26, 32));
        canvas.drawLine(cx, suvTop + 53f, cx + 22f, suvTop + 47f, strokePaint);

        // Franja negra signature de Pathfinder + calaveras LED horizontales
        float tlY = suvTop + 62f;
        fillPaint.setColor(Color.rgb(20, 24, 30));
        tmpRect.set(suvL + 3f, tlY - 2f, suvR - 3f, tlY + 12f);
        canvas.drawRoundRect(tmpRect, 4f, 4f, fillPaint);

        int tailCol = braking ? Color.rgb(255, 34, 42)
                : (lightsOn ? Color.rgb(226, 32, 42) : Color.rgb(122, 28, 34));
        if (braking || lightsOn) {
            tailGlowPaint.setColor(Color.argb(braking ? 115 : 58, 255, 28, 36));
            tmpRect.set(suvL + 2f, tlY - 6f, suvL + 44f, tlY + 16f);
            canvas.drawRoundRect(tmpRect, 8f, 8f, tailGlowPaint);
            tmpRect.set(suvR - 44f, tlY - 6f, suvR - 2f, tlY + 16f);
            canvas.drawRoundRect(tmpRect, 8f, 8f, tailGlowPaint);
        }
        fillPaint.setColor(tailCol);
        tmpRect.set(suvL + 6f, tlY + 1f, suvL + 40f, tlY + 9f);
        canvas.drawRoundRect(tmpRect, 2.5f, 2.5f, fillPaint);
        tmpRect.set(suvR - 40f, tlY + 1f, suvR - 6f, tlY + 9f);
        canvas.drawRoundRect(tmpRect, 2.5f, 2.5f, fillPaint);

        // Emblema circular Nissan centrado
        strokePaint.setStrokeWidth(1.6f);
        strokePaint.setColor(Color.rgb(220, 226, 232));
        canvas.drawCircle(cx, tlY + 5f, 5.2f, strokePaint);
        canvas.drawLine(cx - 6.5f, tlY + 5f, cx + 6.5f, tlY + 5f, strokePaint);

        // Direccionales traseras ámbar
        if (flashMask != 0 && blinkOn) {
            boolean leftBlink  = (flashMask & 1) != 0 || (flashMask & 4) != 0;
            boolean rightBlink = (flashMask & 2) != 0 || (flashMask & 4) != 0;
            fillPaint.setColor(amber);
            if (leftBlink) {
                canvas.drawRoundRect(makeTmpRect(suvL + 6f, tlY + 9.5f, suvL + 22f, tlY + 13.5f), 2f, 2f, fillPaint);
            }
            if (rightBlink) {
                canvas.drawRoundRect(makeTmpRect(suvR - 22f, tlY + 9.5f, suvR - 6f, tlY + 13.5f), 2f, 2f, fillPaint);
            }
        }

        // Nicho de placa
        fillPaint.setColor(nightMode ? Color.rgb(198, 206, 214) : Color.rgb(212, 220, 228));
        tmpRect.set(cx - 18f, tlY + 18f, cx + 18f, tlY + 32f);
        canvas.drawRoundRect(tmpRect, 2f, 2f, fillPaint);
        strokePaint.setStrokeWidth(1.0f);
        strokePaint.setColor(Color.rgb(110, 118, 128));
        canvas.drawRoundRect(tmpRect, 2f, 2f, strokePaint);

        // Difusor inferior negro + placa protectora plateada
        fillPaint.setColor(Color.rgb(24, 28, 34));
        tmpRect.set(suvL + 5f, suvBot - 22f, suvR - 5f, suvBot - 6f);
        canvas.drawRoundRect(tmpRect, 4f, 4f, fillPaint);
        fillPaint.setColor(Color.rgb(154, 162, 172));
        tmpRect.set(cx - 32f, suvBot - 15f, cx + 32f, suvBot - 8f);
        canvas.drawRoundRect(tmpRect, 2f, 2f, fillPaint);
    }

    private void drawCenterTpmsPage(Canvas canvas, float w, float mainH, float cx, CanSensors s,
                                    int mainTxt, int mutedTxt, int green, int amber, int crimson, int cyan) {
        textBoldPaint.setTextAlign(Paint.Align.CENTER);
        textBoldPaint.setTextSize(13f);
        textBoldPaint.setColor(mutedTxt);
        canvas.drawText(I18n.t("PRESIÓN DE LLANTAS (PSI)", "TIRE PRESSURE (PSI)"), cx, 64f, textBoldPaint);

        // Silueta superior SUV
        float carW = 68f;
        float carH = 152f;
        float cy = mainH * 0.54f;
        tmpRect.set(cx - carW * 0.5f, cy - carH * 0.5f, cx + carW * 0.5f, cy + carH * 0.5f);
        fillPaint.setColor(nightMode ? Color.rgb(22, 28, 36) : Color.rgb(206, 216, 228));
        canvas.drawRoundRect(tmpRect, 18f, 18f, fillPaint);
        strokePaint.setStrokeWidth(2.0f);
        strokePaint.setColor(nightMode ? Color.rgb(212, 220, 232) : Color.rgb(52, 66, 82));
        canvas.drawRoundRect(tmpRect, 18f, 18f, strokePaint);
        // Techo
        fillPaint.setColor(nightMode ? Color.rgb(12, 16, 22) : Color.rgb(154, 170, 190));
        tmpRect.set(cx - carW * 0.34f, cy - carH * 0.28f, cx + carW * 0.34f, cy + carH * 0.30f);
        canvas.drawRoundRect(tmpRect, 9f, 9f, fillPaint);

        drawTpmsCallout(canvas, cx - 88f, cy - 48f, "FL", s, CanSensors.TYPE_TIRE_PRESSURE_DATA_FL,
                Paint.Align.CENTER, mainTxt, mutedTxt, green, amber, crimson);
        drawTpmsCallout(canvas, cx + 88f, cy - 48f, "FR", s, CanSensors.TYPE_TIRE_PRESSURE_DATA_FR,
                Paint.Align.CENTER, mainTxt, mutedTxt, green, amber, crimson);
        drawTpmsCallout(canvas, cx - 88f, cy + 52f, "RL", s, CanSensors.TYPE_TIRE_PRESSURE_DATA_RL,
                Paint.Align.CENTER, mainTxt, mutedTxt, green, amber, crimson);
        drawTpmsCallout(canvas, cx + 88f, cy + 52f, "RR", s, CanSensors.TYPE_TIRE_PRESSURE_DATA_RR,
                Paint.Align.CENTER, mainTxt, mutedTxt, green, amber, crimson);
    }

    private void drawTpmsCallout(Canvas canvas, float x, float y, String tag, CanSensors s, int type,
                                 Paint.Align align, int mainTxt, int mutedTxt, int green, int amber, int crimson) {
        boolean has = (s != null && s.hasValue(type));
        float p = has ? s.getValue(type, 0f) : 0f;
        int col = mutedTxt;
        String val = "--.-";
        if (has && p > 0.1f) {
            val = String.format(Locale.US, "%.1f", p);
            col = (p < 25f || p > 48f) ? crimson : (p < 28f || p > 45f ? amber : green);
        }
        textBoldPaint.setTextAlign(align);
        textBoldPaint.setTextSize(10.5f);
        textBoldPaint.setColor(mutedTxt);
        canvas.drawText(tag, x, y - 16f, textBoldPaint);

        textBoldPaint.setTextSize(22f);
        textBoldPaint.setColor(has && p > 0.1f ? col : mainTxt);
        canvas.drawText(val, x, y + 6f, textBoldPaint);
    }

    private void drawCenterTelemetryPage(Canvas canvas, float w, float mainH, float cx, CanSensors s,
                                         int mainTxt, int mutedTxt, int green, int amber, int crimson, int cyan) {
        textBoldPaint.setTextAlign(Paint.Align.CENTER);
        textBoldPaint.setTextSize(13f);
        textBoldPaint.setColor(mutedTxt);
        canvas.drawText(I18n.t("TELEMETRÍA EN VIVO", "LIVE TELEMETRY"), cx, 64f, textBoldPaint);

        float left = cx - 122f;
        float barW = 244f;
        float startY = 96f;
        float rowStep = 44f;

        float trq = (s != null && s.hasValue(CanSensors.TYPE_EFFECTIVE_TORQUE)) ? s.getValue(CanSensors.TYPE_EFFECTIVE_TORQUE, 0f) : 0f;
        boolean hasTrq = (s != null && s.hasValue(CanSensors.TYPE_EFFECTIVE_TORQUE));
        drawHBarMetric(canvas, left, startY, barW, I18n.t("PAR MOTOR", "TORQUE"),
                hasTrq ? String.format(Locale.US, "%.0f N·m", trq) : "---",
                clamp01(Math.abs(trq) / 400f), crimson, mainTxt, mutedTxt);

        float oilPsi = (s != null && s.hasValue(CanSensors.TYPE_ENGINE_OIL_PRESSURE))
                ? s.getValue(CanSensors.TYPE_ENGINE_OIL_PRESSURE, 0f) * 145.04f : 0f;
        boolean hasOilP = (s != null && s.hasValue(CanSensors.TYPE_ENGINE_OIL_PRESSURE));
        drawHBarMetric(canvas, left, startY + rowStep, barW, I18n.t("PRES. ACEITE", "OIL PRESS"),
                hasOilP ? String.format(Locale.US, "%.0f PSI", oilPsi) : "---",
                clamp01(oilPsi / 90f), (hasOilP && oilPsi < 10f && dispRpm > 900f) ? crimson : cyan, mainTxt, mutedTxt);

        float thr = (s != null && s.hasValue(CanSensors.TYPE_ACCELERATOR_PEDAL_POSITION))
                ? Math.min(100f, s.getValue(CanSensors.TYPE_ACCELERATOR_PEDAL_POSITION, 0f)) : 0f;
        boolean hasThr = (s != null && s.hasValue(CanSensors.TYPE_ACCELERATOR_PEDAL_POSITION));
        drawHBarMetric(canvas, left, startY + rowStep * 2f, barW, I18n.t("ACELERADOR", "THROTTLE"),
                hasThr ? String.format(Locale.US, "%.0f %%", thr) : "---",
                clamp01(thr / 100f), thr > 70f ? amber : green, mainTxt, mutedTxt);

        float avg = (s != null && s.hasValue(CanSensors.TYPE_AVERAGE_OF_FUEL_CONSUMPTION))
                ? s.getValue(CanSensors.TYPE_AVERAGE_OF_FUEL_CONSUMPTION, 0f) : 0f;
        boolean hasAvg = (avg > 0f && avg < 400f);
        drawHBarMetric(canvas, left, startY + rowStep * 3f, barW, I18n.t("CONSUMO PROM.", "AVG ECON"),
                hasAvg ? String.format(Locale.US, "%.1f km/L", avg) : "---",
                hasAvg ? clamp01(avg / 20f) : 0f, green, mainTxt, mutedTxt);

        float eco = (s != null && s.hasValue(CanSensors.TYPE_ECO_MODE))
                ? s.getValue(CanSensors.TYPE_ECO_MODE, 0f) : 0f;
        boolean hasEco = (s != null && s.hasValue(CanSensors.TYPE_ECO_MODE));
        drawHBarMetric(canvas, left, startY + rowStep * 4f, barW, "ECO SCORE",
                hasEco ? String.format(Locale.US, "%.0f / 100", eco) : "---",
                clamp01(eco / 100f), green, mainTxt, mutedTxt);
    }

    private void drawHBarMetric(Canvas canvas, float x, float y, float w, String label,
                                String value, float frac, int barCol, int mainTxt, int mutedTxt) {
        textBoldPaint.setTextAlign(Paint.Align.LEFT);
        textBoldPaint.setTextSize(10.5f);
        textBoldPaint.setColor(mutedTxt);
        canvas.drawText(label, x, y, textBoldPaint);

        textMonoPaint.setTextAlign(Paint.Align.RIGHT);
        textMonoPaint.setTextSize(12.5f);
        textMonoPaint.setColor(mainTxt);
        canvas.drawText(value, x + w, y, textMonoPaint);

        fillPaint.setColor(nightMode ? Color.rgb(30, 36, 46) : Color.rgb(206, 214, 226));
        tmpRect.set(x, y + 6f, x + w, y + 14f);
        canvas.drawRoundRect(tmpRect, 3f, 3f, fillPaint);

        if (frac > 0.01f) {
            fillPaint.setColor(barCol);
            tmpRect.set(x, y + 6f, x + w * frac, y + 14f);
            canvas.drawRoundRect(tmpRect, 3f, 3f, fillPaint);
        }
    }

    private void drawBottomBar(Canvas canvas, float w, float h, float mainH, float cx, CanSensors s,
                               int mainTxt, int mutedTxt, int crimson, int amber, int cyan) {
        // Línea divisora fina inferior
        dividerPaint.setColor(nightMode ? Color.argb(145, 220, 228, 238) : Color.argb(150, 96, 112, 130));
        canvas.drawLine(w * 0.06f, mainH, w * 0.94f, mainH, dividerPaint);

        // 1. Barra lineal Refrigerante (abajo izquierda)
        boolean hasCool = (s != null && s.hasValue(CanSensors.TYPE_ENGINE_COOLANT_TEMPERATURE));
        drawLinearTempBar(canvas, 20f, h - 30f, w * 0.21f, "C", "H",
                I18n.t("REFRIG.", "COOL"),
                hasCool ? clamp01((dispCoolant - 50f) / 80f) : 0f,
                hasCool ? String.format(Locale.US, "%.0f°", dispCoolant) : "",
                dispCoolant >= 108f ? crimson : (dispCoolant >= 100f ? amber : mainTxt),
                mainTxt, mutedTxt, crimson);

        // 2. Odómetro (abajo centro-izquierda)
        String odoStr = (s != null && s.hasValue(CanSensors.TYPE_DISTANCETOTALIZER))
                ? String.format(Locale.US, "%.0f km", s.getValue(CanSensors.TYPE_DISTANCETOTALIZER, 0f))
                : "--- km";
        textBoldPaint.setTextAlign(Paint.Align.CENTER);
        textBoldPaint.setTextSize(17f);
        textBoldPaint.setColor(mainTxt);
        canvas.drawText(odoStr, w * 0.355f, h - 28f, textBoldPaint);

        // 3. Icono bomba de gasolina + Autonomía DTE (abajo centro-derecha)
        boolean fuelLow = (s != null && s.isFuelLow());
        String dteStr = "--- km";
        if (s != null && s.hasValue(CanSensors.TYPE_DISTANCE_TO_EMPTY)) {
            float dte = s.getValue(CanSensors.TYPE_DISTANCE_TO_EMPTY, 0f);
            if (dte > 0f && dte < 6553.0f) {
                dteStr = String.format(Locale.US, "%.0f km", dte);
            } else if (fuelLow) {
                dteStr = I18n.t("BAJO", "LOW");
            }
        }
        int fuelCol = fuelLow ? crimson : mainTxt;
        drawFuelPumpIcon(canvas, w * 0.545f, h - 34f, fuelCol);
        textBoldPaint.setTextAlign(Paint.Align.LEFT);
        textBoldPaint.setTextSize(17f);
        textBoldPaint.setColor(fuelCol);
        canvas.drawText(dteStr, w * 0.562f, h - 28f, textBoldPaint);

        // 4. Barra lineal Temperatura de Aceite (abajo derecha)
        boolean hasOil = (s != null && s.hasValue(CanSensors.TYPE_ENGINE_OIL_TEMPERATURE));
        drawLinearTempBar(canvas, w * 0.715f, h - 30f, w * 0.175f, "C", "H",
                I18n.t("ACEITE", "OIL"),
                hasOil ? clamp01((dispOilTemp - 50f) / 100f) : 0f,
                hasOil ? String.format(Locale.US, "%.0f°", dispOilTemp) : "",
                dispOilTemp >= 122f ? crimson : (dispOilTemp >= 112f ? amber : mainTxt),
                mainTxt, mutedTxt, crimson);

        // 5. Velocidad secundaria MPH (extremo inferior derecho)
        int mph = Math.round(dispSpeed * 0.621371f);
        textBoldPaint.setTextAlign(Paint.Align.CENTER);
        textBoldPaint.setTextSize(16.5f);
        textBoldPaint.setColor(mainTxt);
        canvas.drawText(String.valueOf(mph), w * 0.952f, h - 36f, textBoldPaint);
        textBoldPaint.setTextSize(10.5f);
        textBoldPaint.setColor(mutedTxt);
        canvas.drawText("MPH", w * 0.952f, h - 21f, textBoldPaint);
    }

    private void drawLinearTempBar(Canvas canvas, float x, float y, float bw,
                                   String leftLbl, String rightLbl, String midLbl,
                                   float frac, String valLbl, int fillCol,
                                   int mainTxt, int mutedTxt, int crimson) {
        // Etiquetas C y H
        textBoldPaint.setTextAlign(Paint.Align.LEFT);
        textBoldPaint.setTextSize(11f);
        textBoldPaint.setColor(mutedTxt);
        canvas.drawText(leftLbl, x, y - 8f, textBoldPaint);

        textBoldPaint.setTextAlign(Paint.Align.RIGHT);
        textBoldPaint.setColor(crimson);
        canvas.drawText(rightLbl, x + bw, y - 8f, textBoldPaint);

        textBoldPaint.setTextAlign(Paint.Align.CENTER);
        textBoldPaint.setTextSize(10f);
        textBoldPaint.setColor(mutedTxt);
        canvas.drawText(valLbl.length() > 0 ? midLbl + " " + valLbl : midLbl,
                x + bw * 0.5f, y - 8f, textBoldPaint);

        // Pista
        fillPaint.setColor(nightMode ? Color.rgb(34, 40, 48) : Color.rgb(198, 206, 218));
        canvas.drawRect(x, y, x + bw, y + 7.5f, fillPaint);

        // Tapa roja fija en extremo H
        fillPaint.setColor(crimson);
        canvas.drawRect(x + bw - bw * 0.14f, y, x + bw, y + 7.5f, fillPaint);

        // Relleno activo
        if (frac > 0.01f) {
            fillPaint.setColor(fillCol);
            canvas.drawRect(x, y, x + bw * frac, y + 7.5f, fillPaint);
        }

        // Borde inferior sutil con marca media
        strokePaint.setStrokeWidth(1.2f);
        strokePaint.setColor(mainTxt);
        canvas.drawLine(x + bw * 0.5f, y - 2f, x + bw * 0.5f, y + 9.5f, strokePaint);
    }

    private void drawFuelPumpIcon(Canvas canvas, float x, float y, int col) {
        fillPaint.setColor(col);
        strokePaint.setColor(col);
        strokePaint.setStrokeWidth(1.5f);
        tmpRect.set(x - 6f, y - 8f, x + 5f, y + 7f);
        canvas.drawRoundRect(tmpRect, 1.5f, 1.5f, strokePaint);
        canvas.drawRect(x - 4f, y - 5.5f, x + 3f, y - 0.5f, fillPaint);
        canvas.drawLine(x + 5f, y - 3f, x + 8.5f, y - 1f, strokePaint);
        canvas.drawLine(x + 8.5f, y - 1f, x + 8.5f, y + 5f, strokePaint);
        canvas.drawLine(x - 8f, y + 7f, x + 7f, y + 7f, strokePaint);
    }

    private void drawOilCanIcon(Canvas canvas, float x, float y, int col) {
        strokePaint.setColor(col);
        strokePaint.setStrokeWidth(1.8f);
        tmpPath.reset();
        tmpPath.moveTo(x - 10f, y + 3f);
        tmpPath.lineTo(x - 6f, y - 2f);
        tmpPath.lineTo(x + 4f, y - 2f);
        tmpPath.lineTo(x + 11f, y - 5f);
        tmpPath.lineTo(x + 7f, y + 3f);
        tmpPath.close();
        canvas.drawPath(tmpPath, strokePaint);
        canvas.drawLine(x - 2f, y - 2f, x - 2f, y - 5.5f, strokePaint);
        canvas.drawLine(x - 5f, y - 5.5f, x + 1f, y - 5.5f, strokePaint);
    }

    private void drawTpmsIcon(Canvas canvas, float x, float y, int col) {
        strokePaint.setColor(col);
        strokePaint.setStrokeWidth(1.8f);
        tmpRect.set(x - 8f, y - 6f, x + 8f, y + 6f);
        canvas.drawArc(tmpRect, 130f, -260f, false, strokePaint);
        canvas.drawLine(x - 6f, y + 6f, x + 6f, y + 6f, strokePaint);
        textBoldPaint.setTextAlign(Paint.Align.CENTER);
        textBoldPaint.setTextSize(10.5f);
        textBoldPaint.setColor(col);
        canvas.drawText("!", x, y + 3.5f, textBoldPaint);
    }

    private void drawDoorIcon(Canvas canvas, float x, float y, int col) {
        strokePaint.setColor(col);
        strokePaint.setStrokeWidth(1.6f);
        tmpRect.set(x - 5f, y - 7f, x + 5f, y + 7f);
        canvas.drawRoundRect(tmpRect, 2.5f, 2.5f, strokePaint);
        canvas.drawLine(x - 5f, y - 1f, x - 11f, y + 3f, strokePaint);
        canvas.drawLine(x + 5f, y - 1f, x + 11f, y + 3f, strokePaint);
    }

    private RectF makeTmpRect(float l, float t, float r, float b) {
        tmpRect2.set(l, t, r, b);
        return tmpRect2;
    }

    private boolean isTpmsAlert(CanSensors s) {
        if (s == null) return false;
        if (s.hasValue(CanSensors.TYPE_LOW_TIRE_PRESSURE)
                && Math.round(s.getValue(CanSensors.TYPE_LOW_TIRE_PRESSURE, 0f)) != 0) return true;
        if (s.hasValue(CanSensors.TYPE_FLAT_TIRE)
                && Math.round(s.getValue(CanSensors.TYPE_FLAT_TIRE, 0f)) != 0) return true;
        int[] tpmsTypes = new int[] {
            CanSensors.TYPE_TIRE_PRESSURE_DATA_FL,
            CanSensors.TYPE_TIRE_PRESSURE_DATA_FR,
            CanSensors.TYPE_TIRE_PRESSURE_DATA_RL,
            CanSensors.TYPE_TIRE_PRESSURE_DATA_RR
        };
        for (int i = 0; i < tpmsTypes.length; i++) {
            if (s.hasValue(tpmsTypes[i])) {
                float p = s.getValue(tpmsTypes[i], 0f);
                if (p > 0.1f && (p < 28f || p > 45f)) return true;
            }
        }
        return false;
    }

    private boolean hasAnyVehicleAlert(CanSensors s) {
        if (s == null) return false;
        if (s.isFuelLow() || s.isHandBrakeOn() || isTpmsAlert(s)) return true;
        if (s.hasValue(CanSensors.TYPE_DOOR_SW)
                && Math.round(s.getValue(CanSensors.TYPE_DOOR_SW, 0f)) != 0) return true;
        return false;
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }
}
