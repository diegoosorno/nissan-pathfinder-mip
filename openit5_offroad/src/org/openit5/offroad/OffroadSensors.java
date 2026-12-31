package org.openit5.offroad;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;

/**
 * Live CAN-bus & GPS telemetry store for OpenIT5 Off-Road & Towing.
 * Computes smoothed Pitch/Roll inclinometer angles, peak holds, zero offsets,
 * and optional FactoryConfigProvider vehicle metadata.
 */
public final class OffroadSensors {

    public static final int TYPE_TORQUE        = 12;
    public static final int TYPE_RPM           = 13;
    public static final int TYPE_COOLANT       = 14;
    public static final int TYPE_OIL_TEMP      = 15;
    public static final int TYPE_OIL_PRESS     = 16;
    public static final int TYPE_SPEED         = 17;
    public static final int TYPE_DTE           = 18;
    public static final int TYPE_LAT_G         = 20;
    public static final int TYPE_LONG_G        = 21;
    public static final int TYPE_GEAR          = 22;
    public static final int TYPE_ACCEL         = 23;
    public static final int TYPE_BRAKE         = 24;
    public static final int TYPE_STEERING      = 25;
    public static final int TYPE_ILLUMI        = 27;
    public static final int TYPE_FLAT_TIRE     = 34;
    public static final int TYPE_LOW_TIRE      = 35;
    public static final int TYPE_TPMS_FR       = 36;
    public static final int TYPE_TPMS_FL       = 37;
    public static final int TYPE_TPMS_RR       = 38;
    public static final int TYPE_TPMS_RL       = 39;
    public static final int TYPE_ODOMETER      = 43;
    public static final int TYPE_FUEL_LOW      = 44;
    public static final int TYPE_HAND_BRAKE    = 45;
    public static final int TYPE_DOOR_SW       = 50;
    public static final int TYPE_FLASH         = 51;

    public static final int[] SUBSCRIBED_TYPES = new int[]{
        TYPE_TORQUE, TYPE_RPM, TYPE_COOLANT, TYPE_OIL_TEMP, TYPE_OIL_PRESS,
        TYPE_SPEED, TYPE_DTE, TYPE_LAT_G, TYPE_LONG_G, TYPE_GEAR,
        TYPE_ACCEL, TYPE_BRAKE, TYPE_STEERING, TYPE_ILLUMI,
        TYPE_FLAT_TIRE, TYPE_LOW_TIRE, TYPE_TPMS_FR, TYPE_TPMS_FL,
        TYPE_TPMS_RR, TYPE_TPMS_RL, TYPE_ODOMETER, TYPE_FUEL_LOW,
        TYPE_HAND_BRAKE, TYPE_DOOR_SW, TYPE_FLASH
    };

    private static final String PREFS = "openit5_offroad_prefs";
    private static final String KEY_PITCH_ZERO = "pitch_zero";
    private static final String KEY_ROLL_ZERO  = "roll_zero";
    private static final String KEY_IMPERIAL   = "imperial";
    private static final String KEY_CHECK_PREFIX = "check_";

    // Live raw values
    public volatile boolean demoMode = false;
    public volatile boolean imperial = false;
    private float demoPhase = 0f;

    public volatile boolean hasTorque, hasRpm, hasCoolant, hasOilTemp, hasOilPress;
    public volatile boolean hasSpeed, hasDte, hasLatG, hasLongG, hasGear, hasAccel, hasBrake;
    public volatile boolean hasSteering, hasIllumi, hasTpmsFl, hasTpmsFr, hasTpmsRl, hasTpmsRr;
    public volatile boolean hasOdo, hasFuelLow, hasHandBrake, hasDoor, hasFlash;

    public volatile float torque, rpm, coolantC, oilTempC, oilPressMpa;
    public volatile float speedKmh, dteKm, latG, longG, accelPct, brakeRaw, steeringDeg;
    public volatile int gearRaw, flatMask, lowTireMask, doorMask, flashMask;
    public volatile float tpmsFl, tpmsFr, tpmsRl, tpmsRr, odometerKm;
    public volatile boolean nightDim, fuelLow, handBrake;

    // Smoothed inclinometer (degrees) & peaks
    public volatile float pitchRawDeg = 0f;
    public volatile float rollRawDeg = 0f;
    public volatile float pitchDeg = 0f;
    public volatile float rollDeg = 0f;
    public volatile float pitchZeroDeg = 0f;
    public volatile float rollZeroDeg = 0f;
    public volatile float maxPitchDeg = 0f;
    public volatile float maxRollDeg = 0f;
    public volatile float maxLatG = 0f;
    public volatile float maxLongG = 0f;

    // GPS ("ivi")
    public volatile boolean hasGps = false;
    public volatile double gpsLat = 0.0;
    public volatile double gpsLon = 0.0;
    public volatile double gpsAltM = 0.0;
    public volatile boolean hasAlt = false;
    public volatile float gpsBearing = 0f;
    public volatile boolean hasBearing = false;
    public volatile float gpsSpeedKmh = 0f;

    // Optional factory config info
    public volatile String vehicleInfo = "";

    // 6-item pre-trip / pre-tow checklist
    public final boolean[] checklist = new boolean[6];

    private final SharedPreferences prefs;

    public OffroadSensors(Context ctx) {
        prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        pitchZeroDeg = prefs.getFloat(KEY_PITCH_ZERO, 0f);
        rollZeroDeg = prefs.getFloat(KEY_ROLL_ZERO, 0f);
        imperial = prefs.getBoolean(KEY_IMPERIAL, false);
        for (int i = 0; i < checklist.length; i++) {
            checklist[i] = prefs.getBoolean(KEY_CHECK_PREFIX + i, false);
        }
        readFactoryConfig(ctx);
    }

    public void setImperial(boolean imp) {
        imperial = imp;
        prefs.edit().putBoolean(KEY_IMPERIAL, imp).commit();
    }

    public void toggleChecklist(int idx) {
        if (idx < 0 || idx >= checklist.length) return;
        checklist[idx] = !checklist[idx];
        prefs.edit().putBoolean(KEY_CHECK_PREFIX + idx, checklist[idx]).commit();
    }

    public void resetChecklist() {
        SharedPreferences.Editor ed = prefs.edit();
        for (int i = 0; i < checklist.length; i++) {
            checklist[i] = false;
            ed.putBoolean(KEY_CHECK_PREFIX + i, false);
        }
        ed.commit();
    }

    public void calibrateZero() {
        if (demoMode) {
            pitchZeroDeg = 0f;
            rollZeroDeg = 0f;
        } else {
            pitchZeroDeg = pitchRawDeg;
            rollZeroDeg = rollRawDeg;
        }
        prefs.edit()
                .putFloat(KEY_PITCH_ZERO, pitchZeroDeg)
                .putFloat(KEY_ROLL_ZERO, rollZeroDeg)
                .commit();
        pitchDeg = 0f;
        rollDeg = 0f;
        resetPeaks();
    }

    public void resetPeaks() {
        maxPitchDeg = 0f;
        maxRollDeg = 0f;
        maxLatG = 0f;
        maxLongG = 0f;
    }

    public void onCanEvent(int type, float val) {
        if (demoMode) return;
        switch (type) {
            case TYPE_TORQUE:     torque = val; hasTorque = true; break;
            case TYPE_RPM:        rpm = val; hasRpm = true; break;
            case TYPE_COOLANT:    coolantC = val; hasCoolant = true; break;
            case TYPE_OIL_TEMP:   oilTempC = val; hasOilTemp = true; break;
            case TYPE_OIL_PRESS:  oilPressMpa = val; hasOilPress = true; break;
            case TYPE_SPEED:      speedKmh = Math.max(0f, val); hasSpeed = true; break;
            case TYPE_DTE:        dteKm = val; hasDte = true; break;
            case TYPE_LAT_G:      latG = val; hasLatG = true; break;
            case TYPE_LONG_G:     longG = val; hasLongG = true; break;
            case TYPE_GEAR:       gearRaw = Math.round(val); hasGear = true; break;
            case TYPE_ACCEL:      accelPct = clamp(val, 0f, 100f); hasAccel = true; break;
            case TYPE_BRAKE:      brakeRaw = val; hasBrake = true; break;
            case TYPE_STEERING:   steeringDeg = val; hasSteering = true; break;
            case TYPE_ILLUMI:     nightDim = Math.abs(val) >= 0.5f; hasIllumi = true; break;
            case TYPE_FLAT_TIRE:  flatMask = Math.round(val); break;
            case TYPE_LOW_TIRE:   lowTireMask = Math.round(val); break;
            case TYPE_TPMS_FL:    tpmsFl = val; hasTpmsFl = true; break;
            case TYPE_TPMS_FR:    tpmsFr = val; hasTpmsFr = true; break;
            case TYPE_TPMS_RL:    tpmsRl = val; hasTpmsRl = true; break;
            case TYPE_TPMS_RR:    tpmsRr = val; hasTpmsRr = true; break;
            case TYPE_ODOMETER:   odometerKm = val; hasOdo = true; break;
            case TYPE_FUEL_LOW:   fuelLow = Math.abs(val) >= 0.5f; hasFuelLow = true; break;
            case TYPE_HAND_BRAKE: handBrake = Math.abs(val) >= 0.5f; hasHandBrake = true; break;
            case TYPE_DOOR_SW:    doorMask = Math.round(val); hasDoor = true; break;
            case TYPE_FLASH:      flashMask = Math.round(val); hasFlash = true; break;
        }
    }

    public void step(float dtSec) {
        if (demoMode) {
            demoPhase += dtSec;
            float pDeg = (float) (11.5 * Math.sin(demoPhase * 0.42) + 4.0 * Math.cos(demoPhase * 0.9));
            float rDeg = (float) (13.0 * Math.sin(demoPhase * 0.35 + 0.7));
            pitchDeg = pDeg;
            rollDeg = rDeg;
            latG = (float) Math.sin(Math.toRadians(rDeg));
            longG = (float) Math.sin(Math.toRadians(pDeg));
            steeringDeg = (float) (285.0 * Math.sin(demoPhase * 0.52));
            speedKmh = (float) (18.0 + 14.0 * Math.sin(demoPhase * 0.3));
            rpm = 1650f + speedKmh * 38f;
            torque = 185f + (float) (70.0 * Math.max(0.0, Math.sin(demoPhase * 0.6)));
            accelPct = 28f + (float) (32.0 * Math.max(0.0, Math.sin(demoPhase * 0.6)));
            coolantC = 96f + (float) (6.0 * Math.sin(demoPhase * 0.2));
            oilTempC = 112f + (float) (10.0 * Math.sin(demoPhase * 0.18));
            oilPressMpa = 0.28f + (float) (0.08 * Math.cos(demoPhase * 0.4));
            tpmsFl = 34.5f;
            tpmsFr = 34.25f;
            tpmsRl = 36.0f;
            tpmsRr = 32.25f;
            lowTireMask = 0;
            flatMask = 0;
            dteKm = 368f;
            odometerKm = 118452f;
            gearRaw = 4;
            handBrake = false;
            fuelLow = false;
            int cyc = ((int) demoPhase) % 10;
            flashMask = (cyc >= 2 && cyc <= 4) ? 1 : (cyc >= 7 && cyc <= 8 ? 4 : 0);
            doorMask = (cyc == 9) ? 16 : 0; // liftgate example
            gpsLat = 20.6736;
            gpsLon = -103.3440;
            gpsAltM = 1566.0 + 18.0 * Math.sin(demoPhase * 0.25);
            gpsBearing = (demoPhase * 12f) % 360f;
            if (gpsBearing < 0f) gpsBearing += 360f;
            hasGps = hasAlt = hasBearing = true;
            hasTorque = hasRpm = hasCoolant = hasOilTemp = hasOilPress = true;
            hasSpeed = hasDte = hasLatG = hasLongG = hasGear = hasAccel = true;
            hasSteering = hasTpmsFl = hasTpmsFr = hasTpmsRl = hasTpmsRr = true;
            hasOdo = hasFuelLow = hasHandBrake = hasDoor = hasFlash = true;
        } else {
            // Pitch/Roll from smoothed CAN accelerometers (1g = 90°)
            if (hasLongG) {
                pitchRawDeg = (float) Math.toDegrees(Math.asin(clamp(longG, -0.98f, 0.98f)));
                float targetPitch = pitchRawDeg - pitchZeroDeg;
                pitchDeg = pitchDeg + (targetPitch - pitchDeg) * 0.22f;
            }
            if (hasLatG) {
                rollRawDeg = (float) Math.toDegrees(Math.asin(clamp(latG, -0.98f, 0.98f)));
                float targetRoll = rollRawDeg - rollZeroDeg;
                rollDeg = rollDeg + (targetRoll - rollDeg) * 0.22f;
            }
        }

        if (Math.abs(pitchDeg) > maxPitchDeg) maxPitchDeg = Math.abs(pitchDeg);
        if (Math.abs(rollDeg) > maxRollDeg) maxRollDeg = Math.abs(rollDeg);
        if (Math.abs(latG) > maxLatG) maxLatG = Math.abs(latG);
        if (Math.abs(longG) > maxLongG) maxLongG = Math.abs(longG);
    }

    public boolean hasTowingAlert() {
        boolean hotCoolant = hasCoolant && coolantC > 103f;
        boolean hotOil = hasOilTemp && oilTempC > 125f;
        float oilPsi = oilPressMpa * 145.04f;
        boolean lowOil = hasOilPress && speedKmh > 10f && oilPsi < 18f;
        return hotCoolant || hotOil || lowOil;
    }

    public String getTowingAlertText() {
        if (hasCoolant && coolantC > 103f) {
            return I18n.t("ALERTA: Refrigerante alto", "ALERT: High coolant temp");
        }
        if (hasOilTemp && oilTempC > 125f) {
            return I18n.t("ALERTA: Aceite muy caliente", "ALERT: High oil temp");
        }
        float oilPsi = oilPressMpa * 145.04f;
        if (hasOilPress && speedKmh > 10f && oilPsi < 18f) {
            return I18n.t("ALERTA: Baja presión de aceite", "ALERT: Low oil pressure");
        }
        return "";
    }

    public String formatGear() {
        if (!hasGear) return "--";
        switch (gearRaw) {
            case 1: return "P";
            case 2: return "R";
            case 3: return "N";
            case 4: return "D";
            case 5: return "S";
            case 6: return "L";
            default:
                if (gearRaw >= 16 && gearRaw <= 22) return "M" + (gearRaw - 15);
                return String.valueOf(gearRaw);
        }
    }

    public static String cardinalFromDeg(float deg) {
        float d = deg % 360f;
        if (d < 0f) d += 360f;
        String[] dirs = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        int idx = Math.round(d / 45f) % 8;
        return dirs[idx];
    }

    private void readFactoryConfig(Context ctx) {
        Cursor c = null;
        try {
            c = ctx.getContentResolver().query(
                    Uri.parse("content://com.ygomi.FactoryConfigProvider/factoryConfig18"),
                    null, null, null, null);
            if (c != null && c.getCount() > 0) {
                vehicleInfo = "OEM CFG OK";
            }
        } catch (Exception ignored) {
            vehicleInfo = "";
        } finally {
            if (c != null) {
                try { c.close(); } catch (Exception ignored) {}
            }
        }
    }

    public static float clamp(float v, float min, float max) {
        if (v < min) return min;
        if (v > max) return max;
        return v;
    }
}
