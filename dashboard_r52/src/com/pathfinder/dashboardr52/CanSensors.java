package com.pathfinder.dashboardr52;

import java.util.Locale;

/**
 * Catálogo y almacén en vivo de las 42 señales CAN-bus (Sensor.TYPE_* 12..53)
 * verificadas en sensors.default.so y android.hardware.Sensor de la Nissan Pathfinder 2017.
 *
 * Incluye un modo Demo opcional para probar instrumentos, TPMS, puertas y dirección
 * aun con el motor apagado en cochera; por defecto inicia 100 % en modo CAN real.
 */
public final class CanSensors {

    public static final int TYPE_MIN = 12;
    public static final int TYPE_MAX = 53;
    public static final int COUNT = TYPE_MAX - TYPE_MIN + 1;

    // Constantes exactas de android.hardware.Sensor (Ygomi HAL)
    public static final int TYPE_EFFECTIVE_TORQUE            = 12;
    public static final int TYPE_ENGINE_RPM                  = 13;
    public static final int TYPE_ENGINE_COOLANT_TEMPERATURE  = 14;
    public static final int TYPE_ENGINE_OIL_TEMPERATURE      = 15;
    public static final int TYPE_ENGINE_OIL_PRESSURE         = 16;
    public static final int TYPE_VEHICLE_SPEED               = 17;
    public static final int TYPE_DISTANCE_TO_EMPTY           = 18;
    public static final int TYPE_FUEL_CONSUMPTION_FINE       = 19;
    public static final int TYPE_TRANSVERSAL_ACCELERATION    = 20;
    public static final int TYPE_LONGITUDINAL_ACCELERATION   = 21;
    public static final int TYPE_GEAR_POSITION               = 22;
    public static final int TYPE_ACCELERATOR_PEDAL_POSITION  = 23;
    public static final int TYPE_BRAKE_PEDAL_POSITION        = 24;
    public static final int TYPE_STEERING_ANGLE              = 25;
    public static final int TYPE_REGENERATION                = 26;
    public static final int TYPE_ILLUMI                      = 27;
    public static final int TYPE_ECO_MODE                    = 28;
    public static final int TYPE_FUEL_CONSUMPTION_HISTORY    = 29;
    public static final int TYPE_AVERAGE_OF_FUEL_CONSUMPTION = 30;
    public static final int TYPE_MOMENT_FUEL_CONSUMPTION     = 31;
    public static final int TYPE_ENGINE_POWER                = 32;
    public static final int TYPE_DISPLAY_STYLE               = 33;
    public static final int TYPE_FLAT_TIRE                   = 34;
    public static final int TYPE_LOW_TIRE_PRESSURE           = 35;
    public static final int TYPE_TIRE_PRESSURE_DATA_FR       = 36;
    public static final int TYPE_TIRE_PRESSURE_DATA_FL       = 37;
    public static final int TYPE_TIRE_PRESSURE_DATA_RR       = 38;
    public static final int TYPE_TIRE_PRESSURE_DATA_RL       = 39;
    public static final int TYPE_TRANSMITTER_STATUS          = 40;
    public static final int TYPE_SETTING_PRESSURE_FRONT      = 41;
    public static final int TYPE_SETTING_PRESSURE_REAR       = 42;
    public static final int TYPE_DISTANCETOTALIZER           = 43;
    public static final int TYPE_FUEL_LOW                    = 44;
    public static final int TYPE_HAND_BRAKE                  = 45;
    public static final int TYPE_SELECT_PRESSURE_SUPPORT     = 46;
    public static final int TYPE_RESET_TPMS                  = 47;
    public static final int TYPE_ICC_EXISTANCE               = 48;
    public static final int TYPE_MARKET                      = 49;
    public static final int TYPE_DOOR_SW                     = 50;
    public static final int TYPE_FLASH_INDICATOR             = 51;
    public static final int TYPE_DGA_GENERATION              = 52;
    public static final int TYPE_IOP_ILL                     = 53;

    public static final class Spec {
        public final int type;
        public final String halName;
        public final String labelEs;
        public final String labelEn;
        public final String unit;
        public final float halMin;
        public final float halMax;

        public Spec(int type, String halName, String labelEs, String labelEn, String unit, float halMin, float halMax) {
            this.type = type;
            this.halName = halName;
            this.labelEs = labelEs;
            this.labelEn = labelEn;
            this.unit = unit;
            this.halMin = halMin;
            this.halMax = halMax;
        }

        public String getLabel() {
            return I18n.isSpanish() ? labelEs : labelEn;
        }
    }

    public static final Spec[] SPECS = new Spec[] {
        new Spec(12, "VS_ID_EFFECTIVE_TORQUE",            "Par efectivo",            "Effective Torque",       "N·m",   -5120f, 5115f),
        new Spec(13, "VS_ID_ENGINE_RPM",                  "Motor RPM",               "Engine RPM",             "rpm",   0f, 8191.75f),
        new Spec(14, "VS_ID_ENGINE_COOLANT_TEMPERATURE",  "Temp. refrigerante",      "Coolant Temp",           "°C",    -40f, 214f),
        new Spec(15, "VS_ID_ENGINE_OIL_TEMPERATURE",      "Temp. aceite motor",      "Engine Oil Temp",        "°C",    -50f, 205f),
        new Spec(16, "VS_ID_ENGINE_OIL_PRESSURE",         "Presión aceite",          "Engine Oil Pressure",    "MPa",   -0.098f, 0.879f),
        new Spec(17, "VS_ID_VEHICLE_SPEED",               "Velocidad vehículo",      "Vehicle Speed",          "km/h",  0f, 655.34f),
        new Spec(18, "VS_ID_DISTANCE_TO_EMPTY",           "Autonomía (DTE)",         "Distance to Empty",      "km",    0f, 6553.4f),
        new Spec(19, "VS_ID_FUEL_CONSUMPTION_FINE",       "Consumo fino",            "Fuel Consump. Fine",     "uL",    0f, 20479.688f),
        new Spec(20, "VS_ID_TRANSVERSAL_ACCELERATION",    "Aceleración lateral",     "Lateral Accel (G)",      "G",     -2f, 2f),
        new Spec(21, "VS_ID_LONGITUDINAL_ACCELERATION",   "Aceleración longit.",     "Longitudinal Accel",     "G",     -2f, 2f),
        new Spec(22, "VS_ID_GEAR_POSITION",               "Posición marcha",         "Gear Position",          "enum",  0f, 6f),
        new Spec(23, "VS_ID_ACCELERATOR_PEDAL_POSITION",  "Pedal acelerador",        "Accelerator Pedal",      "%",     0f, 125f),
        new Spec(24, "VS_ID_BRAKE_PEDAL_POSITION",        "Pedal freno",             "Brake Pedal",            "raw",   0f, 254f),
        new Spec(25, "VS_ID_STEERING_ANGLE",              "Ángulo volante",          "Steering Angle",         "°",     -899.9f, 900f),
        new Spec(26, "VS_ID_REGENERATION",                "Regeneración HEV",        "HEV Regeneration",       "kW",    0f, 63.5f),
        new Spec(27, "VS_ID_ILLUMI",                      "Iluminación faros",       "Headlight Illum.",       "0/1",   0f, 1f),
        new Spec(28, "VS_ID_ECO_MODE",                    "Eco Score",               "Eco Score",              "pts",   0f, 100f),
        new Spec(29, "VS_ID_FUEL_CONSUMPTION_HISTORY",    "Historial consumo",       "Fuel History",           "km/L",  0f, 200000f),
        new Spec(30, "VS_ID_AVERAGE_OF_FUEL_CONSUMPTION", "Consumo promedio",        "Avg Fuel Economy",       "km/L",  0f, 99.9f),
        new Spec(31, "VS_ID_MOMENT_FUEL_CONSUMPTION",     "Consumo instantáneo",     "Instant Fuel Econ.",     "km/L",  0f, 200000f),
        new Spec(32, "VS_ID_ENGINE_POWER",                "Potencia motor",          "Engine Power",           "W",     0f, 41900800f),
        new Spec(33, "VS_ID_DISPLAY_STYLE",               "Estilo pantalla",         "Display Style",          "enum",  0f, 3f),
        new Spec(34, "VS_ID_FLAT_TIRE",                   "Alerta ponchadura",       "Flat Tire Alert",        "mask",  0f, 15f),
        new Spec(35, "VS_ID_LOW_TIRE_PRESSURE",           "Alerta presión baja",     "Low Tire Press.",        "mask",  0f, 15f),
        new Spec(36, "VS_ID_TIRE_PRESSURE_DATA_FR",       "TPMS Del. Derecha (FR)",  "TPMS Front Right",       "PSI",   0f, 63.75f),
        new Spec(37, "VS_ID_TIRE_PRESSURE_DATA_FL",       "TPMS Del. Izquierda (FL)","TPMS Front Left",        "PSI",   0f, 63.75f),
        new Spec(38, "VS_ID_TIRE_PRESSURE_DATA_RR",       "TPMS Tras. Derecha (RR)", "TPMS Rear Right",        "PSI",   0f, 63.75f),
        new Spec(39, "VS_ID_TIRE_PRESSURE_DATA_RL",       "TPMS Tras. Izq. (RL)",    "TPMS Rear Left",         "PSI",   0f, 63.75f),
        new Spec(40, "VS_ID_TRANSMITTER_STATUS",          "Estado transmisor TPMS",  "TPMS Tx Status",         "mask",  0f, 15f),
        new Spec(41, "VS_ID_SETTING_PRESSURE_FRONT",      "Presión ref. delantera",  "Front Target Press.",    "enum",  0f, 15f),
        new Spec(42, "VS_ID_SETTING_PRESSURE_REAR",       "Presión ref. trasera",    "Rear Target Press.",     "enum",  0f, 15f),
        new Spec(43, "VS_ID_DISTANCETOTALIZER",           "Odómetro total",          "Total Odometer",         "km",    0f, 999999f),
        new Spec(44, "VS_ID_FUEL_LOW",                    "Reserva combustible",     "Low Fuel Warning",       "0/1",   0f, 1f),
        new Spec(45, "VS_ID_HAND_BRAKE",                  "Freno de mano",           "Parking Brake",          "0/1",   0f, 1f),
        new Spec(46, "VS_ID_SELECT_PRESSURE_SUPPORT",     "Soporte sel. TPMS",       "TPMS Select Support",    "0/1",   0f, 1f),
        new Spec(47, "VS_ID_RESET_TPMS",                  "Reset TPMS",              "TPMS Reset",             "enum",  0f, 3f),
        new Spec(48, "VS_ID_ICCExistance",                "Crucero Inteligente ICC", "ICC Existence",          "0/1",   0f, 1f),
        new Spec(49, "VS_ID_MARKET",                      "Código mercado",          "Market Code",            "enum",  0f, 255f),
        new Spec(50, "VS_ID_DOOR_SW",                     "Interruptores puertas",   "Door Switches",          "mask5", 0f, 31f),
        new Spec(51, "VS_ID_FLASH_INDICATOR",             "Direccionales / Hazard",  "Turn / Hazard Lamp",     "mask3", 0f, 7f),
        new Spec(52, "VS_ID_DGA_GENERATION",              "Generación DGA",          "DGA Generation",         "enum",  0f, 3f),
        new Spec(53, "VS_ID_IOP_ILL",                     "Iluminación tablero",     "Cluster Illum.",         "0/1",   0f, 1f)
    };

    // Estado en vivo (arreglos paralelos indexados por type - TYPE_MIN)
    private final boolean[] registered = new boolean[COUNT];
    private final boolean[] hasLive    = new boolean[COUNT];
    private final float[]   liveVal    = new float[COUNT];
    private final float[]   minObs     = new float[COUNT];
    private final float[]   maxObs     = new float[COUNT];
    private final int[]     eventCount = new int[COUNT];
    private final long[]    lastTimeMs = new long[COUNT];

    // Estado simulado para el modo Demo
    private volatile boolean demoMode = false;
    private final float[] demoVal = new float[COUNT];
    private float demoPhase = 0f;

    // GPS nativo ("ivi")
    public volatile boolean hasGps = false;
    public volatile double gpsLat = 0.0;
    public volatile double gpsLon = 0.0;
    public volatile float  gpsBearing = 0f;
    public volatile float  gpsSpeedKmh = 0f;
    public volatile boolean gpsSpeedDerived = false;
    public volatile int     gpsFixCount = 0;
    public volatile String gpsProviderUsed = "ninguno";
    public volatile String gpsAllProviders = "";

    // Estado de restricción / PKB nativo Clarion (ActivityManager.getVehicleRunningRestrictionState)
    public volatile int vehicleRestrictionState = -1;
    public volatile int restrictionEvents = 0;

    // Estado día/noche nativo Clarion (VirtualDisplayListener.onIndicateDisplayMode: 1=DAY, 2=NIGHT)
    public volatile int iviDisplayMode = 0;
    public volatile int iviDisplayModeEvents = 0;
    public volatile boolean displayListenerActive = false;

    // Modo noche reportado por Android Configuration.uiMode (0 = desconocido, 1 = día, 2 = noche)
    public volatile int uiNightMode = 0;

    // Estimador continuo de RPM (evita caída a 0 al soltar acelerador cuando RPM(13) no emite)
    private float estimatedRpm = 0f;
    private float learnedRpmPerKmh = 34.0f; // Aproximación VQ35 + CVT Pathfinder R52
    private long lastPowerTorqueRpmMs = 0L;
    private int rpmMode = 0; // 0=NONE, 1=RPM13, 2=PWR_TRQ, 3=COAST, 4=IDLE

    public CanSensors() {
        for (int i = 0; i < COUNT; i++) {
            minObs[i] = Float.MAX_VALUE;
            maxObs[i] = -Float.MAX_VALUE;
        }
    }

    public static int idx(int type) {
        return type - TYPE_MIN;
    }

    public synchronized void markRegistered(int type, boolean ok) {
        int i = idx(type);
        if (i >= 0 && i < COUNT) {
            registered[i] = ok;
        }
    }

    public synchronized void onCanEvent(int type, float value) {
        int i = idx(type);
        if (i < 0 || i >= COUNT) return;
        hasLive[i] = true;
        liveVal[i] = value;
        if (value < minObs[i]) minObs[i] = value;
        if (value > maxObs[i]) maxObs[i] = value;
        eventCount[i]++;
        lastTimeMs[i] = System.currentTimeMillis();
    }

    public void setDemoMode(boolean enabled) {
        demoMode = enabled;
        if (enabled) {
            stepDemo(0f);
        }
    }

    public boolean isDemoMode() {
        return demoMode;
    }

    /** Avanza la simulación realista (50 ms por paso) para pruebas en cochera. */
    public synchronized void stepDemo(float dtSec) {
        if (!demoMode) return;
        demoPhase += dtSec;
        double s1 = Math.sin(demoPhase * 0.45);
        double s2 = Math.sin(demoPhase * 0.85);
        double c1 = Math.cos(demoPhase * 0.35);

        float speed = (float) (68.0 + 58.0 * s1);
        if (speed < 0f) speed = 0f;
        float rpm = (float) (1150.0 + speed * 32.0 + 750.0 * Math.max(0.0, s2));
        if (rpm > 6800f) rpm = 6800f;
        float torque = (float) (110.0 + 185.0 * Math.max(0.0, s2));

        setDemo(TYPE_VEHICLE_SPEED, speed);
        setDemo(TYPE_ENGINE_RPM, rpm);
        setDemo(TYPE_EFFECTIVE_TORQUE, torque);
        setDemo(TYPE_ENGINE_POWER, rpm * torque);
        setDemo(TYPE_ENGINE_COOLANT_TEMPERATURE, 91.0f);
        setDemo(TYPE_ENGINE_OIL_TEMPERATURE, 98.0f);
        setDemo(TYPE_ENGINE_OIL_PRESSURE, (float) (0.24 + 0.22 * (rpm / 6500.0)));
        setDemo(TYPE_DISTANCE_TO_EMPTY, 412.5f);
        setDemo(TYPE_ACCELERATOR_PEDAL_POSITION, (float) (18.0 + 55.0 * Math.max(0.0, s2)));
        setDemo(TYPE_BRAKE_PEDAL_POSITION, s2 < -0.45 ? (float) (-s2 * 120.0) : 0f);
        setDemo(TYPE_STEERING_ANGLE, (float) (240.0 * Math.sin(demoPhase * 0.55)));
        setDemo(TYPE_TRANSVERSAL_ACCELERATION, (float) (0.42 * Math.sin(demoPhase * 0.55)));
        setDemo(TYPE_LONGITUDINAL_ACCELERATION, (float) (0.35 * c1));
        setDemo(TYPE_GEAR_POSITION, speed < 1.0f ? 1f : 4f);
        setDemo(TYPE_ECO_MODE, (float) (72.0 + 18.0 * c1));
        setDemo(TYPE_AVERAGE_OF_FUEL_CONSUMPTION, 9.4f);
        setDemo(TYPE_MOMENT_FUEL_CONSUMPTION, (float) (11.5 - 5.2 * Math.max(0.0, s2)));
        setDemo(TYPE_DISTANCETOTALIZER, 118452f);
        setDemo(TYPE_ILLUMI, 1f);
        setDemo(TYPE_IOP_ILL, 1f);
        setDemo(TYPE_FUEL_LOW, 0f);
        setDemo(TYPE_HAND_BRAKE, 0f);

        // TPMS: 3 llantas normales + RR ligeramente baja (27.5 PSI) para ver alerta ambar
        setDemo(TYPE_TIRE_PRESSURE_DATA_FL, 35.00f);
        setDemo(TYPE_TIRE_PRESSURE_DATA_FR, 34.75f);
        setDemo(TYPE_TIRE_PRESSURE_DATA_RL, 34.25f);
        setDemo(TYPE_TIRE_PRESSURE_DATA_RR, 27.50f);
        setDemo(TYPE_LOW_TIRE_PRESSURE, 4f); // bit de alerta ejemplo
        setDemo(TYPE_FLAT_TIRE, 0f);
        setDemo(TYPE_TRANSMITTER_STATUS, 15f);

        // Direccional ciclando suavemente y puerta piloto cada 8s en demo
        int cycle = ((int) demoPhase) % 12;
        setDemo(TYPE_FLASH_INDICATOR, (cycle >= 2 && cycle <= 4) ? 1f : (cycle >= 7 && cycle <= 9 ? 2f : 0f));
        setDemo(TYPE_DOOR_SW, (cycle == 10 || cycle == 11) ? 1f : 0f);
    }

    private void setDemo(int type, float v) {
        int i = idx(type);
        if (i >= 0 && i < COUNT) demoVal[i] = v;
    }

    public synchronized boolean hasValue(int type) {
        int i = idx(type);
        if (i < 0 || i >= COUNT) return false;
        return demoMode || hasLive[i];
    }

    public synchronized boolean hasRealValue(int type) {
        int i = idx(type);
        return i >= 0 && i < COUNT && hasLive[i];
    }

    public synchronized boolean isRegistered(int type) {
        int i = idx(type);
        return i >= 0 && i < COUNT && registered[i];
    }

    public synchronized float getValue(int type, float fallback) {
        int i = idx(type);
        if (i < 0 || i >= COUNT) return fallback;
        if (demoMode) return demoVal[i];
        return hasLive[i] ? liveVal[i] : fallback;
    }

    public synchronized float getRealValue(int type) {
        int i = idx(type);
        return (i >= 0 && i < COUNT) ? liveVal[i] : 0f;
    }

    public synchronized int getEventCount(int type) {
        int i = idx(type);
        return (i >= 0 && i < COUNT) ? eventCount[i] : 0;
    }

    public synchronized float getMinObs(int type) {
        int i = idx(type);
        return (i >= 0 && i < COUNT) ? minObs[i] : 0f;
    }

    public synchronized float getMaxObs(int type) {
        int i = idx(type);
        return (i >= 0 && i < COUNT) ? maxObs[i] : 0f;
    }

    public synchronized int getActiveRealCount() {
        int n = 0;
        for (int i = 0; i < COUNT; i++) {
            if (hasLive[i]) n++;
        }
        return n;
    }

    public synchronized int getRegisteredCount() {
        int n = 0;
        for (int i = 0; i < COUNT; i++) {
            if (registered[i]) n++;
        }
        return n;
    }

    /**
     * Estimador continuo de RPM (llamado cada ~50 ms desde el loop UI):
     *  1) Prioriza TYPE_ENGINE_RPM (13) cuando emite > 1 rpm.
     *  2) Si falta o está en 0, usa ENGINE_POWER (32) / EFFECTIVE_TORQUE (12) y aprende rpm/kmh.
     *  3) Al soltar el acelerador (desaceleración / coasting o ralentí), mantiene RPM realistas
     *     suavizadas desde la velocidad + relación aprendida o ralentí (~720 rpm) en vez de caer a 0.
     */
    public synchronized void stepRpmEstimator(float dtSec) {
        if (demoMode) {
            estimatedRpm = demoVal[idx(TYPE_ENGINE_RPM)];
            rpmMode = 1;
            return;
        }

        int iRpm = idx(TYPE_ENGINE_RPM);
        int iSpd = idx(TYPE_VEHICLE_SPEED);
        int iOil = idx(TYPE_ENGINE_OIL_PRESSURE);
        int iClt = idx(TYPE_ENGINE_COOLANT_TEMPERATURE);
        int iGear = idx(TYPE_GEAR_POSITION);
        float speedKmh = hasLive[iSpd] ? Math.max(0f, liveVal[iSpd]) : 0f;

        // 1. Sensor RPM directo
        if (hasLive[iRpm] && liveVal[iRpm] > 1f) {
            float direct = liveVal[iRpm];
            estimatedRpm = direct;
            rpmMode = 1;
            if (speedKmh >= 12f && direct >= 750f && direct <= 6800f) {
                float obsRatio = clamp(direct / speedKmh, 16f, 95f);
                learnedRpmPerKmh = learnedRpmPerKmh * 0.90f + obsRatio * 0.10f;
            }
            return;
        }

        // 2. Derivación directa desde POWER / TORQUE mientras hay carga de acelerador
        if (canDeriveRpmFromPowerTorque()) {
            float rawEst = Math.abs(liveVal[idx(TYPE_ENGINE_POWER)] / liveVal[idx(TYPE_EFFECTIVE_TORQUE)]);
            rawEst = clamp(rawEst, 550f, 7000f);
            if (speedKmh >= 12f && rawEst >= 750f && rawEst <= 6500f) {
                float obsRatio = clamp(rawEst / speedKmh, 16f, 95f);
                learnedRpmPerKmh = learnedRpmPerKmh * 0.88f + obsRatio * 0.12f;
            }
            if (estimatedRpm < 100f) {
                estimatedRpm = rawEst;
            } else {
                estimatedRpm = estimatedRpm + (rawEst - estimatedRpm) * 0.55f;
            }
            lastPowerTorqueRpmMs = System.currentTimeMillis();
            rpmMode = 2;
            return;
        }

        // 3. Sin carga (desaceleración / coasting o ralentí)
        boolean engineOff = hasLive[iOil] && liveVal[iOil] < 0.02f && speedKmh < 0.5f;
        if (engineOff) {
            estimatedRpm *= 0.72f;
            if (estimatedRpm < 40f) estimatedRpm = 0f;
            rpmMode = 0;
            return;
        }

        boolean engineRunning = (speedKmh > 0.5f)
                || (hasLive[iOil] && liveVal[iOil] >= 0.04f)
                || (lastPowerTorqueRpmMs > 0L)
                || (hasLive[iClt] && liveVal[iClt] >= 30f
                        && (hasLive[idx(TYPE_EFFECTIVE_TORQUE)] || hasLive[idx(TYPE_ENGINE_POWER)]));

        if (engineRunning) {
            int gearRaw = hasLive[iGear] ? Math.round(liveVal[iGear]) : 0;
            float target;
            if (gearRaw == 1 || gearRaw == 3 || speedKmh < 2.5f) {
                // P, N o vehículo detenido -> ralentí
                target = 720f;
                rpmMode = 4;
            } else {
                // En movimiento desacelerando (D / L / R) -> coasting por relación aprendida
                float ratioFactor = (gearRaw == 6) ? 1.15f : 0.86f;
                float coastTarget = clamp(speedKmh * learnedRpmPerKmh * ratioFactor, 820f, 4800f);
                // Evita salto artificial hacia arriba al soltar el pedal
                if (estimatedRpm > 850f && coastTarget > estimatedRpm) {
                    coastTarget = estimatedRpm;
                }
                target = coastTarget;
                rpmMode = 3;
            }
            estimatedRpm = estimatedRpm + (target - estimatedRpm) * 0.14f;
        } else {
            estimatedRpm = 0f;
            rpmMode = 0;
        }
    }

    private static float clamp(float v, float min, float max) {
        if (v < min) return min;
        if (v > max) return max;
        return v;
    }

    /**
     * RPM efectivas: prioriza TYPE_ENGINE_RPM (13); si no reporta o queda en 0 usa
     * el estimador continuo (POWER/TORQUE + coasting/ralentí) para no caer a 0 al desacelerar.
     */
    public synchronized boolean hasEffectiveRpm() {
        if (demoMode) return true;
        int iRpm = idx(TYPE_ENGINE_RPM);
        return hasLive[iRpm] || estimatedRpm > 1f || canDeriveRpmFromPowerTorque();
    }

    public synchronized float getEffectiveRpm() {
        if (demoMode) return demoVal[idx(TYPE_ENGINE_RPM)];
        int iRpm = idx(TYPE_ENGINE_RPM);
        if (hasLive[iRpm] && liveVal[iRpm] > 1f) {
            return liveVal[iRpm];
        }
        if (estimatedRpm > 1f) {
            return estimatedRpm;
        }
        if (canDeriveRpmFromPowerTorque()) {
            return clamp(Math.abs(liveVal[idx(TYPE_ENGINE_POWER)] / liveVal[idx(TYPE_EFFECTIVE_TORQUE)]), 550f, 7000f);
        }
        return 0f;
    }

    public synchronized boolean isRpmDerived() {
        if (demoMode) return false;
        int iRpm = idx(TYPE_ENGINE_RPM);
        if (hasLive[iRpm] && liveVal[iRpm] > 1f) return false;
        return rpmMode >= 2 || canDeriveRpmFromPowerTorque();
    }

    public synchronized String getRpmSourceLabel() {
        if (demoMode) return "DEMO";
        switch (rpmMode) {
            case 1: return "RPM(13)";
            case 2: return "PWR/TRQ";
            case 3: return "COAST";
            case 4: return "IDLE";
            default: return canDeriveRpmFromPowerTorque() ? "PWR/TRQ" : "---";
        }
    }

    private boolean canDeriveRpmFromPowerTorque() {
        int iPwr = idx(TYPE_ENGINE_POWER);
        int iTrq = idx(TYPE_EFFECTIVE_TORQUE);
        if (!hasLive[iPwr] || !hasLive[iTrq]) return false;
        return liveVal[iPwr] > 100f && Math.abs(liveVal[iTrq]) >= 8f;
    }

    /**
     * Estado de faros / iluminación: combina VirtualDisplayListener.onIndicateDisplayMode
     * (1=DIA, 2=NOCHE), CAN TYPE_ILLUMI (27), TYPE_IOP_ILL (53) y respaldo Android uiMode.
     */
    public synchronized boolean hasHeadlightsSignal() {
        if (demoMode) return true;
        return hasLive[idx(TYPE_ILLUMI)]
                || hasLive[idx(TYPE_IOP_ILL)]
                || iviDisplayMode == 1
                || iviDisplayMode == 2
                || uiNightMode != 0;
    }

    public synchronized boolean isHeadlightsOn() {
        if (demoMode) return demoVal[idx(TYPE_ILLUMI)] >= 0.5f;
        int iIll = idx(TYPE_ILLUMI);
        int iIop = idx(TYPE_IOP_ILL);
        boolean illOn = hasLive[iIll] && Math.abs(liveVal[iIll]) >= 0.5f;
        boolean iopOn = hasLive[iIop] && Math.abs(liveVal[iIop]) >= 0.5f;

        if (iviDisplayMode == 2) return true;
        if (iviDisplayMode == 1) return illOn || iopOn;
        if (illOn || iopOn) return true;

        boolean canEverSawIll = (hasLive[iIll] && maxObs[iIll] >= 0.5f)
                || (hasLive[iIop] && maxObs[iIop] >= 0.5f);
        if (!canEverSawIll && uiNightMode == 2) {
            return true;
        }
        return false;
    }

    public synchronized String getHeadlightsSource() {
        if (demoMode) return "DEMO";
        int iIll = idx(TYPE_ILLUMI);
        int iIop = idx(TYPE_IOP_ILL);
        boolean illOn = hasLive[iIll] && Math.abs(liveVal[iIll]) >= 0.5f;
        boolean iopOn = hasLive[iIop] && Math.abs(liveVal[iIop]) >= 0.5f;
        if (iviDisplayMode == 2) return "DISP_MODE(2)";
        if (iviDisplayMode == 1) {
            if (illOn) return "ILLUMI(27)";
            if (iopOn) return "IOP_ILL(53)";
            return "DISP_MODE(1)";
        }
        if (illOn) return "ILLUMI(27)";
        if (iopOn) return "IOP_ILL(53)";
        boolean canEverSawIll = (hasLive[iIll] && maxObs[iIll] >= 0.5f)
                || (hasLive[iIop] && maxObs[iIop] >= 0.5f);
        if (!canEverSawIll && uiNightMode == 2) return "uiMode";
        if (hasLive[iIll]) return "ILLUMI(27)";
        if (hasLive[iIop]) return "IOP_ILL(53)";
        if (uiNightMode != 0) return "uiMode";
        return I18n.t("sin señal", "no signal");
    }

    /**
     * Freno de estacionamiento: prioriza CAN TYPE_HAND_BRAKE (45);
     * si la R52 no emite 45, usa vehicleRestrictionState (0 = PKB puesto / detenido, 1..3 = sin PKB / en marcha).
     */
    public synchronized boolean hasHandBrakeSignal() {
        if (demoMode) return true;
        return hasLive[idx(TYPE_HAND_BRAKE)] || vehicleRestrictionState >= 0;
    }

    public synchronized boolean isHandBrakeOn() {
        if (demoMode) return demoVal[idx(TYPE_HAND_BRAKE)] >= 0.5f;
        int i = idx(TYPE_HAND_BRAKE);
        if (hasLive[i] && Math.abs(liveVal[i]) >= 0.5f) {
            return true;
        }
        boolean canEverSawHbOn = hasLive[i] && maxObs[i] >= 0.5f;
        if (canEverSawHbOn) {
            return false;
        }
        // Respaldo cuando CAN(45) queda fijo en 0 en la Pathfinder R52
        return vehicleRestrictionState == 0;
    }

    public synchronized String getHandBrakeSource() {
        if (demoMode) return "DEMO";
        int i = idx(TYPE_HAND_BRAKE);
        boolean canEverSawHbOn = hasLive[i] && maxObs[i] >= 0.5f;
        if ((hasLive[i] && Math.abs(liveVal[i]) >= 0.5f) || canEverSawHbOn) {
            return "CAN(45)";
        }
        if (vehicleRestrictionState >= 0) return "RESTR(" + vehicleRestrictionState + ")";
        if (hasLive[i]) return "CAN(45)";
        return I18n.t("N/D", "N/A");
    }

    /** Testigo real de reserva de combustible vía FUEL_LOW (44). */
    public synchronized boolean isFuelLow() {
        return hasValue(TYPE_FUEL_LOW) && Math.abs(getValue(TYPE_FUEL_LOW, 0f)) >= 0.5f;
    }

    public static String formatOilPressure(float mpa) {
        float psi = mpa * 145.04f;
        float bar = mpa * 10.0f;
        return String.format(Locale.US, "%.0f PSI (%.1f bar)", psi, bar);
    }

    public static String formatGear(float raw) {
        int g = Math.round(raw);
        // Verificado en Pathfinder R52 2017: 1=P, 2=R, 3=N, 4=D, 6=L (5=S/Ds, 16..22=M1..M7)
        switch (g) {
            case 0: return "--";
            case 1: return "P";
            case 2: return "R";
            case 3: return "N";
            case 4: return "D";
            case 5: return "S";
            case 6: return "L";
            default:
                if (g >= 16 && g <= 22) {
                    return "M" + (g - 15);
                }
                return String.valueOf(g);
        }
    }
}
