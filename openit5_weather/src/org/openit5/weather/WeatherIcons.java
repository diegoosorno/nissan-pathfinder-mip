package org.openit5.weather;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * Pure Canvas vector weather icons (no bitmap/asset scaling artifacts on 800x480).
 */
public final class WeatherIcons {

    private WeatherIcons() {}

    public static void draw(Canvas canvas, RectF box, int wmoCode, boolean isDay, boolean nightDim) {
        if (canvas == null || box == null) return;
        float cx = box.centerX();
        float cy = box.centerY();
        float s = Math.min(box.width(), box.height());
        if (s <= 2f) return;

        WeatherCodes.Category cat = WeatherCodes.category(wmoCode);
        int amber = nightDim ? 0xFFB4622A : 0xFFE87E3A;
        int cyan = nightDim ? 0xFF0082A8 : 0xFF00B8E6;
        int cloudLight = nightDim ? 0xFF7D92A6 : 0xFFC5D8E8;
        int cloudDark = nightDim ? 0xFF536578 : 0xFF8AA4BC;
        int moonCol = nightDim ? 0xFF9EB4CC : 0xFFD9ECFF;
        int rainCol = nightDim ? 0xFF1F9BC4 : 0xFF33CCFF;
        int snowCol = nightDim ? 0xFFB2C8DA : 0xFFEAF6FF;
        int boltCol = nightDim ? 0xFFCCA32E : 0xFFFFD040;

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        switch (cat) {
            case CLEAR:
                if (isDay) {
                    drawSun(canvas, p, cx, cy, s * 0.24f, s * 0.40f, amber);
                } else {
                    drawMoon(canvas, p, cx, cy, s * 0.28f, moonCol, nightDim ? 0xFF070A0D : 0xFF0B0F14);
                }
                break;

            case PARTLY:
                if (isDay) {
                    drawSun(canvas, p, cx + s * 0.14f, cy - s * 0.14f, s * 0.16f, s * 0.28f, amber);
                } else {
                    drawMoon(canvas, p, cx + s * 0.15f, cy - s * 0.15f, s * 0.18f, moonCol, nightDim ? 0xFF070A0D : 0xFF0B0F14);
                }
                drawCloud(canvas, p, cx - s * 0.06f, cy + s * 0.10f, s * 0.72f, cloudLight);
                break;

            case CLOUDY:
                drawCloud(canvas, p, cx + s * 0.08f, cy - s * 0.06f, s * 0.56f, cloudDark);
                drawCloud(canvas, p, cx - s * 0.04f, cy + s * 0.08f, s * 0.78f, cloudLight);
                break;

            case FOG:
                drawCloud(canvas, p, cx, cy - s * 0.08f, s * 0.68f, cloudDark);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(Math.max(2f, s * 0.065f));
                p.setColor(cyan);
                for (int i = 0; i < 3; i++) {
                    float y = cy + s * (0.17f + i * 0.12f);
                    float dx = (i == 1) ? s * 0.30f : s * 0.36f;
                    canvas.drawLine(cx - dx, y, cx + dx, y, p);
                }
                break;

            case DRIZZLE:
                drawCloud(canvas, p, cx, cy - s * 0.08f, s * 0.74f, cloudLight);
                drawRainDrops(canvas, p, cx, cy + s * 0.14f, s, 3, false, rainCol);
                break;

            case RAIN:
                drawCloud(canvas, p, cx, cy - s * 0.10f, s * 0.76f, cloudDark);
                drawRainDrops(canvas, p, cx, cy + s * 0.13f, s, 4, true, rainCol);
                break;

            case SNOW:
                drawCloud(canvas, p, cx, cy - s * 0.10f, s * 0.74f, cloudLight);
                p.setStyle(Paint.Style.FILL);
                p.setColor(snowCol);
                float r = Math.max(2f, s * 0.045f);
                canvas.drawCircle(cx - s * 0.22f, cy + s * 0.20f, r, p);
                canvas.drawCircle(cx, cy + s * 0.29f, r, p);
                canvas.drawCircle(cx + s * 0.22f, cy + s * 0.20f, r, p);
                canvas.drawCircle(cx - s * 0.11f, cy + s * 0.34f, r * 0.85f, p);
                canvas.drawCircle(cx + s * 0.13f, cy + s * 0.35f, r * 0.85f, p);
                break;

            case STORM:
                drawCloud(canvas, p, cx, cy - s * 0.12f, s * 0.78f, cloudDark);
                p.setStyle(Paint.Style.FILL);
                p.setColor(boltCol);
                Path bolt = new Path();
                bolt.moveTo(cx + s * 0.04f, cy + s * 0.05f);
                bolt.lineTo(cx - s * 0.12f, cy + s * 0.24f);
                bolt.lineTo(cx - s * 0.01f, cy + s * 0.24f);
                bolt.lineTo(cx - s * 0.08f, cy + s * 0.44f);
                bolt.lineTo(cx + s * 0.14f, cy + s * 0.19f);
                bolt.lineTo(cx + s * 0.02f, cy + s * 0.19f);
                bolt.close();
                canvas.drawPath(bolt, p);
                break;
        }
    }

    private static void drawSun(Canvas canvas, Paint p, float cx, float cy, float r, float rayOut, int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        canvas.drawCircle(cx, cy, r, p);

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(2f, r * 0.22f));
        float rayIn = r * 1.28f;
        for (int i = 0; i < 8; i++) {
            double ang = i * Math.PI / 4.0;
            float cos = (float) Math.cos(ang);
            float sin = (float) Math.sin(ang);
            canvas.drawLine(cx + cos * rayIn, cy + sin * rayIn,
                    cx + cos * rayOut, cy + sin * rayOut, p);
        }
    }

    private static void drawMoon(Canvas canvas, Paint p, float cx, float cy, float r, int color, int cutoutColor) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        canvas.drawCircle(cx, cy, r, p);
        p.setColor(cutoutColor);
        canvas.drawCircle(cx + r * 0.42f, cy - r * 0.26f, r * 0.82f, p);
    }

    private static void drawCloud(Canvas canvas, Paint p, float cx, float cy, float w, int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        float h = w * 0.46f;
        float baseBottom = cy + h * 0.45f;
        RectF base = new RectF(cx - w * 0.46f, baseBottom - h * 0.54f, cx + w * 0.46f, baseBottom);
        canvas.drawRoundRect(base, h * 0.27f, h * 0.27f, p);
        canvas.drawCircle(cx - w * 0.20f, baseBottom - h * 0.52f, w * 0.19f, p);
        canvas.drawCircle(cx + w * 0.04f, baseBottom - h * 0.62f, w * 0.24f, p);
        canvas.drawCircle(cx + w * 0.26f, baseBottom - h * 0.44f, w * 0.16f, p);
    }

    private static void drawRainDrops(Canvas canvas, Paint p, float cx, float topY,
                                      float s, int count, boolean heavy, int color) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(2f, s * (heavy ? 0.055f : 0.042f)));
        p.setColor(color);
        float span = s * 0.50f;
        float startX = cx - span / 2f;
        float step = count > 1 ? span / (count - 1) : 0f;
        float lenY = s * (heavy ? 0.22f : 0.13f);
        float slant = s * 0.07f;
        for (int i = 0; i < count; i++) {
            float x = startX + i * step;
            float yOff = (i % 2 == 1) ? s * 0.05f : 0f;
            canvas.drawLine(x, topY + yOff, x - slant, topY + yOff + lenY, p);
        }
    }
}
