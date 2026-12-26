package com.pathfinder.dashboardr52;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/**
 * Medidor analógico semicircular compacto (180°) estilo "Timeless Japanese Futurism"
 * para temperatura de refrigerante (C–H), temperatura de aceite (C–H) y combustible (E–F).
 * 100 % compatible con Android 2.3.7 (API 10).
 */
public class MiniAnalogGaugeView extends View {

    private String title;
    private final String leftLabel;
    private final String midLabel;
    private final String rightLabel;
    private final float minValue;
    private final float maxValue;
    private final float warnThreshold;
    private final float dangerThreshold;
    private final boolean dangerAtHigh; // true = Temp (rojo en H), false = Fuel (rojo en E)

    private float targetValue;
    private float displayedValue;
    private boolean hasSignal = false;
    private boolean alertOverride = false;
    private String valueText = "---";
    private boolean nightMode = true;

    private float cx, cy, radius;
    private final RectF arcRect = new RectF();
    private final Path needlePath = new Path();

    private final Paint trackPaint      = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint       = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activeArcPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint zonePaint       = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickMajorPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickMinorPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint titlePaint      = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint endLabelPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint midLabelPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint      = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint needleGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint needlePaint     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint needleCorePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hubFillPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hubRingPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);

    private static final float START_ANGLE = 180f;
    private static final float SWEEP_ANGLE = 180f;

    public MiniAnalogGaugeView(Context ctx, String title,
                               String leftLabel, String midLabel, String rightLabel,
                               float minValue, float maxValue,
                               float warnThreshold, float dangerThreshold,
                               boolean dangerAtHigh) {
        super(ctx);
        this.title = title;
        this.leftLabel = leftLabel;
        this.midLabel = midLabel;
        this.rightLabel = rightLabel;
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.warnThreshold = warnThreshold;
        this.dangerThreshold = dangerThreshold;
        this.dangerAtHigh = dangerAtHigh;
        this.targetValue = minValue;
        this.displayedValue = minValue;
        initPaints();
    }

    private void initPaints() {
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeCap(Paint.Cap.BUTT);

        glowPaint.setStyle(Paint.Style.STROKE);
        glowPaint.setStrokeCap(Paint.Cap.BUTT);

        activeArcPaint.setStyle(Paint.Style.STROKE);
        activeArcPaint.setStrokeCap(Paint.Cap.BUTT);

        zonePaint.setStyle(Paint.Style.STROKE);
        zonePaint.setStrokeCap(Paint.Cap.BUTT);

        tickMajorPaint.setStyle(Paint.Style.STROKE);
        tickMinorPaint.setStyle(Paint.Style.STROKE);

        titlePaint.setTextAlign(Paint.Align.CENTER);
        titlePaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));

        endLabelPaint.setTextAlign(Paint.Align.CENTER);
        endLabelPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));

        midLabelPaint.setTextAlign(Paint.Align.CENTER);
        midLabelPaint.setTypeface(Typeface.SANS_SERIF);

        valuePaint.setTextAlign(Paint.Align.CENTER);
        valuePaint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));

        needleGlowPaint.setStyle(Paint.Style.FILL);
        needlePaint.setStyle(Paint.Style.FILL);
        needleCorePaint.setStyle(Paint.Style.FILL);

        hubFillPaint.setStyle(Paint.Style.FILL);
        hubRingPaint.setStyle(Paint.Style.STROKE);

        applyThemeColors();
    }

    public void setTitle(String title) {
        if (title != null && !title.equals(this.title)) {
            this.title = title;
            invalidate();
        }
    }

    public void setNightMode(boolean night) {
        if (this.nightMode != night) {
            this.nightMode = night;
            applyThemeColors();
            invalidate();
        }
    }

    public void setValue(float value, boolean signalPresent, String formattedText, boolean forceAlert) {
        float clamped = value;
        if (clamped < minValue) clamped = minValue;
        if (clamped > maxValue) clamped = maxValue;
        float nextTarget = signalPresent ? clamped : minValue;
        String nextText = (formattedText != null) ? formattedText : "---";

        boolean dirty = (signalPresent != this.hasSignal)
                || (forceAlert != this.alertOverride)
                || !nextText.equals(this.valueText);

        this.targetValue = nextTarget;
        this.hasSignal = signalPresent;
        this.valueText = nextText;
        this.alertOverride = forceAlert;

        if (dirty) {
            invalidate();
        }
    }

    public boolean tickAnimation() {
        float diff = targetValue - displayedValue;
        if (Math.abs(diff) < 0.08f) {
            if (displayedValue != targetValue) {
                displayedValue = targetValue;
                invalidate();
                return true;
            }
            return false;
        }
        displayedValue += diff * 0.25f;
        invalidate();
        return true;
    }

    private void applyThemeColors() {
        if (nightMode) {
            trackPaint.setColor(Color.rgb(22, 32, 44));
            tickMajorPaint.setColor(Color.rgb(212, 226, 242));
            tickMinorPaint.setColor(Color.rgb(74, 92, 112));
            titlePaint.setColor(Color.rgb(138, 160, 186));
            midLabelPaint.setColor(Color.rgb(108, 128, 150));
            needleGlowPaint.setColor(Color.argb(65, 240, 118, 52));
            needlePaint.setColor(Color.rgb(236, 112, 46));
            needleCorePaint.setColor(Color.rgb(255, 224, 196));
            hubFillPaint.setColor(Color.rgb(10, 14, 20));
            hubRingPaint.setColor(Color.rgb(98, 126, 152));
        } else {
            trackPaint.setColor(Color.rgb(206, 216, 228));
            tickMajorPaint.setColor(Color.rgb(28, 38, 52));
            tickMinorPaint.setColor(Color.rgb(132, 146, 164));
            titlePaint.setColor(Color.rgb(74, 90, 108));
            midLabelPaint.setColor(Color.rgb(96, 110, 128));
            needleGlowPaint.setColor(Color.argb(55, 212, 86, 28));
            needlePaint.setColor(Color.rgb(212, 82, 26));
            needleCorePaint.setColor(Color.rgb(255, 235, 220));
            hubFillPaint.setColor(Color.rgb(242, 246, 250));
            hubRingPaint.setColor(Color.rgb(112, 126, 144));
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        cx = w * 0.5f;
        cy = h * 0.72f;
        radius = Math.min(w * 0.39f, (cy - 18f) * 0.94f);
        if (radius < 16f) radius = 16f;

        float arcStroke = Math.max(4.5f, radius * 0.115f);
        trackPaint.setStrokeWidth(arcStroke);
        activeArcPaint.setStrokeWidth(arcStroke);
        zonePaint.setStrokeWidth(arcStroke);
        glowPaint.setStrokeWidth(arcStroke * 2.0f);

        tickMajorPaint.setStrokeWidth(Math.max(1.4f, radius * 0.032f));
        tickMinorPaint.setStrokeWidth(Math.max(1.0f, radius * 0.02f));
        hubRingPaint.setStrokeWidth(Math.max(1.2f, radius * 0.03f));

        titlePaint.setTextSize(Math.max(9.5f, Math.min(11.5f, h * 0.11f)));
        endLabelPaint.setTextSize(Math.max(9.5f, radius * 0.22f));
        midLabelPaint.setTextSize(Math.max(8.5f, radius * 0.19f));
        valuePaint.setTextSize(Math.max(11.5f, Math.min(14.5f, h * 0.14f)));

        arcRect.set(cx - radius, cy - radius, cx + radius, cy + radius);
    }

    private int resolveStatusColor() {
        int normalTxt = nightMode ? Color.rgb(240, 246, 252) : Color.rgb(20, 28, 38);
        int cyan      = nightMode ? Color.rgb(56, 212, 255)  : Color.rgb(0, 134, 178);
        int green     = nightMode ? Color.rgb(66, 222, 138)  : Color.rgb(22, 152, 86);
        int amber     = nightMode ? Color.rgb(255, 182, 48)  : Color.rgb(204, 122, 14);
        int red       = nightMode ? Color.rgb(246, 68, 58)   : Color.rgb(208, 38, 38);

        if (!hasSignal) return normalTxt;
        if (alertOverride) return red;
        if (dangerAtHigh) {
            if (displayedValue >= dangerThreshold) return red;
            if (displayedValue >= warnThreshold)   return amber;
            if (displayedValue <= minValue + (maxValue - minValue) * 0.15f) return cyan;
            return green;
        } else {
            if (displayedValue <= dangerThreshold) return red;
            if (displayedValue <= warnThreshold)   return amber;
            return cyan;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0 || radius <= 0f) return;

        int cyan  = nightMode ? Color.rgb(56, 212, 255) : Color.rgb(0, 134, 178);
        int amber = nightMode ? Color.rgb(236, 156, 44) : Color.rgb(204, 122, 14);
        int red   = nightMode ? Color.rgb(232, 62, 54)  : Color.rgb(206, 42, 42);

        // 1. Título superior
        canvas.drawText(title, cx, titlePaint.getTextSize() + 1.5f, titlePaint);

        // 2. Pista semicircular base
        canvas.drawArc(arcRect, START_ANGLE, SWEEP_ANGLE, false, trackPaint);

        // 3. Zonas de advertencia / peligro
        float span = maxValue - minValue;
        if (dangerAtHigh) {
            // Zona fría azul suave a la izquierda (0..15 %)
            zonePaint.setColor(Color.argb(145, Color.red(cyan), Color.green(cyan), Color.blue(cyan)));
            canvas.drawArc(arcRect, START_ANGLE, SWEEP_ANGLE * 0.14f, false, zonePaint);

            // Zona ámbar y roja a la derecha (H)
            float warnFrac   = Math.max(0f, Math.min(1f, (warnThreshold - minValue) / span));
            float dangerFrac = Math.max(0f, Math.min(1f, (dangerThreshold - minValue) / span));
            zonePaint.setColor(amber);
            canvas.drawArc(arcRect, START_ANGLE + SWEEP_ANGLE * warnFrac,
                    SWEEP_ANGLE * Math.max(0f, dangerFrac - warnFrac), false, zonePaint);
            zonePaint.setColor(red);
            canvas.drawArc(arcRect, START_ANGLE + SWEEP_ANGLE * dangerFrac,
                    SWEEP_ANGLE * Math.max(0f, 1f - dangerFrac), false, zonePaint);
        } else {
            // Combustible: zona roja de reserva a la izquierda (E) + ámbar
            float dangerFrac = Math.max(0f, Math.min(1f, (dangerThreshold - minValue) / span));
            float warnFrac   = Math.max(0f, Math.min(1f, (warnThreshold - minValue) / span));
            zonePaint.setColor(red);
            canvas.drawArc(arcRect, START_ANGLE, SWEEP_ANGLE * dangerFrac, false, zonePaint);
            zonePaint.setColor(amber);
            canvas.drawArc(arcRect, START_ANGLE + SWEEP_ANGLE * dangerFrac,
                    SWEEP_ANGLE * Math.max(0f, warnFrac - dangerFrac), false, zonePaint);
        }

        // 4. Arco activo con resplandor Andon
        float norm = (displayedValue - minValue) / span;
        if (norm < 0f) norm = 0f;
        if (norm > 1f) norm = 1f;
        int statusCol = resolveStatusColor();
        if (hasSignal && norm > 0.01f) {
            glowPaint.setColor(Color.argb(46, Color.red(statusCol), Color.green(statusCol), Color.blue(statusCol)));
            activeArcPaint.setColor(statusCol);
            canvas.drawArc(arcRect, START_ANGLE, SWEEP_ANGLE * norm, false, glowPaint);
            canvas.drawArc(arcRect, START_ANGLE, SWEEP_ANGLE * norm, false, activeArcPaint);
        }

        // 5. Marcas de graduación (8 divisiones)
        for (int i = 0; i <= 8; i++) {
            float frac = i / 8.0f;
            double rad = Math.toRadians(START_ANGLE + SWEEP_ANGLE * frac);
            float cos = (float) Math.cos(rad);
            float sin = (float) Math.sin(rad);
            boolean isMajor = (i % 2 == 0);
            float outerR = radius * 0.90f;
            float innerR = isMajor ? radius * 0.72f : radius * 0.80f;
            canvas.drawLine(cx + cos * innerR, cy + sin * innerR,
                            cx + cos * outerR, cy + sin * outerR,
                            isMajor ? tickMajorPaint : tickMinorPaint);
        }

        // 6. Etiquetas de extremos (C/H o E/F) y marca central
        endLabelPaint.setColor(dangerAtHigh ? cyan : red);
        canvas.drawText(leftLabel, cx - radius - endLabelPaint.getTextSize() * 0.55f, cy + 3f, endLabelPaint);

        endLabelPaint.setColor(dangerAtHigh ? red : cyan);
        canvas.drawText(rightLabel, cx + radius + endLabelPaint.getTextSize() * 0.55f, cy + 3f, endLabelPaint);

        if (midLabel != null && midLabel.length() > 0) {
            canvas.drawText(midLabel, cx, cy - radius * 0.44f, midLabelPaint);
        }

        // 7. Aguja analógica luminosa
        float needleDeg = START_ANGLE + SWEEP_ANGLE * norm;
        canvas.save();
        canvas.rotate(needleDeg, cx, cy);

        needlePath.reset();
        needlePath.moveTo(cx + radius * 0.08f, cy - radius * 0.065f);
        needlePath.lineTo(cx + radius * 0.84f, cy);
        needlePath.lineTo(cx + radius * 0.08f, cy + radius * 0.065f);
        needlePath.close();
        canvas.drawPath(needlePath, needleGlowPaint);

        needlePath.reset();
        needlePath.moveTo(cx + radius * 0.06f, cy - radius * 0.038f);
        needlePath.lineTo(cx + radius * 0.83f, cy);
        needlePath.lineTo(cx + radius * 0.06f, cy + radius * 0.038f);
        needlePath.close();
        canvas.drawPath(needlePath, needlePaint);

        needlePath.reset();
        needlePath.moveTo(cx + radius * 0.10f, cy - radius * 0.015f);
        needlePath.lineTo(cx + radius * 0.78f, cy);
        needlePath.lineTo(cx + radius * 0.10f, cy + radius * 0.015f);
        needlePath.close();
        canvas.drawPath(needlePath, needleCorePaint);

        canvas.restore();

        // 8. Pivote central
        canvas.drawCircle(cx, cy, radius * 0.125f, hubFillPaint);
        canvas.drawCircle(cx, cy, radius * 0.125f, hubRingPaint);
        canvas.drawCircle(cx, cy, radius * 0.042f, needlePaint);

        // 9. Lectura digital compacta debajo del pivote
        valuePaint.setColor(statusCol);
        canvas.drawText(valueText, cx, h - 5f, valuePaint);
    }
}
