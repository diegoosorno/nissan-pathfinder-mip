package com.pathfinder.dashboardr52;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

import java.util.Locale;

/**
 * Instrumento analógico minimalista inspirado en "Timeless Japanese Futurism"
 * (Nissan Ariya / Pathfinder R53 / Murano 2025 — Classic View).
 *
 * Características:
 *  - Fondo obsidiana profundo con halo radial sutil estilo Andon (sin biseles pesados).
 *  - Aro perimetral ultrafino (hairline) y arco de progreso luminoso cian -> cobre Akatsuki.
 *  - Marcas finas de alta precisión, tipografía limpia y aguja estilizada con brillo sutil.
 *  - Lectura digital flotante sin caja pesada; 100 % compatible con Android 2.3.7 (API 10).
 */
public class AnalogGaugeView extends View {

    private String title;
    private final String unit;
    private final float minValue;
    private final float maxValue;
    private final float majorStep;
    private final int minorDivs;
    private final float redlineStart;
    private final float labelDivisor;
    private final String digitalFormat;

    private float targetValue = 0f;
    private float displayedValue = 0f;
    private boolean hasSignal = false;
    private boolean nightMode = true;
    private String subNote = "";

    private float cx, cy, radius;
    private final RectF arcRect      = new RectF();
    private final RectF glowArcRect  = new RectF();
    private final Path needlePath    = new Path();

    private final Paint dialBgPaint     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outerHairPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerHairPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackArcPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint accentGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint accentArcPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint redlinePaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickMajorPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickMinorPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint numberPaint     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint titlePaint      = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint unitPaint       = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint digitalTxtPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint digitalLinePaint= new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subNotePaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint needleGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint needlePaint     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint needleCorePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hubRingPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hubFillPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);

    private static final float START_ANGLE = 142f;
    private static final float SWEEP_ANGLE = 256f;

    public AnalogGaugeView(Context ctx, String title, String unit,
                           float minValue, float maxValue, float majorStep,
                           int minorDivs, float redlineStart, float labelDivisor,
                           String digitalFormat) {
        super(ctx);
        this.title = title;
        this.unit = unit;
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.majorStep = majorStep;
        this.minorDivs = minorDivs;
        this.redlineStart = redlineStart;
        this.labelDivisor = labelDivisor;
        this.digitalFormat = digitalFormat;
        initPaints();
    }

    private void initPaints() {
        dialBgPaint.setStyle(Paint.Style.FILL);
        outerHairPaint.setStyle(Paint.Style.STROKE);
        innerHairPaint.setStyle(Paint.Style.STROKE);

        trackArcPaint.setStyle(Paint.Style.STROKE);
        trackArcPaint.setStrokeCap(Paint.Cap.BUTT);

        accentGlowPaint.setStyle(Paint.Style.STROKE);
        accentGlowPaint.setStrokeCap(Paint.Cap.BUTT);

        accentArcPaint.setStyle(Paint.Style.STROKE);
        accentArcPaint.setStrokeCap(Paint.Cap.BUTT);

        redlinePaint.setStyle(Paint.Style.STROKE);
        redlinePaint.setStrokeCap(Paint.Cap.BUTT);

        tickMajorPaint.setStyle(Paint.Style.STROKE);
        tickMinorPaint.setStyle(Paint.Style.STROKE);

        numberPaint.setTextAlign(Paint.Align.CENTER);
        numberPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));

        titlePaint.setTextAlign(Paint.Align.CENTER);
        titlePaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));

        unitPaint.setTextAlign(Paint.Align.CENTER);
        unitPaint.setTypeface(Typeface.SANS_SERIF);

        digitalTxtPaint.setTextAlign(Paint.Align.CENTER);
        digitalTxtPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));

        digitalLinePaint.setStyle(Paint.Style.STROKE);

        subNotePaint.setTextAlign(Paint.Align.CENTER);
        subNotePaint.setTypeface(Typeface.SANS_SERIF);

        needleGlowPaint.setStyle(Paint.Style.FILL);
        needlePaint.setStyle(Paint.Style.FILL);
        needleCorePaint.setStyle(Paint.Style.FILL);

        hubRingPaint.setStyle(Paint.Style.STROKE);
        hubFillPaint.setStyle(Paint.Style.FILL);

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
            updateShaders();
            invalidate();
        }
    }

    public void setValue(float value, boolean signalPresent, String note) {
        float clamped = value;
        if (clamped < minValue) clamped = minValue;
        if (clamped > maxValue) clamped = maxValue;
        String nextNote = (note != null) ? note : "";
        boolean dirty = (signalPresent != this.hasSignal) || !nextNote.equals(this.subNote);
        this.targetValue = signalPresent ? clamped : minValue;
        this.hasSignal = signalPresent;
        this.subNote = nextNote;
        if (dirty) {
            invalidate();
        }
    }

    public boolean tickAnimation() {
        float diff = targetValue - displayedValue;
        if (Math.abs(diff) < 0.05f) {
            if (displayedValue != targetValue) {
                displayedValue = targetValue;
                invalidate();
                return true;
            }
            return false;
        }
        displayedValue += diff * 0.28f;
        invalidate();
        return true;
    }

    private void applyThemeColors() {
        if (nightMode) {
            // Paleta Nissan 2025: Obsidiana + Cian Hielo + Cobre Akatsuki
            outerHairPaint.setColor(Color.argb(120, 74, 108, 138));
            innerHairPaint.setColor(Color.argb(55, 56, 212, 255));
            trackArcPaint.setColor(Color.rgb(20, 28, 38));
            accentGlowPaint.setColor(Color.argb(46, 56, 212, 255));
            accentArcPaint.setColor(Color.rgb(56, 212, 255));    // Cian hielo
            redlinePaint.setColor(Color.rgb(232, 62, 54));        // Rojo técnico sobrio
            tickMajorPaint.setColor(Color.rgb(220, 232, 246));
            tickMinorPaint.setColor(Color.rgb(74, 90, 108));
            numberPaint.setColor(Color.rgb(218, 230, 244));
            titlePaint.setColor(Color.rgb(228, 134, 68));         // Cobre Akatsuki
            unitPaint.setColor(Color.rgb(122, 144, 168));
            digitalTxtPaint.setColor(Color.rgb(246, 250, 255));
            digitalLinePaint.setColor(Color.argb(135, 224, 123, 57));
            subNotePaint.setColor(Color.rgb(92, 206, 246));
            needleGlowPaint.setColor(Color.argb(65, 240, 118, 52));
            needlePaint.setColor(Color.rgb(236, 112, 46));        // Aguja cobre-ámbar luminosa
            needleCorePaint.setColor(Color.rgb(255, 224, 196));
            hubRingPaint.setColor(Color.rgb(98, 126, 152));
            hubFillPaint.setColor(Color.rgb(10, 14, 20));
        } else {
            // Paleta Día Washi minimalista
            outerHairPaint.setColor(Color.argb(140, 120, 136, 156));
            innerHairPaint.setColor(Color.argb(70, 0, 124, 158));
            trackArcPaint.setColor(Color.rgb(214, 222, 232));
            accentGlowPaint.setColor(Color.argb(38, 0, 132, 174));
            accentArcPaint.setColor(Color.rgb(0, 136, 178));
            redlinePaint.setColor(Color.rgb(206, 42, 42));
            tickMajorPaint.setColor(Color.rgb(26, 36, 48));
            tickMinorPaint.setColor(Color.rgb(138, 150, 166));
            numberPaint.setColor(Color.rgb(28, 38, 52));
            titlePaint.setColor(Color.rgb(196, 92, 34));
            unitPaint.setColor(Color.rgb(92, 106, 124));
            digitalTxtPaint.setColor(Color.rgb(14, 20, 30));
            digitalLinePaint.setColor(Color.argb(150, 196, 92, 34));
            subNotePaint.setColor(Color.rgb(0, 118, 158));
            needleGlowPaint.setColor(Color.argb(55, 212, 86, 28));
            needlePaint.setColor(Color.rgb(212, 82, 26));
            needleCorePaint.setColor(Color.rgb(255, 235, 220));
            hubRingPaint.setColor(Color.rgb(112, 126, 144));
            hubFillPaint.setColor(Color.rgb(242, 246, 250));
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        cx = w * 0.5f;
        cy = h * 0.51f;
        radius = Math.min(w, h) * 0.46f;

        outerHairPaint.setStrokeWidth(Math.max(1.4f, radius * 0.012f));
        innerHairPaint.setStrokeWidth(Math.max(1.0f, radius * 0.008f));
        trackArcPaint.setStrokeWidth(radius * 0.042f);
        accentGlowPaint.setStrokeWidth(radius * 0.095f);
        accentArcPaint.setStrokeWidth(radius * 0.042f);
        redlinePaint.setStrokeWidth(radius * 0.048f);
        tickMajorPaint.setStrokeWidth(Math.max(1.6f, radius * 0.016f));
        tickMinorPaint.setStrokeWidth(Math.max(1.0f, radius * 0.009f));
        digitalLinePaint.setStrokeWidth(Math.max(1.5f, radius * 0.012f));
        hubRingPaint.setStrokeWidth(Math.max(1.5f, radius * 0.014f));

        boolean threeDigits = (maxValue / labelDivisor) >= 100f;
        numberPaint.setTextSize(radius * (threeDigits ? 0.098f : 0.136f));
        titlePaint.setTextSize(radius * 0.096f);
        unitPaint.setTextSize(radius * 0.086f);
        digitalTxtPaint.setTextSize(radius * 0.245f);
        subNotePaint.setTextSize(radius * 0.086f);

        float arcR = radius * 0.90f;
        arcRect.set(cx - arcR, cy - arcR, cx + arcR, cy + arcR);
        glowArcRect.set(cx - arcR, cy - arcR, cx + arcR, cy + arcR);

        updateShaders();
    }

    private void updateShaders() {
        if (radius <= 0f) return;
        if (nightMode) {
            dialBgPaint.setShader(new RadialGradient(
                    cx, cy, radius * 0.98f,
                    new int[] { Color.rgb(14, 22, 32), Color.rgb(7, 10, 16), Color.rgb(5, 7, 11) },
                    new float[] { 0f, 0.72f, 1f },
                    Shader.TileMode.CLAMP));
        } else {
            dialBgPaint.setShader(new RadialGradient(
                    cx, cy, radius * 0.98f,
                    new int[] { Color.rgb(252, 254, 255), Color.rgb(238, 243, 249), Color.rgb(226, 232, 240) },
                    new float[] { 0f, 0.75f, 1f },
                    Shader.TileMode.CLAMP));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (radius <= 0f) return;

        // 1. Fondo radial sutil + aros hairline minimalistas (cero biseles metálicos pesados)
        canvas.drawCircle(cx, cy, radius * 0.96f, dialBgPaint);
        canvas.drawCircle(cx, cy, radius * 0.965f, outerHairPaint);
        canvas.drawCircle(cx, cy, radius * 0.50f, innerHairPaint);

        // 2. Pista del arco + resplandor Andon + arco activo + zona roja
        canvas.drawArc(arcRect, START_ANGLE, SWEEP_ANGLE, false, trackArcPaint);

        float normVal = (displayedValue - minValue) / (maxValue - minValue);
        if (normVal < 0f) normVal = 0f;
        if (normVal > 1f) normVal = 1f;
        if (hasSignal && normVal > 0.002f) {
            canvas.drawArc(glowArcRect, START_ANGLE, SWEEP_ANGLE * normVal, false, accentGlowPaint);
            canvas.drawArc(arcRect, START_ANGLE, SWEEP_ANGLE * normVal, false, accentArcPaint);
        }

        if (redlineStart < maxValue) {
            float redNorm = (redlineStart - minValue) / (maxValue - minValue);
            float redStartDeg = START_ANGLE + SWEEP_ANGLE * redNorm;
            float redSweepDeg = SWEEP_ANGLE * (1f - redNorm);
            canvas.drawArc(arcRect, redStartDeg, redSweepDeg, false, redlinePaint);
        }

        // 3. Marcas de precisión y números sin empalme
        int majorCount = Math.round((maxValue - minValue) / majorStep);
        int totalSteps = majorCount * minorDivs;
        boolean threeDigits = (maxValue / labelDivisor) >= 100f;
        float numR = radius * (threeDigits ? 0.685f : 0.675f);

        for (int i = 0; i <= totalSteps; i++) {
            float frac = (float) i / (float) totalSteps;
            float val = minValue + frac * (maxValue - minValue);
            float deg = START_ANGLE + SWEEP_ANGLE * frac;
            double rad = Math.toRadians(deg);
            float cos = (float) Math.cos(rad);
            float sin = (float) Math.sin(rad);

            boolean isMajor = (i % minorDivs == 0);
            float outerR = radius * 0.87f;
            float innerR = isMajor ? radius * 0.79f : radius * 0.83f;

            Paint p = isMajor ? tickMajorPaint : tickMinorPaint;
            int savedColor = p.getColor();
            if (val >= redlineStart) {
                p.setColor(redlinePaint.getColor());
            }
            canvas.drawLine(cx + cos * innerR, cy + sin * innerR,
                            cx + cos * outerR, cy + sin * outerR, p);
            p.setColor(savedColor);

            if (isMajor) {
                int numSaved = numberPaint.getColor();
                if (val >= redlineStart) {
                    numberPaint.setColor(redlinePaint.getColor());
                }
                int labelInt = Math.round(val / labelDivisor);
                float txtY = cy + sin * numR + numberPaint.getTextSize() * 0.35f;
                canvas.drawText(String.valueOf(labelInt), cx + cos * numR, txtY, numberPaint);
                numberPaint.setColor(numSaved);
            }
        }

        // 4. Título superior minimalista y unidad
        canvas.drawText(title, cx, cy - radius * 0.25f, titlePaint);
        canvas.drawText(unit,  cx, cy - radius * 0.145f, unitPaint);

        // 5. Lectura digital flotante con subrayado Akatsuki minimalista (sin caja pesada)
        String txt = hasSignal ? String.format(Locale.US, digitalFormat, displayedValue) : "---";
        float dY = cy + radius * 0.56f;
        canvas.drawText(txt, cx, dY, digitalTxtPaint);
        canvas.drawLine(cx - radius * 0.26f, dY + radius * 0.065f,
                        cx + radius * 0.26f, dY + radius * 0.065f, digitalLinePaint);

        if (subNote.length() > 0) {
            canvas.drawText(subNote, cx, dY + radius * 0.19f, subNotePaint);
        }

        // 6. Aguja afilada luminosa con núcleo brillante
        float needleDeg = START_ANGLE + SWEEP_ANGLE * normVal;
        canvas.save();
        canvas.rotate(needleDeg, cx, cy);

        // Halo exterior
        needlePath.reset();
        needlePath.moveTo(cx + radius * 0.06f, cy - radius * 0.032f);
        needlePath.lineTo(cx + radius * 0.84f, cy);
        needlePath.lineTo(cx + radius * 0.06f, cy + radius * 0.032f);
        needlePath.close();
        canvas.drawPath(needlePath, needleGlowPaint);

        // Cuerpo principal de la aguja
        needlePath.reset();
        needlePath.moveTo(cx + radius * 0.05f, cy - radius * 0.018f);
        needlePath.lineTo(cx + radius * 0.83f, cy);
        needlePath.lineTo(cx + radius * 0.05f, cy + radius * 0.018f);
        needlePath.close();
        canvas.drawPath(needlePath, needlePaint);

        // Filo luminoso central
        needlePath.reset();
        needlePath.moveTo(cx + radius * 0.08f, cy - radius * 0.006f);
        needlePath.lineTo(cx + radius * 0.80f, cy);
        needlePath.lineTo(cx + radius * 0.08f, cy + radius * 0.006f);
        needlePath.close();
        canvas.drawPath(needlePath, needleCorePaint);

        canvas.restore();

        // 7. Hub minimalista flotante (anillo fino + centro obsidiana)
        canvas.drawCircle(cx, cy, radius * 0.088f, hubFillPaint);
        canvas.drawCircle(cx, cy, radius * 0.088f, hubRingPaint);
        canvas.drawCircle(cx, cy, radius * 0.022f, needlePaint);
    }
}
