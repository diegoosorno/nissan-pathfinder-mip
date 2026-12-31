package org.openit5.maps;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Pure-Java Skia 2D Canvas automotive renderer for decoded MVT VectorTiles.
 *
 * Timeless Japanese Futurism native Day / Night palettes:
 *  - Pass 1 (inside map rotation): landuse -> parks -> water -> waterways -> buildings (Z14.5+)
 *    -> boundaries -> rail -> road casings -> road fills (sharp vector scaling up to Z18!)
 *  - Pass 2 (outside map rotation): always-upright city names, highway shields & street labels
 *    with priority sorting and bounding-box collision avoidance.
 */
public final class VectorTileRenderer {

    private static final int MAX_LABELS_PER_FRAME = 28;

    private static final class VisibleEntry {
        final VectorTile tile;
        final float left;
        final float top;
        final float sizePx;
        final int srcX0;
        final int srcY0;
        final int srcSpan;

        VisibleEntry(VectorTile tile, float left, float top, float sizePx,
                     int srcX0, int srcY0, int srcSpan) {
            this.tile = tile;
            this.left = left;
            this.top = top;
            this.sizePx = sizePx;
            this.srcX0 = srcX0;
            this.srcY0 = srcY0;
            this.srcSpan = srcSpan;
        }
    }

    private static final class ScreenLabel {
        final byte kind;
        final byte priority;
        final float sx;
        final float sy;
        final String text;

        ScreenLabel(byte kind, byte priority, float sx, float sy, String text) {
            this.kind = kind;
            this.priority = priority;
            this.sx = sx;
            this.sy = sy;
            this.text = text;
        }
    }

    private final Paint polyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boundaryPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelHalo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shieldBg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shieldBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path tmpPath = new Path();
    private final RectF tmpRect = new RectF();

    private final List<VisibleEntry> visibleEntries = new ArrayList<VisibleEntry>(16);
    private final List<ScreenLabel> pendingLabels = new ArrayList<ScreenLabel>(128);
    private final List<RectF> placedBoxes = new ArrayList<RectF>(32);
    private final Set<String> placedTexts = new HashSet<String>();

    public VectorTileRenderer() {
        polyPaint.setStyle(Paint.Style.FILL);

        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);

        boundaryPaint.setStyle(Paint.Style.STROKE);
        boundaryPaint.setStrokeWidth(1.4f);
        boundaryPaint.setPathEffect(new DashPathEffect(new float[] { 8f, 6f }, 0f));

        labelFill.setTextAlign(Paint.Align.CENTER);
        labelHalo.setTextAlign(Paint.Align.CENTER);
        labelHalo.setStyle(Paint.Style.STROKE);
        labelHalo.setStrokeJoin(Paint.Join.ROUND);

        shieldBg.setStyle(Paint.Style.FILL);
        shieldBorder.setStyle(Paint.Style.STROKE);
        shieldBorder.setStrokeWidth(1.2f);
    }

    /**
     * Pass 1: Draws vector geometry INSIDE the rotated map coordinate frame.
     * Caches visible tile list so drawLabels() can render upright screen-space labels right after.
     */
    public void drawGeometry(
            Canvas canvas,
            VectorTileCache cache,
            MbtilesReader reader,
            double centerLat,
            double centerLon,
            double zoom,
            int viewW,
            int viewH,
            float anchorX,
            float anchorY,
            boolean headingUp,
            boolean nightMode) {

        visibleEntries.clear();
        if (reader == null || !reader.isOpen()) return;

        // Native Day / Night palette (Timeless Japanese Futurism)
        int bgCol        = nightMode ? Color.rgb(7, 11, 18)     : Color.rgb(236, 240, 244);
        int landuseCol   = nightMode ? Color.rgb(12, 18, 28)    : Color.rgb(225, 230, 236);
        int parkCol      = nightMode ? Color.rgb(11, 31, 25)    : Color.rgb(200, 228, 204);
        int waterCol     = nightMode ? Color.rgb(10, 34, 58)    : Color.rgb(156, 208, 240);
        int buildingCol  = nightMode ? Color.rgb(18, 28, 42)    : Color.rgb(210, 217, 226);
        int boundaryCol  = nightMode ? Color.argb(120, 96, 130, 162) : Color.argb(140, 108, 122, 138);
        int railCol      = nightMode ? Color.rgb(52, 68, 86)    : Color.rgb(138, 148, 160);
        int casingCol    = nightMode ? Color.rgb(5, 8, 13)      : Color.rgb(164, 176, 190);
        int minorCol     = nightMode ? Color.rgb(38, 55, 76)    : Color.rgb(255, 255, 255);
        int serviceCol   = nightMode ? Color.rgb(26, 39, 56)    : Color.rgb(246, 248, 250);
        int tertiaryCol  = nightMode ? Color.rgb(60, 84, 112)   : Color.rgb(255, 252, 240);
        int secondaryCol = nightMode ? Color.rgb(86, 118, 152)  : Color.rgb(252, 232, 176);
        int primaryCol   = nightMode ? Color.rgb(232, 126, 58)  : Color.rgb(238, 152, 66);  // Akatsuki copper
        int trunkCol     = nightMode ? Color.rgb(244, 150, 74)  : Color.rgb(226, 126, 46);
        int motorwayCol  = nightMode ? Color.rgb(56, 212, 255)  : Color.rgb(0, 148, 204);   // Ice cyan

        canvas.drawColor(bgCol);

        int intZ = (int) Math.round(zoom);
        if (intZ < reader.minZoom) intZ = reader.minZoom;
        if (intZ > reader.maxZoom) intZ = reader.maxZoom;
        if (intZ < 0) intZ = 0;
        if (intZ > 15) intZ = 15;

        double scale = Math.pow(2.0, zoom - intZ);
        float tilePx = (float) (GeoMath.TILE_SIZE * scale);
        int maxTile = 1 << intZ;

        double centerTx = GeoMath.lonToTileX(centerLon, intZ);
        double centerTy = GeoMath.latToTileY(centerLat, intZ);

        float padFactor = headingUp ? 1.42f : 1.05f;
        float halfW = Math.max(anchorX, viewW - anchorX) * padFactor;
        float halfH = Math.max(anchorY, viewH - anchorY) * padFactor;

        int minX = (int) Math.floor(centerTx - halfW / tilePx);
        int maxX = (int) Math.floor(centerTx + halfW / tilePx);
        int minY = (int) Math.floor(centerTy - halfH / tilePx);
        int maxY = (int) Math.floor(centerTy + halfH / tilePx);
        if (minY < 0) minY = 0;
        if (maxY >= maxTile) maxY = maxTile - 1;

        for (int ty = minY; ty <= maxY; ty++) {
            float top = (float) ((ty - centerTy) * tilePx);
            for (int tx = minX; tx <= maxX; tx++) {
                int wrappedX = ((tx % maxTile) + maxTile) % maxTile;
                float left = (float) ((tx - centerTx) * tilePx);

                VectorTile vt = cache.getOrRequest(reader, intZ, wrappedX, ty);
                if (vt != null) {
                    visibleEntries.add(new VisibleEntry(vt, left, top, tilePx, 0, 0, vt.extent));
                } else {
                    // Parent vector fallback (dz = 1..3) so panning/zooming stays seamless
                    for (int dz = 1; dz <= 3; dz++) {
                        int pz = intZ - dz;
                        if (pz < reader.minZoom) break;
                        int px = wrappedX >> dz;
                        int py = ty >> dz;
                        VectorTile parent = cache.getIfCached(pz, px, py);
                        if (parent != null) {
                            int spanTiles = 1 << dz;
                            int subX = wrappedX & (spanTiles - 1);
                            int subY = ty & (spanTiles - 1);
                            int subExt = parent.extent / spanTiles;
                            visibleEntries.add(new VisibleEntry(
                                    parent, left, top, tilePx,
                                    subX * subExt, subY * subExt, subExt));
                            break;
                        }
                    }
                }
            }
        }

        if (visibleEntries.isEmpty()) return;

        // 1. Landuse polygons
        drawPolys(canvas, VectorTile.KIND_LANDUSE, landuseCol);
        // 2. Parks & vegetation
        drawPolys(canvas, VectorTile.KIND_PARK, parkCol);
        // 3. Water bodies
        drawPolys(canvas, VectorTile.KIND_WATER, waterCol);
        // 4. Waterways
        drawRoads(canvas, VectorTile.ROAD_WATERWAY, waterCol, Math.max(1.2f, widthScale(zoom, 1.8f)));
        // 5. Buildings (only close street zooms)
        if (zoom >= 14.5) {
            drawPolys(canvas, VectorTile.KIND_BUILDING, buildingCol);
        }
        // 6. Admin boundaries
        boundaryPaint.setColor(boundaryCol);
        drawBoundaries(canvas);
        // 7. Rail
        drawRoads(canvas, VectorTile.ROAD_RAIL, railCol, Math.max(1.0f, widthScale(zoom, 1.4f)));

        // Road widths scaled cleanly for 800x480
        float wService   = widthScale(zoom, 1.2f);
        float wMinor     = widthScale(zoom, 2.2f);
        float wTertiary  = widthScale(zoom, 3.0f);
        float wSecondary = widthScale(zoom, 4.0f);
        float wPrimary   = widthScale(zoom, 5.2f);
        float wTrunk     = widthScale(zoom, 5.8f);
        float wMotorway  = widthScale(zoom, 6.8f);

        // 8. Road casings (subtle dark/slate outline for crisp readability)
        if (zoom >= 11.5) {
            drawRoads(canvas, VectorTile.ROAD_MINOR, casingCol, wMinor + 1.8f);
        }
        if (zoom >= 10.5) {
            drawRoads(canvas, VectorTile.ROAD_TERTIARY, casingCol, wTertiary + 2.0f);
        }
        drawRoads(canvas, VectorTile.ROAD_SECONDARY, casingCol, wSecondary + 2.0f);
        drawRoads(canvas, VectorTile.ROAD_PRIMARY, casingCol, wPrimary + 2.4f);
        drawRoads(canvas, VectorTile.ROAD_TRUNK, casingCol, wTrunk + 2.4f);
        drawRoads(canvas, VectorTile.ROAD_MOTORWAY, casingCol, wMotorway + 2.8f);

        // 9. Road fills (minor -> major on top)
        if (zoom >= 14.0) {
            drawRoads(canvas, VectorTile.ROAD_SERVICE, serviceCol, wService);
        }
        if (zoom >= 11.5) {
            drawRoads(canvas, VectorTile.ROAD_MINOR, minorCol, wMinor);
        }
        if (zoom >= 10.5) {
            drawRoads(canvas, VectorTile.ROAD_TERTIARY, tertiaryCol, wTertiary);
        }
        drawRoads(canvas, VectorTile.ROAD_SECONDARY, secondaryCol, wSecondary);
        drawRoads(canvas, VectorTile.ROAD_PRIMARY, primaryCol, wPrimary);
        drawRoads(canvas, VectorTile.ROAD_TRUNK, trunkCol, wTrunk);
        drawRoads(canvas, VectorTile.ROAD_MOTORWAY, motorwayCol, wMotorway);
    }

    /**
     * Pass 2: Draws always-upright city names, highway shields, and street labels in screen space.
     */
    public void drawLabels(
            Canvas canvas,
            double zoom,
            int viewW,
            int viewH,
            float anchorX,
            float anchorY,
            float mapRotationDeg,
            boolean nightMode) {

        if (visibleEntries.isEmpty()) return;

        pendingLabels.clear();
        placedBoxes.clear();
        placedTexts.clear();

        double rotRad = Math.toRadians(mapRotationDeg);
        float cos = (float) Math.cos(rotRad);
        float sin = (float) Math.sin(rotRad);
        boolean doRot = Math.abs(mapRotationDeg) > 0.05f;

        for (int i = 0; i < visibleEntries.size(); i++) {
            VisibleEntry ve = visibleEntries.get(i);
            VectorTile.LabelFeature[] lbls = ve.tile.labels;
            if (lbls == null || lbls.length == 0) continue;
            float inv = ve.sizePx / (float) ve.srcSpan;

            for (int j = 0; j < lbls.length; j++) {
                VectorTile.LabelFeature lf = lbls[j];
                if (lf.kind == VectorTile.LABEL_ROAD && zoom < 13.0) continue;
                if (lf.kind == VectorTile.LABEL_SUBURB && zoom < 11.0) continue;
                if (lf.kind == VectorTile.LABEL_TOWN && zoom < 8.5) continue;

                float rx = ve.left + (lf.x - ve.srcX0) * inv;
                float ry = ve.top + (lf.y - ve.srcY0) * inv;
                float sx, sy;
                if (doRot) {
                    sx = anchorX + (rx * cos - ry * sin);
                    sy = anchorY + (rx * sin + ry * cos);
                } else {
                    sx = anchorX + rx;
                    sy = anchorY + ry;
                }
                if (sx < 24f || sx > viewW - 24f || sy < 48f || sy > viewH - 36f) {
                    continue;
                }
                pendingLabels.add(new ScreenLabel(lf.kind, lf.priority, sx, sy, lf.text));
            }
        }

        if (pendingLabels.isEmpty()) return;

        Collections.sort(pendingLabels, new Comparator<ScreenLabel>() {
            @Override
            public int compare(ScreenLabel a, ScreenLabel b) {
                if (a.kind != b.kind) {
                    return a.kind < b.kind ? -1 : 1;
                }
                if (a.priority != b.priority) {
                    return a.priority < b.priority ? -1 : 1;
                }
                return 0;
            }
        });

        int haloColor = nightMode ? Color.argb(220, 6, 10, 16) : Color.argb(230, 248, 250, 252);
        int cityColor = nightMode ? Color.rgb(246, 250, 255) : Color.rgb(16, 26, 38);
        int townColor = nightMode ? Color.rgb(212, 228, 244) : Color.rgb(34, 48, 66);
        int suburbCol = nightMode ? Color.rgb(154, 182, 210) : Color.rgb(72, 88, 108);
        int roadCol   = nightMode ? Color.rgb(198, 220, 238) : Color.rgb(40, 56, 74);

        int drawn = 0;
        for (int i = 0; i < pendingLabels.size() && drawn < MAX_LABELS_PER_FRAME; i++) {
            ScreenLabel sl = pendingLabels.get(i);
            String dedupeKey = sl.kind + "|" + sl.text;
            if (placedTexts.contains(dedupeKey)) continue;

            if (sl.kind == VectorTile.LABEL_SHIELD) {
                labelFill.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
                labelFill.setTextSize(10f);
                float tw = labelFill.measureText(sl.text);
                float hw = tw * 0.5f + 5f;
                float hh = 8f;
                RectF box = new RectF(sl.sx - hw - 3f, sl.sy - hh - 2f, sl.sx + hw + 3f, sl.sy + hh + 2f);
                if (collides(box)) continue;

                shieldBg.setColor(nightMode ? Color.rgb(16, 32, 48) : Color.rgb(255, 255, 255));
                shieldBorder.setColor(nightMode ? Color.rgb(56, 212, 255) : Color.rgb(0, 128, 176));
                tmpRect.set(sl.sx - hw, sl.sy - hh, sl.sx + hw, sl.sy + hh);
                canvas.drawRoundRect(tmpRect, 3f, 3f, shieldBg);
                canvas.drawRoundRect(tmpRect, 3f, 3f, shieldBorder);
                labelFill.setColor(nightMode ? Color.rgb(56, 212, 255) : Color.rgb(0, 104, 146));
                canvas.drawText(sl.text, sl.sx, sl.sy + 3.5f, labelFill);

                placedBoxes.add(box);
                placedTexts.add(dedupeKey);
                drawn++;
                continue;
            }

            float txtSize;
            int txtColor;
            boolean bold;
            if (sl.kind == VectorTile.LABEL_CITY) {
                txtSize = 14f;
                txtColor = cityColor;
                bold = true;
            } else if (sl.kind == VectorTile.LABEL_TOWN) {
                txtSize = 12f;
                txtColor = townColor;
                bold = true;
            } else if (sl.kind == VectorTile.LABEL_SUBURB) {
                txtSize = 10.5f;
                txtColor = suburbCol;
                bold = false;
            } else {
                txtSize = 10.5f;
                txtColor = roadCol;
                bold = false;
            }

            Typeface tf = Typeface.create(Typeface.SANS_SERIF, bold ? Typeface.BOLD : Typeface.NORMAL);
            labelFill.setTypeface(tf);
            labelFill.setTextSize(txtSize);
            labelHalo.setTypeface(tf);
            labelHalo.setTextSize(txtSize);
            labelHalo.setStrokeWidth(bold ? 3.4f : 2.8f);

            float tw = labelFill.measureText(sl.text);
            RectF box = new RectF(
                    sl.sx - tw * 0.5f - 4f,
                    sl.sy - txtSize * 0.8f - 2f,
                    sl.sx + tw * 0.5f + 4f,
                    sl.sy + txtSize * 0.4f + 2f);
            if (collides(box)) continue;

            labelHalo.setColor(haloColor);
            canvas.drawText(sl.text, sl.sx, sl.sy, labelHalo);
            labelFill.setColor(txtColor);
            canvas.drawText(sl.text, sl.sx, sl.sy, labelFill);

            placedBoxes.add(box);
            placedTexts.add(dedupeKey);
            drawn++;
        }
    }

    private boolean collides(RectF candidate) {
        for (int i = 0; i < placedBoxes.size(); i++) {
            if (RectF.intersects(candidate, placedBoxes.get(i))) {
                return true;
            }
        }
        return false;
    }

    private float widthScale(double zoom, float baseAt14) {
        float f = (float) Math.pow(1.26, zoom - 14.0);
        if (f < 0.35f) f = 0.35f;
        if (f > 2.4f) f = 2.4f;
        return baseAt14 * f;
    }

    private void drawPolys(Canvas canvas, byte kind, int color) {
        polyPaint.setColor(color);
        for (int i = 0; i < visibleEntries.size(); i++) {
            VisibleEntry ve = visibleEntries.get(i);
            VectorTile.PolyFeature[] polys = ve.tile.polys;
            float inv = ve.sizePx / (float) ve.srcSpan;
            boolean clipped = ve.srcSpan != ve.tile.extent;

            if (clipped) {
                canvas.save();
                canvas.clipRect(ve.left, ve.top, ve.left + ve.sizePx, ve.top + ve.sizePx);
            }
            for (int j = 0; j < polys.length; j++) {
                VectorTile.PolyFeature pf = polys[j];
                if (pf.kind != kind) continue;
                tmpPath.reset();
                tmpPath.setFillType(Path.FillType.EVEN_ODD);
                short[] pts = pf.pts;
                for (int r = 0; r < pf.partStarts.length; r++) {
                    int s = pf.partStarts[r];
                    int cnt = pf.partCounts[r];
                    if (cnt < 3) continue;
                    tmpPath.moveTo(ve.left + (pts[s * 2] - ve.srcX0) * inv,
                            ve.top + (pts[s * 2 + 1] - ve.srcY0) * inv);
                    for (int k = 1; k < cnt; k++) {
                        int idx = (s + k) * 2;
                        tmpPath.lineTo(ve.left + (pts[idx] - ve.srcX0) * inv,
                                ve.top + (pts[idx + 1] - ve.srcY0) * inv);
                    }
                    tmpPath.close();
                }
                canvas.drawPath(tmpPath, polyPaint);
            }
            if (clipped) {
                canvas.restore();
            }
        }
    }

    private void drawRoads(Canvas canvas, byte roadClass, int color, float width) {
        strokePaint.setColor(color);
        strokePaint.setStrokeWidth(width);
        for (int i = 0; i < visibleEntries.size(); i++) {
            VisibleEntry ve = visibleEntries.get(i);
            VectorTile.RoadFeature[] roads = ve.tile.roads;
            float inv = ve.sizePx / (float) ve.srcSpan;
            boolean clipped = ve.srcSpan != ve.tile.extent;

            if (clipped) {
                canvas.save();
                canvas.clipRect(ve.left, ve.top, ve.left + ve.sizePx, ve.top + ve.sizePx);
            }
            tmpPath.reset();
            boolean any = false;
            for (int j = 0; j < roads.length; j++) {
                VectorTile.RoadFeature rf = roads[j];
                if (rf.roadClass != roadClass) continue;
                short[] pts = rf.pts;
                for (int r = 0; r < rf.partStarts.length; r++) {
                    int s = rf.partStarts[r];
                    int cnt = rf.partCounts[r];
                    if (cnt < 2) continue;
                    tmpPath.moveTo(ve.left + (pts[s * 2] - ve.srcX0) * inv,
                            ve.top + (pts[s * 2 + 1] - ve.srcY0) * inv);
                    for (int k = 1; k < cnt; k++) {
                        int idx = (s + k) * 2;
                        tmpPath.lineTo(ve.left + (pts[idx] - ve.srcX0) * inv,
                                ve.top + (pts[idx + 1] - ve.srcY0) * inv);
                    }
                    any = true;
                }
            }
            if (any) {
                canvas.drawPath(tmpPath, strokePaint);
            }
            if (clipped) {
                canvas.restore();
            }
        }
    }

    private void drawBoundaries(Canvas canvas) {
        for (int i = 0; i < visibleEntries.size(); i++) {
            VisibleEntry ve = visibleEntries.get(i);
            VectorTile.RoadFeature[] roads = ve.tile.roads;
            float inv = ve.sizePx / (float) ve.srcSpan;
            tmpPath.reset();
            boolean any = false;
            for (int j = 0; j < roads.length; j++) {
                VectorTile.RoadFeature rf = roads[j];
                if (rf.roadClass != VectorTile.ROAD_BOUNDARY) continue;
                short[] pts = rf.pts;
                for (int r = 0; r < rf.partStarts.length; r++) {
                    int s = rf.partStarts[r];
                    int cnt = rf.partCounts[r];
                    if (cnt < 2) continue;
                    tmpPath.moveTo(ve.left + (pts[s * 2] - ve.srcX0) * inv,
                            ve.top + (pts[s * 2 + 1] - ve.srcY0) * inv);
                    for (int k = 1; k < cnt; k++) {
                        int idx = (s + k) * 2;
                        tmpPath.lineTo(ve.left + (pts[idx] - ve.srcX0) * inv,
                                ve.top + (pts[idx + 1] - ve.srcY0) * inv);
                    }
                    any = true;
                }
            }
            if (any) {
                canvas.drawPath(tmpPath, boundaryPaint);
            }
        }
    }
}
