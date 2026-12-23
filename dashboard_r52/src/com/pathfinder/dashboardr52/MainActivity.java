package com.pathfinder.dashboardr52;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Dashboard R52 v2.0 — Estética "Timeless Japanese Futurism" (Nissan 2025).
 * Compatible 100 % con Android 2.3.7 (API 10) en Nissan Pathfinder 2017 (800x480).
 *
 * Vistas:
 *  1) TABLERO (Clásica / Enhanced):
 *     - Clásica  : Velocímetro y tacómetro analógicos minimalistas con aros luminosos.
 *     - Enhanced : Arcos laterales futuristas + silueta central Pathfinder R52 y micro-TPMS.
 *  2) ÁGUILA / TPMS : Vista superior SUV con giro de ruedas, 4 módulos TPMS y Fuerza G.
 *  3) TÉCNICA       : Matriz viva de 42 señales CAN, FactoryConfig, GPS "ivi" y botón Term.apk.
 */
public class MainActivity extends Activity implements SensorEventListener, LocationListener, TechInfoView.ActionsListener {

    private static final int TAB_CLUSTER = 0;
    private static final int TAB_EAGLE   = 1;
    private static final int TAB_TECH    = 2;

    private static final int THEME_AUTO  = 0;
    private static final int THEME_NIGHT = 1;
    private static final int THEME_DAY   = 2;

    private final CanSensors canSensors = new CanSensors();
    private SensorManager sensorManager;
    private LocationManager locationManager;
    private ActivityManager activityManager;
    private Method getRestrictionMethod;
    private boolean restrictionReceiverRegistered = false;

    private final BroadcastReceiver restrictionReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent != null && intent.hasExtra("restrictionState")) {
                canSensors.vehicleRestrictionState = intent.getIntExtra("restrictionState", -1);
            }
        }
    };

    private LinearLayout topBar;
    private View topHorizonLine;
    private final TextView[] tabLabels = new TextView[3];
    private final View[] tabUnderlines = new View[3];
    private Button btnStyleToggle;
    private TextView tvTopStatus;
    private FrameLayout contentContainer;

    private AnalogClusterView classicView;
    private EnhancedClusterView enhancedView;
    private EagleTpmsView eagleView;
    private TechInfoView techView;

    private int currentTab = TAB_CLUSTER;
    private boolean enhancedCluster = false; // Alterna Clásica <-> Enhanced en TABLERO
    private int themeMode = THEME_AUTO;
    private boolean effectiveNight = true;

    private final Handler uiHandler = new Handler();
    private int frameCounter = 0;
    private final SimpleDateFormat clockFmt = new SimpleDateFormat("HH:mm", Locale.US);

    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            frameCounter++;
            if (canSensors.isDemoMode()) {
                canSensors.stepDemo(0.05f);
            }

            boolean wantNight;
            if (themeMode == THEME_NIGHT) {
                wantNight = true;
            } else if (themeMode == THEME_DAY) {
                wantNight = false;
            } else {
                if (canSensors.hasRealValue(CanSensors.TYPE_ILLUMI)) {
                    wantNight = canSensors.getRealValue(CanSensors.TYPE_ILLUMI) >= 0.5f;
                } else {
                    wantNight = true;
                }
            }
            if (wantNight != effectiveNight) {
                effectiveNight = wantNight;
                applyThemeToAll();
            }

            if (currentTab == TAB_CLUSTER) {
                if (enhancedCluster) {
                    enhancedView.updateFromSensors(canSensors);
                } else {
                    classicView.updateFromSensors(canSensors);
                }
            } else if (currentTab == TAB_EAGLE) {
                eagleView.updateFromSensors(canSensors);
            } else if (currentTab == TAB_TECH && (frameCounter % 10 == 0)) {
                techView.refreshData(canSensors);
            }

            if (frameCounter % 10 == 0) {
                pollVehicleRestrictionState();
                updateTopStatus();
            }

            uiHandler.postDelayed(this, 50L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        I18n.sync(this);
        activityManager = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        if (activityManager != null) {
            try {
                getRestrictionMethod = activityManager.getClass().getMethod("getVehicleRunningRestrictionState");
            } catch (Exception ignored) {
                getRestrictionMethod = null;
            }
        }

        buildUi();
        selectTab(TAB_CLUSTER);
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        // Barra superior "Horizon" minimalista (pestañas planas con subrayado luminoso Akatsuki)
        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setPadding(8, 2, 8, 0);
        topBar.setGravity(Gravity.CENTER_VERTICAL);

        String[] tabNames = new String[] { "TABLERO", "ÁGUILA / TPMS", "TÉCNICA" };
        for (int i = 0; i < 3; i++) {
            final int tabIdx = i;
            LinearLayout tabCol = new LinearLayout(this);
            tabCol.setOrientation(LinearLayout.VERTICAL);
            tabCol.setGravity(Gravity.CENTER);
            tabCol.setClickable(true);
            tabCol.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectTab(tabIdx);
                }
            });

            TextView lbl = new TextView(this);
            lbl.setText(tabNames[i]);
            lbl.setTextSize(13f);
            lbl.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            lbl.setGravity(Gravity.CENTER);
            lbl.setSingleLine(true);
            tabCol.addView(lbl, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.FILL_PARENT, 0, 1.0f));

            View underline = new View(this);
            LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.FILL_PARENT, 3);
            ulp.setMargins(14, 0, 14, 0);
            tabCol.addView(underline, ulp);

            LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.FILL_PARENT, 1.0f);
            topBar.addView(tabCol, colLp);

            tabLabels[i] = lbl;
            tabUnderlines[i] = underline;
        }

        // Botón compacto para alternar Vista Clásica <-> Enhanced (estilo Nissan 2025)
        btnStyleToggle = new Button(this);
        btnStyleToggle.setText("ENHANCED");
        btnStyleToggle.setTextSize(10.5f);
        btnStyleToggle.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        btnStyleToggle.setSingleLine(true);
        btnStyleToggle.setPadding(8, 0, 8, 0);
        btnStyleToggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                enhancedCluster = !enhancedCluster;
                updateVisibleViews();
                styleTopBar();
            }
        });
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(106, 32);
        stLp.setMargins(6, 0, 6, 2);
        topBar.addView(btnStyleToggle, stLp);

        tvTopStatus = new TextView(this);
        tvTopStatus.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        tvTopStatus.setTextSize(11.5f);
        tvTopStatus.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        tvTopStatus.setSingleLine(true);
        tvTopStatus.setPadding(4, 0, 2, 2);
        topBar.addView(tvTopStatus, new LinearLayout.LayoutParams(
                156, LinearLayout.LayoutParams.FILL_PARENT));

        root.addView(topBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, 44));

        topHorizonLine = new View(this);
        root.addView(topHorizonLine, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, 1));

        // Contenedor principal de las vistas
        contentContainer = new FrameLayout(this);
        classicView  = new AnalogClusterView(this);
        enhancedView = new EnhancedClusterView(this);
        eagleView    = new EagleTpmsView(this);
        techView     = new TechInfoView(this, this);

        FrameLayout.LayoutParams fill = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.FILL_PARENT,
                FrameLayout.LayoutParams.FILL_PARENT);
        contentContainer.addView(classicView, fill);
        contentContainer.addView(enhancedView, fill);
        contentContainer.addView(eagleView, fill);
        contentContainer.addView(techView, fill);

        root.addView(contentContainer, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, 0, 1.0f));

        setContentView(root);
        applyThemeToAll();
        techView.updateButtonLabels(canSensors.isDemoMode(), getThemeLabel());
    }

    private void selectTab(int tab) {
        currentTab = tab;
        updateVisibleViews();
        styleTopBar();
    }

    private void updateVisibleViews() {
        classicView.setVisibility(currentTab == TAB_CLUSTER && !enhancedCluster ? View.VISIBLE : View.GONE);
        enhancedView.setVisibility(currentTab == TAB_CLUSTER && enhancedCluster ? View.VISIBLE : View.GONE);
        eagleView.setVisibility(currentTab == TAB_EAGLE ? View.VISIBLE : View.GONE);
        techView.setVisibility(currentTab == TAB_TECH ? View.VISIBLE : View.GONE);
        btnStyleToggle.setVisibility(currentTab == TAB_CLUSTER ? View.VISIBLE : View.INVISIBLE);

        if (currentTab == TAB_TECH) {
            techView.refreshData(canSensors);
        } else if (currentTab == TAB_EAGLE) {
            eagleView.updateFromSensors(canSensors);
        } else if (enhancedCluster) {
            enhancedView.updateFromSensors(canSensors);
        } else {
            classicView.updateFromSensors(canSensors);
        }
    }

    private void styleTopBar() {
        int copper = effectiveNight ? Color.rgb(232, 126, 58) : Color.rgb(198, 92, 30);
        int cyan   = effectiveNight ? Color.rgb(56, 212, 255) : Color.rgb(0, 134, 178);
        int activeTxt = effectiveNight ? Color.rgb(248, 251, 255) : Color.rgb(14, 22, 32);
        int idleTxt   = effectiveNight ? Color.rgb(116, 136, 160) : Color.rgb(92, 108, 126);

        for (int i = 0; i < tabLabels.length; i++) {
            if (i == currentTab) {
                tabLabels[i].setTextColor(activeTxt);
                tabUnderlines[i].setBackgroundColor(copper);
            } else {
                tabLabels[i].setTextColor(idleTxt);
                tabUnderlines[i].setBackgroundColor(Color.TRANSPARENT);
            }
        }

        btnStyleToggle.setText(enhancedCluster ? I18n.t("CLÁSICA", "CLASSIC") : "ENHANCED");
        btnStyleToggle.setTextColor(enhancedCluster ? Color.WHITE : cyan);
        btnStyleToggle.setBackgroundColor(enhancedCluster
                ? copper
                : (effectiveNight ? Color.rgb(16, 26, 38) : Color.rgb(212, 224, 238)));
    }

    private void applyThemeToAll() {
        topBar.setBackgroundColor(effectiveNight ? Color.rgb(7, 10, 16) : Color.rgb(226, 232, 240));
        topHorizonLine.setBackgroundColor(effectiveNight
                ? Color.argb(120, 56, 162, 206) : Color.argb(130, 120, 152, 180));
        tvTopStatus.setTextColor(effectiveNight ? Color.rgb(146, 198, 232) : Color.rgb(28, 44, 62));
        styleTopBar();
        classicView.setNightMode(effectiveNight);
        enhancedView.setNightMode(effectiveNight);
        eagleView.setNightMode(effectiveNight);
        techView.setNightMode(effectiveNight);
    }

    private void refreshLanguageAll() {
        tabLabels[0].setText(I18n.t("TABLERO", "CLUSTER"));
        tabLabels[1].setText(I18n.t("ÁGUILA / TPMS", "EAGLE / TPMS"));
        tabLabels[2].setText(I18n.t("TÉCNICA", "TECH"));
        styleTopBar();
        classicView.refreshLanguage();
        techView.refreshLanguage();
        techView.updateButtonLabels(canSensors.isDemoMode(), getThemeLabel());
        enhancedView.invalidate();
        eagleView.invalidate();
        if (currentTab == TAB_TECH) {
            techView.refreshData(canSensors);
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (I18n.sync(this)) {
            refreshLanguageAll();
        }
    }

    private String getThemeLabel() {
        if (themeMode == THEME_NIGHT) return I18n.t("NOCHE", "NIGHT");
        if (themeMode == THEME_DAY) return I18n.t("DÍA", "DAY");
        return "AUTO";
    }

    private void updateTopStatus() {
        String clock = clockFmt.format(new Date());
        if (canSensors.isDemoMode()) {
            tvTopStatus.setText(String.format(Locale.US, "[DEMO] %s", clock));
            tvTopStatus.setTextColor(Color.rgb(232, 126, 58));
        } else {
            int act = canSensors.getActiveRealCount();
            tvTopStatus.setText(String.format(Locale.US, "CAN:%02d/42 %s", act, clock));
            tvTopStatus.setTextColor(effectiveNight ? Color.rgb(146, 198, 232) : Color.rgb(28, 44, 62));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        I18n.sync(this);
        refreshLanguageAll();
        registerAllCanSensors();
        registerIviLocation();
        pollVehicleRestrictionState();
        if (!restrictionReceiverRegistered) {
            try {
                registerReceiver(restrictionReceiver,
                        new IntentFilter("com.ygomi.ivi.intent.action.UPDATE_RUNNING_RESTRICTION"));
                restrictionReceiverRegistered = true;
            } catch (Exception ignored) {}
        }
        uiHandler.removeCallbacks(tickRunnable);
        uiHandler.post(tickRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        uiHandler.removeCallbacks(tickRunnable);
        if (restrictionReceiverRegistered) {
            try { unregisterReceiver(restrictionReceiver); } catch (Exception ignored) {}
            restrictionReceiverRegistered = false;
        }
        if (sensorManager != null) {
            try { sensorManager.unregisterListener(this); } catch (Exception ignored) {}
        }
        if (locationManager != null) {
            try { locationManager.removeUpdates(this); } catch (Exception ignored) {}
        }
    }

    private void pollVehicleRestrictionState() {
        if (activityManager == null || getRestrictionMethod == null) return;
        try {
            Object res = getRestrictionMethod.invoke(activityManager);
            if (res instanceof Integer) {
                canSensors.vehicleRestrictionState = ((Integer) res).intValue();
            }
        } catch (Exception ignored) {}
    }

    private void registerAllCanSensors() {
        if (sensorManager == null) return;
        for (int type = CanSensors.TYPE_MIN; type <= CanSensors.TYPE_MAX; type++) {
            try {
                Sensor s = sensorManager.getDefaultSensor(type);
                if (s != null) {
                    int delayUs = (type == CanSensors.TYPE_ENGINE_RPM
                            || type == CanSensors.TYPE_VEHICLE_SPEED
                            || type == CanSensors.TYPE_STEERING_ANGLE
                            || type == CanSensors.TYPE_TRANSVERSAL_ACCELERATION
                            || type == CanSensors.TYPE_LONGITUDINAL_ACCELERATION)
                            ? 100000 : 500000;
                    boolean ok = sensorManager.registerListener(this, s, delayUs);
                    canSensors.markRegistered(type, ok);
                } else {
                    canSensors.markRegistered(type, false);
                }
            } catch (Exception e) {
                canSensors.markRegistered(type, false);
            }
        }
    }

    private void registerIviLocation() {
        if (locationManager == null) return;
        try {
            List<String> providers = locationManager.getAllProviders();
            canSensors.gpsAllProviders = (providers != null) ? providers.toString() : "[]";

            String chosen = null;
            if (providers != null && providers.contains("ivi")) {
                chosen = "ivi";
            } else if (providers != null && providers.contains(LocationManager.GPS_PROVIDER)) {
                chosen = LocationManager.GPS_PROVIDER;
            }
            if (chosen != null) {
                canSensors.gpsProviderUsed = chosen;
                locationManager.requestLocationUpdates(chosen, 1000L, 0f, this);
                Location last = locationManager.getLastKnownLocation(chosen);
                if (last != null) {
                    onLocationChanged(last);
                }
            } else {
                canSensors.gpsProviderUsed = "no disponible";
            }
        } catch (Exception e) {
            canSensors.gpsProviderUsed = "err: " + e.getMessage();
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.sensor == null || event.values == null || event.values.length == 0) {
            return;
        }
        canSensors.onCanEvent(event.sensor.getType(), event.values[0]);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    @Override
    public void onLocationChanged(Location loc) {
        if (loc == null) return;
        canSensors.hasGps = true;
        canSensors.gpsLat = loc.getLatitude();
        canSensors.gpsLon = loc.getLongitude();
        canSensors.gpsBearing = loc.getBearing();
        canSensors.gpsSpeedKmh = loc.hasSpeed() ? (loc.getSpeed() * 3.6f) : 0f;
    }

    @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
    @Override public void onProviderEnabled(String provider) {}
    @Override public void onProviderDisabled(String provider) {}

    @Override
    public void onOpenTerm() {
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.setComponent(new ComponentName("com.android.term", "com.android.term.Term"));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, I18n.t("No se pudo abrir Term.apk: ", "Could not open Term.apk: ") + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onToggleDemo() {
        boolean next = !canSensors.isDemoMode();
        canSensors.setDemoMode(next);
        techView.updateButtonLabels(next, getThemeLabel());
        updateTopStatus();
        if (currentTab == TAB_TECH) {
            techView.refreshData(canSensors);
        }
    }

    @Override
    public void onCycleTheme() {
        themeMode = (themeMode + 1) % 3;
        techView.updateButtonLabels(canSensors.isDemoMode(), getThemeLabel());
        if (themeMode == THEME_NIGHT) effectiveNight = true;
        else if (themeMode == THEME_DAY) effectiveNight = false;
        applyThemeToAll();
    }
}
