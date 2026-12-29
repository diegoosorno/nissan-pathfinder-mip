package org.openit5.maps;

import android.location.Location;
import android.os.SystemClock;

/**
 * Live vehicle telemetry (CAN-bus sensors + native Clarion "ivi" GPS) and
 * smooth elliptical Demo simulator for bench/garage testing.
 */
public final class VehicleState {

    // Verified IT Gen 5 CAN sensor IDs (docs/IT5_PLATFORM_API.md)
    public static final int TYPE_VEHICLE_SPEED     = 17;
    public static final int TYPE_DISTANCE_TO_EMPTY = 18;
    public static final int TYPE_GEAR_POSITION     = 22;
    public static final int TYPE_STEERING_ANGLE    = 25;
    public static final int TYPE_ILLUMI            = 27;
    public static final int TYPE_FUEL_LOW          = 44;
    public static final int TYPE_IOP_ILL           = 53;

    // Theme mode constants
    public static final int THEME_AUTO  = 0;
    public static final int THEME_NIGHT = 1;
    public static final int THEME_DAY   = 2;

    // Default demo center: Paseo de la Reforma, Mexico City
    public static final double DEFAULT_LAT = 19.4270;
    public static final double DEFAULT_LON = -99.1677;

    // Live CAN values
    public volatile boolean hasCanSpeed = false;
    public volatile float canSpeedKmh = 0f;
    public volatile boolean hasDte = false;
    public volatile float dteKm = 0f;
    public volatile boolean hasFuelLow = false;
    public volatile float fuelLow = 0f;
    public volatile boolean hasGear = false;
    public volatile int gearRaw = 0;
    public volatile boolean hasSteering = false;
    public volatile float steeringDeg = 0f;
    public volatile boolean hasIllumi = false;
    public volatile float illumi = 0f;
    public volatile boolean hasIopIll = false;
    public volatile float iopIll = 0f;
    public volatile int canActiveCount = 0;

    private final boolean[] seenMask = new boolean[60];

    // Live GPS ("ivi" provider) values
    public volatile boolean hasGps = false;
    public volatile double gpsLat = DEFAULT_LAT;
    public volatile double gpsLon = DEFAULT_LON;
    public volatile float gpsBearing = 0f;
    public volatile float gpsSpeedKmh = 0f;
    public volatile double gpsAltitudeM = 0.0;
    public volatile float gpsAccuracyM = 0f;
    public volatile boolean gpsSpeedDerived = false;
    public volatile int gpsFixCount = 0;
    public volatile String gpsProviderUsed = "none";
    public volatile String gpsAllProviders = "[]";

    // Android Configuration.uiMode night state (0=unknown, 1=day, 2=night)
    public volatile int uiNightMode = 0;

    // Derived speed tracking (matches dashboard_r52 logic for navi_ps 1 Hz updates)
    private boolean gpsHasPrevFix = false;
    private double gpsPrevLat = 0.0;
    private double gpsPrevLon = 0.0;
    private long gpsPrevFixMs = 0L;
    private long gpsLastMoveMs = 0L;
    private final float[] gpsDistBuf = new float[2];

    // Smooth demo simulator
    private volatile boolean demoMode = false;
    private double demoCenterLat = DEFAULT_LAT;
    private double demoCenterLon = DEFAULT_LON;
    private double demoPhase = 0.0;
    private double demoLat = DEFAULT_LAT;
    private double demoLon = DEFAULT_LON;
    private float demoBearing = 0f;
    private float demoSpeedKmh = 48f;
    private float demoDteKm = 385f;
    private float demoSteeringDeg = 0f;

    public synchronized void onCanEvent(int type, float value) {
        if (type >= 0 && type < seenMask.length && !seenMask[type]) {
            seenMask[type] = true;
            canActiveCount++;
        }
        switch (type) {
            case TYPE_VEHICLE_SPEED:
                hasCanSpeed = true;
                canSpeedKmh = value < 0f ? 0f : value;
                break;
            case TYPE_DISTANCE_TO_EMPTY:
                hasDte = true;
                dteKm = value;
                break;
            case TYPE_FUEL_LOW:
                hasFuelLow = true;
                fuelLow = value;
                break;
            case TYPE_GEAR_POSITION:
                hasGear = true;
                gearRaw = Math.round(value);
                break;
            case TYPE_STEERING_ANGLE:
                hasSteering = true;
                steeringDeg = value;
                break;
            case TYPE_ILLUMI:
                hasIllumi = true;
                illumi = value;
                break;
            case TYPE_IOP_ILL:
                hasIopIll = true;
                iopIll = value;
                break;
            default:
                break;
        }
    }

    public void resetGpsDerivative() {
        gpsHasPrevFix = false;
        gpsPrevFixMs = 0L;
        gpsLastMoveMs = 0L;
    }

    public void applyLocation(Location loc, boolean isLastKnown) {
        if (loc == null) return;
        double lat = loc.getLatitude();
        double lon = loc.getLongitude();
        boolean validCoords = Math.abs(lat) > 0.0001 || Math.abs(lon) > 0.0001;
        if (!validCoords) return;

        hasGps = true;
        gpsLat = lat;
        gpsLon = lon;
        if (loc.hasBearing()) {
            gpsBearing = GeoMath.normalizeAngle360(loc.getBearing());
        }
        if (loc.hasAltitude()) {
            gpsAltitudeM = loc.getAltitude();
        }
        if (loc.hasAccuracy()) {
            gpsAccuracyM = loc.getAccuracy();
        }
        if (!isLastKnown) {
            gpsFixCount++;
        }

        long nowMs = SystemClock.elapsedRealtime();
        if (loc.hasSpeed() && loc.getSpeed() >= 0f) {
            gpsSpeedKmh = loc.getSpeed() * 3.6f;
            gpsSpeedDerived = false;
            gpsLastMoveMs = nowMs;
        } else if (!isLastKnown) {
            gpsSpeedDerived = true;
            if (!gpsHasPrevFix) {
                gpsPrevLat = lat;
                gpsPrevLon = lon;
                gpsPrevFixMs = nowMs;
                gpsLastMoveMs = nowMs;
                gpsHasPrevFix = true;
            } else {
                Location.distanceBetween(gpsPrevLat, gpsPrevLon, lat, lon, gpsDistBuf);
                float distM = gpsDistBuf[0];
                long dtMs = nowMs - gpsPrevFixMs;
                if (distM < 0.4f) {
                    if ((nowMs - gpsLastMoveMs) >= 2500L) {
                        gpsSpeedKmh = 0f;
                        gpsPrevLat = lat;
                        gpsPrevLon = lon;
                        gpsPrevFixMs = nowMs;
                    }
                } else {
                    if (dtMs >= 300L && dtMs <= 5000L) {
                        float rawKmh = (distM / (dtMs / 1000.0f)) * 3.6f;
                        if (rawKmh <= 280.0f) {
                            if (rawKmh < 1.5f) {
                                gpsSpeedKmh = 0f;
                            } else if (gpsSpeedKmh < 1.0f) {
                                gpsSpeedKmh = rawKmh;
                            } else {
                                gpsSpeedKmh = gpsSpeedKmh * 0.45f + rawKmh * 0.55f;
                            }
                        }
                    }
                    if (!loc.hasBearing() && distM >= 2.0f) {
                        gpsBearing = GeoMath.bearingDegrees(gpsPrevLat, gpsPrevLon, lat, lon);
                    }
                    gpsPrevLat = lat;
                    gpsPrevLon = lon;
                    gpsPrevFixMs = nowMs;
                    gpsLastMoveMs = nowMs;
                }
            }
        }
    }

    public boolean isDemoMode() {
        return demoMode;
    }

    public void setDemoMode(boolean enabled) {
        demoMode = enabled;
        if (enabled) {
            stepDemo(0f);
        }
    }

    public void setDemoCenter(double lat, double lon) {
        demoCenterLat = GeoMath.clampLat(lat);
        demoCenterLon = GeoMath.normalizeLon(lon);
        stepDemo(0f);
    }

    public synchronized void stepDemo(float dtSec) {
        if (!demoMode) return;
        // ~1.8 km elliptical loop around demoCenter
        double latScale = 0.0145;
        double lonCos = Math.cos(Math.toRadians(demoCenterLat));
        if (lonCos < 0.2) lonCos = 0.2;
        double lonScale = 0.0185 / lonCos;

        demoSpeedKmh = (float) (54.0 + 22.0 * Math.sin(demoPhase * 1.4));
        if (demoSpeedKmh < 32f) demoSpeedKmh = 32f;
        if (demoSpeedKmh > 78f) demoSpeedKmh = 78f;

        // Advance phase proportionally to speed (~0.012 rad/s at 54 km/h -> ~200s per lap)
        double omega = (demoSpeedKmh / 54.0) * 0.014;
        double prevLat = demoCenterLat + Math.sin(demoPhase) * latScale;
        double prevLon = demoCenterLon + Math.cos(demoPhase) * lonScale;
        demoPhase += omega * dtSec;
        double nextLat = demoCenterLat + Math.sin(demoPhase) * latScale;
        double nextLon = demoCenterLon + Math.cos(demoPhase) * lonScale;

        demoLat = nextLat;
        demoLon = nextLon;
        double aheadLat = demoCenterLat + Math.sin(demoPhase + 0.02) * latScale;
        double aheadLon = demoCenterLon + Math.cos(demoPhase + 0.02) * lonScale;
        demoBearing = GeoMath.bearingDegrees(prevLat, prevLon, aheadLat, aheadLon);
        demoSteeringDeg = (float) (28.0 * Math.sin(demoPhase * 2.0));
        demoDteKm = 385f;
    }

    public boolean hasPosition() {
        return demoMode || hasGps;
    }

    public double getEffectiveLat() {
        return demoMode ? demoLat : gpsLat;
    }

    public double getEffectiveLon() {
        return demoMode ? demoLon : gpsLon;
    }

    public float getEffectiveBearing() {
        return demoMode ? demoBearing : gpsBearing;
    }

    public float getEffectiveSpeedKmh() {
        if (demoMode) return demoSpeedKmh;
        if (hasCanSpeed) return canSpeedKmh;
        if (hasGps) return gpsSpeedKmh;
        return 0f;
    }

    public boolean isDteValid() {
        if (demoMode) return true;
        if (!hasDte) return false;
        if (hasFuelLow && fuelLow >= 0.5f) return false;
        return dteKm >= 0f && dteKm < 6500f;
    }

    public float getEffectiveDteKm() {
        return demoMode ? demoDteKm : dteKm;
    }

    public String getGearText() {
        if (demoMode) return "D";
        if (!hasGear) return "--";
        switch (gearRaw) {
            case 1: return "P";
            case 2: return "R";
            case 3: return "N";
            case 4: return "D";
            case 6: return "L";
            default: return "?";
        }
    }

    public boolean isNightEffective(int themeMode) {
        if (themeMode == THEME_NIGHT) return true;
        if (themeMode == THEME_DAY) return false;
        // AUTO: prefer CAN headlight / panel illumination, fallback to uiMode, default night
        if (hasIllumi) return illumi >= 0.5f;
        if (hasIopIll) return iopIll >= 0.5f;
        if (uiNightMode == 2) return true;
        if (uiNightMode == 1) return false;
        return true;
    }
}
