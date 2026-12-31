package org.openit5.maps;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.view.MotionEvent;
import android.view.View;

import java.util.List;
import java.util.Locale;

/**
 * Full-screen 2D moving-map Canvas engine for Android 2.3.7 (API 10).
 * Features:
 *  - MBTiles raster tiles with parent-zoom (z-1..z-4) fallback
 *  - Heading-Up (rotated around lower-center anchor) & North-Up modes
 *  - Automotive dark ColorMatrixColorFilter for bright day tiles at night
 *  - GPX tracks, live recording trail, active target line, favorites, dropped pin
 *  - Single-finger pan (rotation-aware), double-tap zoom, 2-finger pinch zoom, long-press drop pin
 */
public final class MapCanvasView extends View {

    public static final int NIGHT_FILTER_AUTO = 0;
    public static final int NIGHT_FILTER_ON   = 1;
    public static final int NIGHT_FILTER_OFF  = 2;

    public static final double MIN_ZOOM = 2.0;
    public static final double MAX_ZOOM = 18.0;

    public interface MapInteractionListener {
        void onMapLongPress(double lat, double lon);
        void onFollowChanged(boolean following);
        void onZoomChanged(double zoom);
    }

    private final Handler uiHandler;
    private final TileCache tileCache;
    private final VectorTileCache vectorCache;
    private final VectorTileRenderer vectorRenderer = new VectorTileRenderer();
    private final MapInteractionListener listener;

    private MbtilesReader mapReader = null;
    private VehicleState vehicleState = null;
    private List<WaypointStore.Waypoint> waypoints = null;
    private List<GpxManager.GpxTrack> gpxTracks = null;
    private GpxManager.TrackRecorder recorder = null;

    // Viewport state
    private double centerLat = VehicleState.DEFAULT_LAT;
    private double centerLon = VehicleState.DEFAULT_LON;
    private double zoom = 13.0;
    private boolean followGps = true;
    private boolean headingUp = false;
    private float smoothHeadingDeg = 0f;
    private boolean nightMode = true;
    private int nightFilterMode = NIGHT_FILTER_AUTO;
    private boolean useMiles = false;

    // Active guidance target
    private boolean hasTarget = false;
    private double targetLat = 0.0;
    private double targetLon = 0.0;
    private String targetName = "";

    // Dropped / preview pin
    private boolean hasDroppedPin = false;
    private double droppedLat = 0.0;
    private double droppedLon = 0.0;
    private String droppedName = "";

    // Paints & reusable buffers (avoid allocations in onDraw)
    private final Paint tilePaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackHaloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint recLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint guideLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint guideHaloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint scalePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint scaleBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint vehicleGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint vehicleBodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint vehicleWingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint vehicleBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ColorMatrixColorFilter nightColorFilter;

    private final Rect srcRect = new Rect();
    private final RectF dstRect = new RectF();
    private final RectF tmpRectF = new RectF();
    private final Path tmpPath = new Path();
    private final Path vehiclePath = new Path();
    private final Path vehicleRightWing = new Path();
    private final float[] tmpPoint = new float[2];

    // Touch gesture state
    private boolean dragging = false;
    private boolean pinching = false;
    private boolean longPressFired = false;
    private float touchDownX = 0f;
    private float touchDownY = 0f;
    private float lastTouchX = 0f;
    private float lastTouchY = 0f;
    private float lastPinchDist = 0f;
    private long lastTapUpMs = 0L;
    private float lastTapUpX = 0f;
    private float lastTapUpY = 0f;

    private final Runnable longPressRunnable = new Runnable() {
        @Override
        public void run() {
            if (!dragging && !pinching) {
                longPressFired = true;
                screenToLatLon(touchDownX, touchDownY, tmpPoint);
                if (listener != null) {
                    listener.onMapLongPress(tmpPoint[0], tmpPoint[1]);
                }
            }
        }
    };

    private static final double[] NICE_METERS = new double[] {
        20, 50, 100, 200, 500, 1000, 2000, 5000, 10000, 20000, 50000, 100000, 200000, 500000
    };
    private static final double[] NICE_FEET = new double[] {
        100, 200, 500, 1000, 2000, 5280, 10560, 26400, 52800, 105600, 264000, 528000, 1056000
    };

    public MapCanvasView(Context ctx, Handler uiHandler, MapInteractionListener listener) {
        super(ctx);
        this.uiHandler = uiHandler;
        this.listener = listener;
        this.tileCache = new TileCache(uiHandler, new Runnable() {
            @Override
            public void run() {
                invalidate();
            }
        });
        this.vectorCache = new VectorTileCache(uiHandler, new Runnable() {
            @Override
            public void run() {
                invalidate();
            }
        });

        // Automotive dark inversion filter: turns bright OSM land into deep obsidian/slate blue
        ColorMatrix invert = new ColorMatrix(new float[] {
            -0.84f,  0.00f,  0.00f, 0f, 222f,
             0.00f, -0.82f,  0.00f, 0f, 226f,
             0.00f,  0.00f, -0.76f, 0f, 232f,
             0.00f,  0.00f,  0.00f, 1f,   0f
        });
        // Mild desaturation so roads remain crisp and glare-free at night
        ColorMatrix sat = new ColorMatrix();
        sat.setSaturation(0.62f);
        invert.postConcat(sat);
        this.nightColorFilter = new ColorMatrixColorFilter(invert);

        initPaints();
        initVehicleShape();
        setClickable(true);
        setFocusable(true);
    }

    private void initPaints() {
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(1f);

        gridLabelPaint.setTextSize(10f);
        gridLabelPaint.setTypeface(Typeface.MONOSPACE);

        trackHaloPaint.setStyle(Paint.Style.STROKE);
        trackHaloPaint.setStrokeJoin(Paint.Join.ROUND);
        trackHaloPaint.setStrokeCap(Paint.Cap.ROUND);
        trackHaloPaint.setStrokeWidth(6.5f);
        trackHaloPaint.setColor(Color.argb(180, 6, 10, 16));

        trackLinePaint.setStyle(Paint.Style.STROKE);
        trackLinePaint.setStrokeJoin(Paint.Join.ROUND);
        trackLinePaint.setStrokeCap(Paint.Cap.ROUND);
        trackLinePaint.setStrokeWidth(3.5f);

        recLinePaint.setStyle(Paint.Style.STROKE);
        recLinePaint.setStrokeJoin(Paint.Join.ROUND);
        recLinePaint.setStrokeCap(Paint.Cap.ROUND);
        recLinePaint.setStrokeWidth(4.0f);
        recLinePaint.setColor(Color.rgb(236, 66, 58));

        guideHaloPaint.setStyle(Paint.Style.STROKE);
        guideHaloPaint.setStrokeWidth(5.0f);
        guideHaloPaint.setColor(Color.argb(160, 5, 8, 12));
        guideHaloPaint.setPathEffect(new DashPathEffect(new float[] { 12f, 8f }, 0f));

        guideLinePaint.setStyle(Paint.Style.STROKE);
        guideLinePaint.setStrokeWidth(2.6f);
        guideLinePaint.setColor(Color.rgb(232, 126, 58));
        guideLinePaint.setPathEffect(new DashPathEffect(new float[] { 12f, 8f }, 0f));

        markerFillPaint.setStyle(Paint.Style.FILL);
        markerStrokePaint.setStyle(Paint.Style.STROKE);
        markerStrokePaint.setStrokeWidth(2f);

        labelBgPaint.setStyle(Paint.Style.FILL);
        labelBgPaint.setColor(Color.argb(200, 7, 11, 18));

        labelTextPaint.setTextSize(11f);
        labelTextPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        labelTextPaint.setColor(Color.rgb(244, 248, 255));

        scalePaint.setStyle(Paint.Style.STROKE);
        scalePaint.setStrokeWidth(2f);

        scaleBgPaint.setStyle(Paint.Style.FILL);

        vehicleGlowPaint.setStyle(Paint.Style.FILL);
        vehicleBodyPaint.setStyle(Paint.Style.FILL);
        vehicleBodyPaint.setColor(Color.rgb(56, 212, 255));
        vehicleWingPaint.setStyle(Paint.Style.FILL);
        vehicleWingPaint.setColor(Color.rgb(232, 126, 58));
        vehicleBorderPaint.setStyle(Paint.Style.STROKE);
        vehicleBorderPaint.setStrokeWidth(1.8f);
        vehicleBorderPaint.setColor(Color.rgb(6, 10, 16));
    }

    private void initVehicleShape() {
        vehiclePath.reset();
        vehiclePath.moveTo(0f, -15f);
        vehiclePath.lineTo(-11f, 11f);
        vehiclePath.lineTo(0f, 5.5f);
        vehiclePath.lineTo(11f, 11f);
        vehiclePath.close();

        vehicleRightWing.reset();
        vehicleRightWing.moveTo(0f, -15f);
        vehicleRightWing.lineTo(0f, 5.5f);
        vehicleRightWing.lineTo(11f, 11f);
        vehicleRightWing.close();
    }

    public void setVehicleState(VehicleState vs) {
        this.vehicleState = vs;
    }

    public void setWaypoints(List<WaypointStore.Waypoint> wps) {
        this.waypoints = wps;
        invalidate();
    }

    public void setGpxTracks(List<GpxManager.GpxTrack> tracks) {
        this.gpxTracks = tracks;
        invalidate();
    }

    public void setRecorder(GpxManager.TrackRecorder rec) {
        this.recorder = rec;
    }

    public void setMapReader(MbtilesReader reader) {
        if (this.mapReader != reader) {
            this.tileCache.clear();
            this.vectorCache.clear();
            this.mapReader = reader;
            invalidate();
        }
    }

    public MbtilesReader getMapReader() {
        return mapReader;
    }

    public void clearTileCache() {
        tileCache.clear();
        vectorCache.clear();
    }

    public void shutdown() {
        uiHandler.removeCallbacks(longPressRunnable);
        tileCache.shutdown();
        vectorCache.shutdown();
    }

    public void setNightMode(boolean night) {
        if (this.nightMode != night) {
            this.nightMode = night;
            invalidate();
        }
    }

    public void setNightFilterMode(int mode) {
        if (this.nightFilterMode != mode) {
            this.nightFilterMode = mode;
            invalidate();
        }
    }

    public int getNightFilterMode() {
        return nightFilterMode;
    }

    public void setUseMiles(boolean miles) {
        if (this.useMiles != miles) {
            this.useMiles = miles;
            invalidate();
        }
    }

    public void setHeadingUp(boolean hdgUp) {
        if (this.headingUp != hdgUp) {
            this.headingUp = hdgUp;
            invalidate();
        }
    }

    public boolean isHeadingUp() {
        return headingUp;
    }

    public void setFollowGps(boolean follow) {
        if (this.followGps != follow) {
            this.followGps = follow;
            if (listener != null) {
                listener.onFollowChanged(follow);
            }
            invalidate();
        }
    }

    public boolean isFollowGps() {
        return followGps;
    }

    public double getCenterLat() {
        return centerLat;
    }

    public double getCenterLon() {
        return centerLon;
    }

    public double getZoom() {
        return zoom;
    }

    public void setTarget(boolean active, double lat, double lon, String name) {
        this.hasTarget = active;
        this.targetLat = lat;
        this.targetLon = lon;
        this.targetName = name != null ? name : "";
        invalidate();
    }

    public boolean hasTarget() {
        return hasTarget;
    }

    public void setDroppedPin(boolean active, double lat, double lon, String name) {
        this.hasDroppedPin = active;
        this.droppedLat = lat;
        this.droppedLon = lon;
        this.droppedName = name != null ? name : "";
        invalidate();
    }

    public void centerOn(double lat, double lon, double optionalZoom) {
        this.centerLat = GeoMath.clampLat(lat);
        this.centerLon = GeoMath.normalizeLon(lon);
        if (optionalZoom > 0.0) {
            this.zoom = clampZoom(optionalZoom);
            if (listener != null) {
                listener.onZoomChanged(this.zoom);
            }
        }
        invalidate();
    }

    public void zoomBy(double delta) {
        double next = clampZoom(this.zoom + delta);
        if (Math.abs(next - this.zoom) > 0.001) {
            this.zoom = next;
            if (listener != null) {
                listener.onZoomChanged(this.zoom);
            }
            invalidate();
        }
    }

    public void setZoomTarget(double targetZ) {
        double clamped = clampZoom(targetZ);
        if (Math.abs(clamped - this.zoom) > 0.05) {
            this.zoom = this.zoom * 0.75 + clamped * 0.25;
            if (Math.abs(clamped - this.zoom) <= 0.05) {
                this.zoom = clamped;
            }
            if (listener != null) {
                listener.onZoomChanged(this.zoom);
            }
            invalidate();
        }
    }

    private double clampZoom(double z) {
        if (z < MIN_ZOOM) return MIN_ZOOM;
        if (z > MAX_ZOOM) return MAX_ZOOM;
        return z;
    }

    public void fitBounds(double minLat, double maxLat, double minLon, double maxLon) {
        int w = getWidth() > 0 ? getWidth() : 800;
        int h = getHeight() > 0 ? getHeight() : 480;
        double midLat = (minLat + maxLat) * 0.5;
        double midLon = (minLon + maxLon) * 0.5;
        double z = 15.0;
        for (int candidate = 16; candidate >= 3; candidate--) {
            double dx = Math.abs(GeoMath.lonToTileX(maxLon, candidate) - GeoMath.lonToTileX(minLon, candidate)) * 256.0;
            double dy = Math.abs(GeoMath.latToTileY(minLat, candidate) - GeoMath.latToTileY(maxLat, candidate)) * 256.0;
            if (dx <= w * 0.65 && dy <= h * 0.62) {
                z = candidate;
                break;
            }
        }
        setFollowGps(false);
        centerOn(midLat, midLon, z);
    }

    /** Called periodically (e.g. 200 ms) from MainActivity tick loop. */
    public void syncWithVehicle() {
        if (vehicleState == null) return;
        float targetHdg = vehicleState.getEffectiveBearing();
        float delta = GeoMath.shortestAngleDelta(smoothHeadingDeg, targetHdg);
        smoothHeadingDeg = GeoMath.normalizeAngle360(smoothHeadingDeg + delta * 0.35f);

        if (followGps && vehicleState.hasPosition()) {
            centerLat = GeoMath.clampLat(vehicleState.getEffectiveLat());
            centerLon = GeoMath.normalizeLon(vehicleState.getEffectiveLon());
        }
        invalidate();
    }

    private float getAnchorX(int w) {
        return w * 0.5f;
    }

    private float getAnchorY(int h) {
        return headingUp ? (h * 0.64f) : (h * 0.50f);
    }

    private float getMapRotationDeg() {
        return headingUp ? -smoothHeadingDeg : 0f;
    }

    private void latLonToScreen(double lat, double lon, int w, int h, float[] out) {
        double cx = GeoMath.lonToTileX(centerLon, zoom) * GeoMath.TILE_SIZE;
        double cy = GeoMath.latToTileY(centerLat, zoom) * GeoMath.TILE_SIZE;
        double px = GeoMath.lonToTileX(lon, zoom) * GeoMath.TILE_SIZE;
        double py = GeoMath.latToTileY(lat, zoom) * GeoMath.TILE_SIZE;
        float dx = (float) (px - cx);
        float dy = (float) (py - cy);

        float rotDeg = getMapRotationDeg();
        if (Math.abs(rotDeg) > 0.05f) {
            double rad = Math.toRadians(rotDeg);
            float cos = (float) Math.cos(rad);
            float sin = (float) Math.sin(rad);
            float rx = dx * cos - dy * sin;
            float ry = dx * sin + dy * cos;
            dx = rx;
            dy = ry;
        }
        out[0] = getAnchorX(w) + dx;
        out[1] = getAnchorY(h) + dy;
    }

    private void screenToLatLon(float sx, float sy, float[] outLatLon) {
        int w = getWidth();
        int h = getHeight();
        float dx = sx - getAnchorX(w);
        float dy = sy - getAnchorY(h);

        float rotDeg = getMapRotationDeg();
        if (Math.abs(rotDeg) > 0.05f) {
            double rad = Math.toRadians(-rotDeg);
            float cos = (float) Math.cos(rad);
            float sin = (float) Math.sin(rad);
            float rx = dx * cos - dy * sin;
            float ry = dx * sin + dy * cos;
            dx = rx;
            dy = ry;
        }
        double cx = GeoMath.lonToTileX(centerLon, zoom) * GeoMath.TILE_SIZE;
        double cy = GeoMath.latToTileY(centerLat, zoom) * GeoMath.TILE_SIZE;
        double tx = (cx + dx) / GeoMath.TILE_SIZE;
        double ty = (cy + dy) / GeoMath.TILE_SIZE;
        outLatLon[0] = (float) GeoMath.clampLat(GeoMath.tileYToLat(ty, zoom));
        outLatLon[1] = (float) GeoMath.normalizeLon(GeoMath.tileXToLon(tx, zoom));
    }

    private boolean isNightFilterEffective() {
        if (nightFilterMode == NIGHT_FILTER_ON) return true;
        if (nightFilterMode == NIGHT_FILTER_OFF) return false;
        // AUTO: do not double-invert tiles whose pack name looks dark already
        if (mapReader != null) {
            String low = mapReader.name.toLowerCase(Locale.US);
            if (low.contains("dark") || low.contains("night") || low.contains("obsidian")) {
                return false;
            }
        }
        return nightMode;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        // Background obsidian / slate day
        canvas.drawColor(nightMode ? Color.rgb(6, 10, 16) : Color.rgb(220, 228, 236));

        float ax = getAnchorX(w);
        float ay = getAnchorY(h);
        float rotDeg = getMapRotationDeg();

        // Draw tactical graticule behind / around tiles
        drawGraticule(canvas, w, h, ax, ay, rotDeg);

        // Draw base map layer (Vector MVT or Raster MBTiles)
        boolean drewVector = false;
        if (mapReader != null && mapReader.isOpen()) {
            if (mapReader.isVector) {
                drewVector = true;
                canvas.save();
                canvas.translate(ax, ay);
                if (Math.abs(rotDeg) > 0.05f) {
                    canvas.rotate(rotDeg);
                }
                vectorRenderer.drawGeometry(
                        canvas, vectorCache, mapReader,
                        centerLat, centerLon, zoom,
                        w, h, ax, ay, headingUp, nightMode);
                canvas.restore();
                // Always-upright screen-space city names, shields & street labels
                vectorRenderer.drawLabels(
                        canvas, zoom, w, h, ax, ay, rotDeg, nightMode);
            } else {
                canvas.save();
                canvas.translate(ax, ay);
                if (Math.abs(rotDeg) > 0.05f) {
                    canvas.rotate(rotDeg);
                }
                drawTiles(canvas, w, h, ax, ay);
                canvas.restore();
            }
        }
        if (drewVector) {
            // Keep graticule subtle or skipped when vector polygons cover the viewport
        }

        // Vector overlays (GPX, live recording, guidance, favorites, dropped pin, vehicle)
        drawGpxOverlays(canvas, w, h);
        drawLiveRecordingOverlay(canvas, w, h);
        drawGuidanceOverlay(canvas, w, h);
        drawWaypointsOverlay(canvas, w, h);
        drawDroppedPinOverlay(canvas, w, h);
        drawVehicleOverlay(canvas, w, h);

        // Dynamic bottom-left scale bar
        drawScaleBar(canvas, w, h);
    }

    private void drawGraticule(Canvas canvas, int w, int h, float ax, float ay, float rotDeg) {
        gridPaint.setColor(nightMode ? Color.argb(42, 56, 162, 206) : Color.argb(50, 60, 86, 114));
        gridLabelPaint.setColor(nightMode ? Color.argb(95, 110, 168, 200) : Color.argb(120, 42, 62, 84));

        double stepDeg;
        if (zoom >= 15) stepDeg = 0.01;
        else if (zoom >= 13) stepDeg = 0.02;
        else if (zoom >= 11) stepDeg = 0.05;
        else if (zoom >= 9) stepDeg = 0.25;
        else if (zoom >= 7) stepDeg = 1.0;
        else stepDeg = 5.0;

        double spanLon = (w / 256.0) * (360.0 / Math.pow(2.0, zoom)) * (headingUp ? 1.5 : 0.8);
        double spanLat = (h / 256.0) * (180.0 / Math.pow(2.0, zoom)) * (headingUp ? 1.6 : 0.8);
        double startLon = Math.floor((centerLon - spanLon) / stepDeg) * stepDeg;
        double endLon = centerLon + spanLon;
        double startLat = Math.floor((centerLat - spanLat) / stepDeg) * stepDeg;
        double endLat = centerLat + spanLat;

        canvas.save();
        canvas.translate(ax, ay);
        if (Math.abs(rotDeg) > 0.05f) {
            canvas.rotate(rotDeg);
        }
        double cx = GeoMath.lonToTileX(centerLon, zoom) * GeoMath.TILE_SIZE;
        double cy = GeoMath.latToTileY(centerLat, zoom) * GeoMath.TILE_SIZE;
        float diag = (float) Math.hypot(w, h);

        int guard = 0;
        for (double lon = startLon; lon <= endLon && guard < 40; lon += stepDeg, guard++) {
            float x = (float) (GeoMath.lonToTileX(lon, zoom) * GeoMath.TILE_SIZE - cx);
            canvas.drawLine(x, -diag, x, diag, gridPaint);
        }
        guard = 0;
        for (double lat = startLat; lat <= endLat && guard < 40; lat += stepDeg, guard++) {
            if (lat < -84.0 || lat > 84.0) continue;
            float y = (float) (GeoMath.latToTileY(lat, zoom) * GeoMath.TILE_SIZE - cy);
            canvas.drawLine(-diag, y, diag, y, gridPaint);
        }
        canvas.restore();
    }

    private void drawTiles(Canvas canvas, int w, int h, float ax, float ay) {
        int intZ = (int) Math.round(zoom);
        if (intZ < mapReader.minZoom) intZ = mapReader.minZoom;
        if (intZ > mapReader.maxZoom) intZ = mapReader.maxZoom;
        if (intZ < 0) intZ = 0;
        if (intZ > 19) intZ = 19;

        double scale = Math.pow(2.0, zoom - intZ);
        float tilePx = (float) (GeoMath.TILE_SIZE * scale);
        int maxTile = 1 << intZ;

        double centerTx = GeoMath.lonToTileX(centerLon, intZ);
        double centerTy = GeoMath.latToTileY(centerLat, intZ);

        // Expand coverage box when rotated so corners stay filled
        float padFactor = headingUp ? 1.42f : 1.04f;
        float halfW = (Math.max(ax, w - ax)) * padFactor;
        float halfH = (Math.max(ay, h - ay)) * padFactor;

        int minX = (int) Math.floor(centerTx - halfW / tilePx);
        int maxX = (int) Math.floor(centerTx + halfW / tilePx);
        int minY = (int) Math.floor(centerTy - halfH / tilePx);
        int maxY = (int) Math.floor(centerTy + halfH / tilePx);

        if (minY < 0) minY = 0;
        if (maxY >= maxTile) maxY = maxTile - 1;

        tilePaint.setColorFilter(isNightFilterEffective() ? nightColorFilter : null);

        for (int ty = minY; ty <= maxY; ty++) {
            float top = (float) ((ty - centerTy) * tilePx);
            float bottom = top + tilePx + 0.5f;
            for (int tx = minX; tx <= maxX; tx++) {
                int wrappedX = ((tx % maxTile) + maxTile) % maxTile;
                float left = (float) ((tx - centerTx) * tilePx);
                float right = left + tilePx + 0.5f;
                dstRect.set(left, top, right, bottom);

                Bitmap bmp = tileCache.getOrRequest(mapReader, intZ, wrappedX, ty);
                if (bmp != null) {
                    canvas.drawBitmap(bmp, null, dstRect, tilePaint);
                } else {
                    drawParentFallback(canvas, intZ, wrappedX, ty, dstRect);
                }
            }
        }
    }

    private void drawParentFallback(Canvas canvas, int z, int x, int y, RectF dest) {
        for (int dz = 1; dz <= 4; dz++) {
            int pz = z - dz;
            if (pz < 0) break;
            int shift = dz;
            int px = x >> shift;
            int py = y >> shift;
            Bitmap parent = tileCache.getIfCached(pz, px, py);
            if (parent != null) {
                int span = 1 << shift;
                int subX = x & (span - 1);
                int subY = y & (span - 1);
                int pw = parent.getWidth();
                int ph = parent.getHeight();
                int sx0 = (pw * subX) / span;
                int sy0 = (ph * subY) / span;
                int sx1 = (pw * (subX + 1)) / span;
                int sy1 = (ph * (subY + 1)) / span;
                srcRect.set(sx0, sy0, sx1, sy1);
                canvas.drawBitmap(parent, srcRect, dest, tilePaint);
                return;
            }
        }
    }

    private void drawGpxOverlays(Canvas canvas, int w, int h) {
        List<GpxManager.GpxTrack> list = gpxTracks;
        if (list == null || list.isEmpty()) return;

        for (int i = 0; i < list.size(); i++) {
            GpxManager.GpxTrack trk = list.get(i);
            if (trk == null || !trk.visible || trk.count < 1) continue;

            if (trk.count == 1) {
                latLonToScreen(trk.lats[0], trk.lons[0], w, h, tmpPoint);
                markerFillPaint.setColor(trk.color);
                canvas.drawCircle(tmpPoint[0], tmpPoint[1], 6f, markerFillPaint);
                continue;
            }

            tmpPath.reset();
            int stride = trk.count > 2500 ? (trk.count / 2000) : 1;
            latLonToScreen(trk.lats[0], trk.lons[0], w, h, tmpPoint);
            tmpPath.moveTo(tmpPoint[0], tmpPoint[1]);
            float startX = tmpPoint[0], startY = tmpPoint[1];

            for (int p = stride; p < trk.count; p += stride) {
                latLonToScreen(trk.lats[p], trk.lons[p], w, h, tmpPoint);
                tmpPath.lineTo(tmpPoint[0], tmpPoint[1]);
            }
            latLonToScreen(trk.lats[trk.count - 1], trk.lons[trk.count - 1], w, h, tmpPoint);
            tmpPath.lineTo(tmpPoint[0], tmpPoint[1]);
            float endX = tmpPoint[0], endY = tmpPoint[1];

            canvas.drawPath(tmpPath, trackHaloPaint);
            trackLinePaint.setColor(trk.color);
            canvas.drawPath(tmpPath, trackLinePaint);

            // Start (emerald) and End (copper) circles
            markerFillPaint.setColor(Color.rgb(52, 214, 142));
            markerStrokePaint.setColor(Color.rgb(8, 12, 18));
            canvas.drawCircle(startX, startY, 5.5f, markerFillPaint);
            canvas.drawCircle(startX, startY, 5.5f, markerStrokePaint);

            markerFillPaint.setColor(Color.rgb(232, 126, 58));
            canvas.drawCircle(endX, endY, 5.5f, markerFillPaint);
            canvas.drawCircle(endX, endY, 5.5f, markerStrokePaint);
        }
    }

    private void drawLiveRecordingOverlay(Canvas canvas, int w, int h) {
        if (recorder == null || !recorder.isRecording()) return;
        double[] lats = recorder.getLatsSnapshot();
        double[] lons = recorder.getLonsSnapshot();
        if (lats.length < 2) return;

        tmpPath.reset();
        latLonToScreen(lats[0], lons[0], w, h, tmpPoint);
        tmpPath.moveTo(tmpPoint[0], tmpPoint[1]);
        for (int i = 1; i < lats.length; i++) {
            latLonToScreen(lats[i], lons[i], w, h, tmpPoint);
            tmpPath.lineTo(tmpPoint[0], tmpPoint[1]);
        }
        canvas.drawPath(tmpPath, trackHaloPaint);
        canvas.drawPath(tmpPath, recLinePaint);
    }

    private void drawGuidanceOverlay(Canvas canvas, int w, int h) {
        if (!hasTarget) return;
        latLonToScreen(targetLat, targetLon, w, h, tmpPoint);
        float tx = tmpPoint[0];
        float ty = tmpPoint[1];

        if (vehicleState != null && vehicleState.hasPosition()) {
            latLonToScreen(vehicleState.getEffectiveLat(), vehicleState.getEffectiveLon(), w, h, tmpPoint);
            float vx = tmpPoint[0];
            float vy = tmpPoint[1];
            canvas.drawLine(vx, vy, tx, ty, guideHaloPaint);
            canvas.drawLine(vx, vy, tx, ty, guideLinePaint);
        }

        // Glowing target diamond pin
        markerFillPaint.setColor(Color.argb(70, 232, 126, 58));
        canvas.drawCircle(tx, ty, 14f, markerFillPaint);

        tmpPath.reset();
        tmpPath.moveTo(tx, ty - 11f);
        tmpPath.lineTo(tx + 9f, ty);
        tmpPath.lineTo(tx, ty + 11f);
        tmpPath.lineTo(tx - 9f, ty);
        tmpPath.close();
        markerFillPaint.setColor(Color.rgb(232, 126, 58));
        markerStrokePaint.setColor(Color.WHITE);
        canvas.drawPath(tmpPath, markerFillPaint);
        canvas.drawPath(tmpPath, markerStrokePaint);

        if (targetName.length() > 0) {
            drawBadge(canvas, tx, ty - 22f, targetName, Color.rgb(232, 126, 58));
        }
    }

    private void drawWaypointsOverlay(Canvas canvas, int w, int h) {
        List<WaypointStore.Waypoint> list = waypoints;
        if (list == null || list.isEmpty()) return;

        boolean showLabels = zoom >= 12.0;
        for (int i = 0; i < list.size(); i++) {
            WaypointStore.Waypoint wp = list.get(i);
            latLonToScreen(wp.lat, wp.lon, w, h, tmpPoint);
            float x = tmpPoint[0];
            float y = tmpPoint[1];
            if (x < -40 || x > w + 40 || y < -40 || y > h + 40) continue;

            markerFillPaint.setColor(Color.argb(65, 56, 212, 255));
            canvas.drawCircle(x, y, 10f, markerFillPaint);
            markerFillPaint.setColor(Color.rgb(56, 212, 255));
            markerStrokePaint.setColor(Color.rgb(6, 10, 16));
            canvas.drawCircle(x, y, 5.5f, markerFillPaint);
            canvas.drawCircle(x, y, 5.5f, markerStrokePaint);

            if (showLabels && wp.name.length() > 0 && i < 16) {
                String lbl = wp.name.length() > 16 ? wp.name.substring(0, 15) + "..." : wp.name;
                drawBadge(canvas, x, y - 16f, lbl, Color.rgb(56, 212, 255));
            }
        }
    }

    private void drawDroppedPinOverlay(Canvas canvas, int w, int h) {
        if (!hasDroppedPin) return;
        latLonToScreen(droppedLat, droppedLon, w, h, tmpPoint);
        float x = tmpPoint[0];
        float y = tmpPoint[1];

        markerStrokePaint.setColor(Color.rgb(232, 126, 58));
        markerStrokePaint.setStrokeWidth(2.2f);
        canvas.drawCircle(x, y, 13f, markerStrokePaint);
        canvas.drawLine(x - 18f, y, x - 6f, y, markerStrokePaint);
        canvas.drawLine(x + 6f, y, x + 18f, y, markerStrokePaint);
        canvas.drawLine(x, y - 18f, x, y - 6f, markerStrokePaint);
        canvas.drawLine(x, y + 6f, x, y + 18f, markerStrokePaint);
        markerFillPaint.setColor(Color.rgb(56, 212, 255));
        canvas.drawCircle(x, y, 4f, markerFillPaint);
        markerStrokePaint.setStrokeWidth(2f);

        if (droppedName.length() > 0) {
            drawBadge(canvas, x, y - 24f, droppedName, Color.rgb(56, 212, 255));
        }
    }

    private void drawBadge(Canvas canvas, float cx, float cy, String text, int accentColor) {
        float tw = labelTextPaint.measureText(text);
        float padX = 6f;
        float halfH = 9f;
        tmpRectF.set(cx - tw * 0.5f - padX, cy - halfH, cx + tw * 0.5f + padX, cy + halfH);
        labelBgPaint.setColor(nightMode ? Color.argb(215, 7, 11, 18) : Color.argb(225, 244, 248, 252));
        canvas.drawRoundRect(tmpRectF, 4f, 4f, labelBgPaint);
        markerStrokePaint.setColor(accentColor);
        markerStrokePaint.setStrokeWidth(1.2f);
        canvas.drawRoundRect(tmpRectF, 4f, 4f, markerStrokePaint);
        markerStrokePaint.setStrokeWidth(2f);
        labelTextPaint.setColor(nightMode ? Color.rgb(244, 248, 255) : Color.rgb(16, 24, 36));
        canvas.drawText(text, cx - tw * 0.5f, cy + 4f, labelTextPaint);
    }

    private void drawVehicleOverlay(Canvas canvas, int w, int h) {
        if (vehicleState == null || !vehicleState.hasPosition()) return;
        latLonToScreen(vehicleState.getEffectiveLat(), vehicleState.getEffectiveLon(), w, h, tmpPoint);
        float x = tmpPoint[0];
        float y = tmpPoint[1];

        // Accuracy ring when GPS reports accuracy
        if (!vehicleState.isDemoMode() && vehicleState.gpsAccuracyM > 2f) {
            double mpp = GeoMath.metersPerPixel(vehicleState.getEffectiveLat(), zoom);
            float accPx = (float) (vehicleState.gpsAccuracyM / mpp);
            if (accPx > 14f && accPx < 120f) {
                vehicleGlowPaint.setColor(Color.argb(38, 56, 212, 255));
                canvas.drawCircle(x, y, accPx, vehicleGlowPaint);
            }
        }

        // Subtle cyan halo
        vehicleGlowPaint.setColor(Color.argb(65, 56, 212, 255));
        canvas.drawCircle(x, y, 21f, vehicleGlowPaint);

        float arrowDeg = headingUp ? 0f : smoothHeadingDeg;
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(arrowDeg);
        canvas.drawPath(vehiclePath, vehicleBodyPaint);
        canvas.drawPath(vehicleRightWing, vehicleWingPaint);
        canvas.drawPath(vehiclePath, vehicleBorderPaint);
        canvas.restore();
    }

    private void drawScaleBar(Canvas canvas, int w, int h) {
        double mpp = GeoMath.metersPerPixel(centerLat, zoom);
        if (mpp <= 0.0) return;

        double targetPx = 92.0;
        String label;
        float barPx;

        if (useMiles) {
            double fpp = mpp * 3.28084;
            double bestFt = NICE_FEET[0];
            for (int i = 0; i < NICE_FEET.length; i++) {
                double px = NICE_FEET[i] / fpp;
                if (px <= 125.0) bestFt = NICE_FEET[i];
                if (px >= targetPx) break;
            }
            barPx = (float) Math.max(30.0, Math.min(130.0, bestFt / fpp));
            if (bestFt >= 5280.0) {
                label = String.format(Locale.US, "%d mi", Math.round(bestFt / 5280.0));
            } else {
                label = String.format(Locale.US, "%d ft", Math.round(bestFt));
            }
        } else {
            double bestM = NICE_METERS[0];
            for (int i = 0; i < NICE_METERS.length; i++) {
                double px = NICE_METERS[i] / mpp;
                if (px <= 125.0) bestM = NICE_METERS[i];
                if (px >= targetPx) break;
            }
            barPx = (float) Math.max(30.0, Math.min(130.0, bestM / mpp));
            if (bestM >= 1000.0) {
                label = String.format(Locale.US, "%d km", Math.round(bestM / 1000.0));
            } else {
                label = String.format(Locale.US, "%d m", Math.round(bestM));
            }
        }

        float x0 = 14f;
        float y0 = h - 12f;
        scaleBgPaint.setColor(nightMode ? Color.argb(175, 6, 10, 16) : Color.argb(185, 240, 245, 250));
        tmpRectF.set(x0 - 5f, y0 - 18f, x0 + barPx + 6f, y0 + 5f);
        canvas.drawRoundRect(tmpRectF, 4f, 4f, scaleBgPaint);

        scalePaint.setColor(nightMode ? Color.rgb(180, 224, 244) : Color.rgb(24, 38, 56));
        canvas.drawLine(x0, y0, x0 + barPx, y0, scalePaint);
        canvas.drawLine(x0, y0 - 5f, x0, y0 + 1f, scalePaint);
        canvas.drawLine(x0 + barPx, y0 - 5f, x0 + barPx, y0 + 1f, scalePaint);

        labelTextPaint.setColor(nightMode ? Color.rgb(218, 236, 250) : Color.rgb(20, 32, 46));
        canvas.drawText(label, x0 + 4f, y0 - 5f, labelTextPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        int action = ev.getAction() & MotionEvent.ACTION_MASK;
        int count = ev.getPointerCount();

        if (action == MotionEvent.ACTION_DOWN) {
            touchDownX = ev.getX();
            touchDownY = ev.getY();
            lastTouchX = touchDownX;
            lastTouchY = touchDownY;
            dragging = false;
            pinching = false;
            longPressFired = false;
            uiHandler.removeCallbacks(longPressRunnable);
            uiHandler.postDelayed(longPressRunnable, 550L);
            return true;
        }

        if (action == MotionEvent.ACTION_POINTER_DOWN && count >= 2) {
            uiHandler.removeCallbacks(longPressRunnable);
            pinching = true;
            dragging = true;
            lastPinchDist = pointerDistance(ev);
            return true;
        }

        if (action == MotionEvent.ACTION_MOVE) {
            if (pinching && count >= 2) {
                float dist = pointerDistance(ev);
                if (lastPinchDist > 12f && dist > 12f) {
                    double ratio = dist / lastPinchDist;
                    double deltaZ = Math.log(ratio) / Math.log(2.0);
                    zoomBy(deltaZ);
                    lastPinchDist = dist;
                }
                return true;
            }
            float x = ev.getX();
            float y = ev.getY();
            if (!dragging) {
                float moved = (float) Math.hypot(x - touchDownX, y - touchDownY);
                if (moved > 14f) {
                    dragging = true;
                    uiHandler.removeCallbacks(longPressRunnable);
                    if (followGps) {
                        setFollowGps(false);
                    }
                }
            }
            if (dragging && !pinching) {
                float dx = x - lastTouchX;
                float dy = y - lastTouchY;
                panByScreenDelta(dx, dy);
                lastTouchX = x;
                lastTouchY = y;
            }
            return true;
        }

        if (action == MotionEvent.ACTION_POINTER_UP) {
            if (count <= 2) {
                pinching = false;
                lastPinchDist = 0f;
            }
            return true;
        }

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            uiHandler.removeCallbacks(longPressRunnable);
            if (action == MotionEvent.ACTION_UP && !dragging && !pinching && !longPressFired) {
                long now = System.currentTimeMillis();
                float distPrev = (float) Math.hypot(ev.getX() - lastTapUpX, ev.getY() - lastTapUpY);
                if (now - lastTapUpMs < 320L && distPrev < 48f) {
                    // Double-tap zooms in toward tapped point
                    screenToLatLon(ev.getX(), ev.getY(), tmpPoint);
                    setFollowGps(false);
                    centerOn(tmpPoint[0], tmpPoint[1], zoom + 1.0);
                    lastTapUpMs = 0L;
                } else {
                    lastTapUpMs = now;
                    lastTapUpX = ev.getX();
                    lastTapUpY = ev.getY();
                }
            }
            dragging = false;
            pinching = false;
            return true;
        }
        return super.onTouchEvent(ev);
    }

    private float pointerDistance(MotionEvent ev) {
        if (ev.getPointerCount() < 2) return 0f;
        float dx = ev.getX(0) - ev.getX(1);
        float dy = ev.getY(0) - ev.getY(1);
        return (float) Math.hypot(dx, dy);
    }

    private void panByScreenDelta(float screenDx, float screenDy) {
        float dx = screenDx;
        float dy = screenDy;
        float rotDeg = getMapRotationDeg();
        if (Math.abs(rotDeg) > 0.05f) {
            double rad = Math.toRadians(-rotDeg);
            float cos = (float) Math.cos(rad);
            float sin = (float) Math.sin(rad);
            float rx = dx * cos - dy * sin;
            float ry = dx * sin + dy * cos;
            dx = rx;
            dy = ry;
        }
        double cx = GeoMath.lonToTileX(centerLon, zoom) * GeoMath.TILE_SIZE - dx;
        double cy = GeoMath.latToTileY(centerLat, zoom) * GeoMath.TILE_SIZE - dy;
        centerLat = GeoMath.clampLat(GeoMath.tileYToLat(cy / GeoMath.TILE_SIZE, zoom));
        centerLon = GeoMath.normalizeLon(GeoMath.tileXToLon(cx / GeoMath.TILE_SIZE, zoom));
        invalidate();
    }
}
