package com.pathfinder.dashboardr52;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.UiModeManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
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
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Dashboard R52 v2.3 — Multi-Skin Cluster ("Timeless Japanese Futurism" + PF 2026 + NISMO GT + 80s VFD).
 * Compatible 100 % con Android 2.3.7 (API 10) en Nissan Pathfinder 2017 (800x480).
 *
 * Vistas:
 *  1) TABLERO (5 skins seleccionables con persistencia):
 *     - Clásica  : Tacómetro analógico (izq), velocímetro (0..260 km/h, der) y 2 relojes de temp.
 *     - Enhanced : Arcos laterales futuristas + silueta central Pathfinder R52 y micro-TPMS.
 *     - PF 2026  : Diales elípticos 3D inclinados estilo Pathfinder 2026 + ADAS / SUV trasera.
 *     - NISMO GT : MFD competición con shift lights, marcha central y diana Fuerza G.
 *     - 80s VFD  : Tablero digital fluorescente estilo Nissan 300ZX Z31 (7-segmentos).
 *  2) TPMS      : Vista superior SUV con giro de ruedas, 4 módulos TPMS y Fuerza G.
 *  3) RAW DATA  : Matriz viva de 42 señales CAN, Factory Specs y Acerca de / About.
 */
public class MainActivity extends Activity implements SensorEventListener, LocationListener, TechInfoView.ActionsListener {

    private static final int TAB_CLUSTER  = 0;
    private static final int TAB_TPMS     = 1;
    private static final int TAB_RAW_DATA = 2;

    private static final String PREFS_NAME = "openit5_dash_prefs";
    private static final String KEY_CLUSTER_SKIN = "cluster_skin";
    private static final int DEFAULT_SKIN_INDEX = 2; // PF 2026

    private static final int THEME_AUTO  = 0;
    private static final int THEME_NIGHT = 1;
    private static final int THEME_DAY   = 2;

    private final CanSensors canSensors = new CanSensors();
    private SensorManager sensorManager;
    private LocationManager locationManager;
    private ActivityManager activityManager;
    private Method getRestrictionMethod;
    private Object displayManagerObj;
    private Object displayListenerProxy;
    private Method addDisplayListenerMethod;
    private Method removeDisplayListenerMethod;
    private boolean restrictionReceiverRegistered = false;
    private int rpmResubscribeAttempts = 0;

    // Estado para derivar velocidad GPS (IVILocationProvider no reporta speed)
    private final float[] gpsDistBuf = new float[1];
    private boolean gpsHasPrevFix = false;
    private double gpsPrevLat = 0.0;
    private double gpsPrevLon = 0.0;
    private long gpsPrevFixMs = 0L;
    private long gpsLastMoveMs = 0L;

    private final BroadcastReceiver restrictionReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent != null && intent.hasExtra("restrictionState")) {
                canSensors.vehicleRestrictionState = intent.getIntExtra("restrictionState", -1);
                canSensors.restrictionEvents++;
            }
        }
    };

    private LinearLayout topBar;
    private View topHorizonLine;
    private final TextView[] tabLabels = new TextView[3];
    private final View[] tabUnderlines = new View[3];
    private Button btnSkinPicker;
    private LinearLayout skinPickerBar;
    private View skinPickerRule;
    private LinearLayout skinPickerContainer;
    private Button[] skinPickerBtns;
    private TextView tvTopStatus;
    private FrameLayout contentContainer;

    private ClusterSkin[] clusterSkins;
    private EagleTpmsView tpmsView;
    private TechInfoView rawDataView;

    private int currentTab = TAB_CLUSTER;
    private int currentSkinIndex = DEFAULT_SKIN_INDEX;
    private boolean skinPickerOpen = false;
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
            canSensors.stepRpmEstimator(0.05f);

            boolean wantNight;
            if (themeMode == THEME_NIGHT) {
                wantNight = true;
            } else if (themeMode == THEME_DAY) {
                wantNight = false;
            } else {
                if (canSensors.hasHeadlightsSignal()) {
                    wantNight = canSensors.isHeadlightsOn();
                } else {
                    wantNight = true;
                }
            }
            if (wantNight != effectiveNight) {
                effectiveNight = wantNight;
                applyThemeToAll();
            }

            if (currentTab == TAB_CLUSTER) {
                clusterSkins[currentSkinIndex].updateFromSensors(canSensors);
            } else if (currentTab == TAB_TPMS) {
                tpmsView.updateFromSensors(canSensors);
            } else if (currentTab == TAB_RAW_DATA && (frameCounter % 10 == 0)) {
                rawDataView.refreshData(canSensors);
            }

            if (frameCounter % 10 == 0) {
                if (canSensors.hasGps
                        && canSensors.gpsSpeedDerived
                        && canSensors.gpsSpeedKmh > 0f
                        && gpsLastMoveMs > 0L
                        && (SystemClock.elapsedRealtime() - gpsLastMoveMs) > 4000L) {
                    canSensors.gpsSpeedKmh = 0f;
                    gpsHasPrevFix = false;
                }
                pollVehicleRestrictionState();
                updateTopStatus();
            }

            // Watchdog de RPM: si otros sensores CAN fluyen pero RPM(13) quedó sin eventos, re-suscribe
            if (frameCounter % 50 == 0
                    && rpmResubscribeAttempts < 3
                    && !canSensors.isDemoMode()
                    && canSensors.getActiveRealCount() > 0
                    && canSensors.getEventCount(CanSensors.TYPE_ENGINE_RPM) == 0) {
                rpmResubscribeAttempts++;
                resubscribeRpmSensor();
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
        syncUiNightMode(getResources() != null ? getResources().getConfiguration() : null);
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

        String[] tabNames = new String[] { "TABLERO", "TPMS", "RAW DATA" };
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

        // Botón compacto selector de skin (click abre barra; long-click cambia rápido)
        btnSkinPicker = new Button(this);
        btnSkinPicker.setText("PF 2026 v");
        btnSkinPicker.setTextSize(10.5f);
        btnSkinPicker.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        btnSkinPicker.setSingleLine(true);
        btnSkinPicker.setPadding(6, 0, 6, 0);
        btnSkinPicker.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                skinPickerOpen = !skinPickerOpen;
                updateSkinPickerVisibility();
                styleTopBar();
            }
        });
        btnSkinPicker.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                selectSkin((currentSkinIndex + 1) % clusterSkins.length);
                return true;
            }
        });
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(126, 32);
        stLp.setMargins(6, 0, 6, 2);
        topBar.addView(btnSkinPicker, stLp);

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
        clusterSkins = new ClusterSkin[] {
            new AnalogClusterView(this),
            new EnhancedClusterView(this),
            new Pathfinder2026ClusterView(this),
            new NismoClusterView(this),
            new RetroDigitalClusterView(this)
        };
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        int savedSkin = prefs.getInt(KEY_CLUSTER_SKIN, DEFAULT_SKIN_INDEX);
        if (savedSkin < 0 || savedSkin >= clusterSkins.length) {
            savedSkin = DEFAULT_SKIN_INDEX;
        }
        currentSkinIndex = savedSkin;

        tpmsView    = new EagleTpmsView(this);
        rawDataView = new TechInfoView(this, this);

        FrameLayout.LayoutParams fill = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.FILL_PARENT,
                FrameLayout.LayoutParams.FILL_PARENT);
        for (int i = 0; i < clusterSkins.length; i++) {
            contentContainer.addView(clusterSkins[i].getView(), fill);
        }
        contentContainer.addView(tpmsView, fill);
        contentContainer.addView(rawDataView, fill);

        // Barra desplegable superior de selección de skin (encima de los clusters)
        skinPickerContainer = new LinearLayout(this);
        skinPickerContainer.setOrientation(LinearLayout.VERTICAL);

        skinPickerBar = new LinearLayout(this);
        skinPickerBar.setOrientation(LinearLayout.HORIZONTAL);
        skinPickerBar.setPadding(6, 5, 6, 5);
        skinPickerBar.setGravity(Gravity.CENTER_VERTICAL);

        skinPickerBtns = new Button[clusterSkins.length];
        for (int i = 0; i < clusterSkins.length; i++) {
            final int sIdx = i;
            Button sb = new Button(this);
            sb.setText(clusterSkins[i].getButtonLabel());
            sb.setTextSize(11f);
            sb.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            sb.setSingleLine(true);
            sb.setPadding(4, 0, 4, 0);
            sb.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectSkin(sIdx);
                }
            });
            LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.FILL_PARENT, 1.0f);
            bLp.setMargins(3, 0, 3, 0);
            skinPickerBar.addView(sb, bLp);
            skinPickerBtns[i] = sb;
        }
        skinPickerContainer.addView(skinPickerBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, 46));

        skinPickerRule = new View(this);
        skinPickerContainer.addView(skinPickerRule, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, 1));

        FrameLayout.LayoutParams pickerLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.FILL_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP);
        skinPickerContainer.setVisibility(View.GONE);
        contentContainer.addView(skinPickerContainer, pickerLp);

        root.addView(contentContainer, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, 0, 1.0f));

        setContentView(root);
        applyThemeToAll();
        rawDataView.updateButtonLabels(canSensors.isDemoMode(), getThemeLabel());
    }

    private void selectTab(int tab) {
        currentTab = tab;
        if (currentTab != TAB_CLUSTER) {
            skinPickerOpen = false;
        }
        updateVisibleViews();
        styleTopBar();
    }

    private void selectSkin(int idx) {
        if (idx < 0 || idx >= clusterSkins.length) return;
        currentSkinIndex = idx;
        skinPickerOpen = false;
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putInt(KEY_CLUSTER_SKIN, idx)
                .commit();
        updateVisibleViews();
        styleTopBar();
    }

    private void updateSkinPickerVisibility() {
        skinPickerContainer.setVisibility(
                (currentTab == TAB_CLUSTER && skinPickerOpen) ? View.VISIBLE : View.GONE);
    }

    private void updateVisibleViews() {
        for (int i = 0; i < clusterSkins.length; i++) {
            boolean show = (currentTab == TAB_CLUSTER && i == currentSkinIndex);
            clusterSkins[i].getView().setVisibility(show ? View.VISIBLE : View.GONE);
        }
        tpmsView.setVisibility(currentTab == TAB_TPMS ? View.VISIBLE : View.GONE);
        rawDataView.setVisibility(currentTab == TAB_RAW_DATA ? View.VISIBLE : View.GONE);
        btnSkinPicker.setVisibility(currentTab == TAB_CLUSTER ? View.VISIBLE : View.INVISIBLE);
        updateSkinPickerVisibility();

        if (currentTab == TAB_RAW_DATA) {
            rawDataView.refreshData(canSensors);
        } else if (currentTab == TAB_TPMS) {
            tpmsView.updateFromSensors(canSensors);
        } else {
            clusterSkins[currentSkinIndex].updateFromSensors(canSensors);
        }
    }

    private void styleTopBar() {
        int copper = effectiveNight ? Color.rgb(232, 126, 58) : Color.rgb(198, 92, 30);
        int cyan   = effectiveNight ? Color.rgb(56, 212, 255) : Color.rgb(0, 134, 178);
        int crimson = Color.rgb(228, 30, 40);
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

        btnSkinPicker.setText(clusterSkins[currentSkinIndex].getButtonLabel() + (skinPickerOpen ? " ^" : " v"));
        btnSkinPicker.setTextColor(skinPickerOpen ? Color.WHITE : cyan);
        btnSkinPicker.setBackgroundColor(skinPickerOpen
                ? crimson
                : (effectiveNight ? Color.rgb(16, 26, 38) : Color.rgb(212, 224, 238)));

        skinPickerBar.setBackgroundColor(effectiveNight ? Color.rgb(10, 14, 20) : Color.rgb(220, 228, 238));
        skinPickerRule.setBackgroundColor(effectiveNight ? Color.argb(160, 228, 30, 40) : Color.argb(160, 198, 92, 30));
        for (int i = 0; i < skinPickerBtns.length; i++) {
            boolean active = (i == currentSkinIndex);
            skinPickerBtns[i].setText(clusterSkins[i].getButtonLabel());
            skinPickerBtns[i].setTextColor(active ? Color.WHITE : (effectiveNight ? Color.rgb(212, 226, 240) : Color.rgb(28, 40, 56)));
            skinPickerBtns[i].setBackgroundColor(active
                    ? (i == 2 ? crimson : copper)
                    : (effectiveNight ? Color.rgb(20, 28, 40) : Color.rgb(200, 212, 226)));
        }
    }

    private void applyThemeToAll() {
        topBar.setBackgroundColor(effectiveNight ? Color.rgb(7, 10, 16) : Color.rgb(226, 232, 240));
        topHorizonLine.setBackgroundColor(effectiveNight
                ? Color.argb(120, 56, 162, 206) : Color.argb(130, 120, 152, 180));
        tvTopStatus.setTextColor(effectiveNight ? Color.rgb(146, 198, 232) : Color.rgb(28, 44, 62));
        styleTopBar();
        for (int i = 0; i < clusterSkins.length; i++) {
            clusterSkins[i].setNightMode(effectiveNight);
        }
        tpmsView.setNightMode(effectiveNight);
        rawDataView.setNightMode(effectiveNight);
    }

    private void refreshLanguageAll() {
        tabLabels[0].setText(I18n.t("TABLERO", "CLUSTER"));
        tabLabels[1].setText("TPMS");
        tabLabels[2].setText("RAW DATA");
        for (int i = 0; i < clusterSkins.length; i++) {
            clusterSkins[i].refreshLanguage();
        }
        styleTopBar();
        rawDataView.refreshLanguage();
        rawDataView.updateButtonLabels(canSensors.isDemoMode(), getThemeLabel());
        tpmsView.invalidate();
        if (currentTab == TAB_RAW_DATA) {
            rawDataView.refreshData(canSensors);
        }
    }

    private void syncUiNightMode(Configuration cfg) {
        if (cfg == null) return;
        int mode = cfg.uiMode & Configuration.UI_MODE_NIGHT_MASK;
        if (mode == Configuration.UI_MODE_NIGHT_YES) {
            canSensors.uiNightMode = 2;
        } else if (mode == Configuration.UI_MODE_NIGHT_NO) {
            canSensors.uiNightMode = 1;
        } else {
            canSensors.uiNightMode = 0;
        }
        if (canSensors.uiNightMode == 0) {
            try {
                UiModeManager um = (UiModeManager) getSystemService(Context.UI_MODE_SERVICE);
                if (um != null) {
                    int nm = um.getNightMode();
                    if (nm == UiModeManager.MODE_NIGHT_YES) canSensors.uiNightMode = 2;
                    else if (nm == UiModeManager.MODE_NIGHT_NO) canSensors.uiNightMode = 1;
                }
            } catch (Throwable ignored) {}
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        syncUiNightMode(newConfig);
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
        syncUiNightMode(getResources() != null ? getResources().getConfiguration() : null);
        refreshLanguageAll();
        rpmResubscribeAttempts = 0;
        registerAllCanSensors();
        registerIviLocation();
        registerVirtualDisplayListener();
        pollVehicleRestrictionState();
        if (!restrictionReceiverRegistered) {
            try {
                // Acción real emitida por ActivityManagerService.java:337 en IT Gen 5
                registerReceiver(restrictionReceiver,
                        new IntentFilter("android.intent.action.Restriction"));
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
        unregisterVirtualDisplayListener();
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

    private void registerVirtualDisplayListener() {
        if (displayListenerProxy != null) return;
        try {
            Class<?> mgrCls = Class.forName("com.ygomi.ivi.VirtualDisplayManager");
            Class<?> lstCls = Class.forName("com.ygomi.ivi.VirtualDisplayListener");
            displayManagerObj = mgrCls.getConstructor().newInstance();
            addDisplayListenerMethod = mgrCls.getMethod("addListener", lstCls);
            removeDisplayListenerMethod = mgrCls.getMethod("removeListener", lstCls);
            displayListenerProxy = Proxy.newProxyInstance(
                    lstCls.getClassLoader(),
                    new Class<?>[] { lstCls },
                    new InvocationHandler() {
                        @Override
                        public Object invoke(Object proxy, Method method, Object[] args) {
                            String mName = method != null ? method.getName() : "";
                            if ("onIndicateDisplayMode".equals(mName) && args != null && args.length > 0 && args[0] instanceof Integer) {
                                int state = ((Integer) args[0]).intValue();
                                if (state == 1 || state == 2) {
                                    canSensors.iviDisplayMode = state;
                                }
                                canSensors.iviDisplayModeEvents++;
                            } else if ("onNotifyVehicleRestrictionState".equals(mName) && args != null && args.length > 0 && args[0] instanceof Integer) {
                                canSensors.vehicleRestrictionState = ((Integer) args[0]).intValue();
                                canSensors.restrictionEvents++;
                            }
                            return null;
                        }
                    });
            addDisplayListenerMethod.invoke(displayManagerObj, displayListenerProxy);
            canSensors.displayListenerActive = true;
        } catch (Throwable ignored) {
            canSensors.displayListenerActive = false;
            displayListenerProxy = null;
        }
    }

    private void unregisterVirtualDisplayListener() {
        if (displayManagerObj != null && displayListenerProxy != null && removeDisplayListenerMethod != null) {
            try {
                removeDisplayListenerMethod.invoke(displayManagerObj, displayListenerProxy);
            } catch (Throwable ignored) {}
        }
        displayListenerProxy = null;
        canSensors.displayListenerActive = false;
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

    private static boolean isFastSensor(int type) {
        return type == CanSensors.TYPE_EFFECTIVE_TORQUE
                || type == CanSensors.TYPE_ENGINE_RPM
                || type == CanSensors.TYPE_VEHICLE_SPEED
                || type == CanSensors.TYPE_TRANSVERSAL_ACCELERATION
                || type == CanSensors.TYPE_LONGITUDINAL_ACCELERATION
                || type == CanSensors.TYPE_GEAR_POSITION
                || type == CanSensors.TYPE_ACCELERATOR_PEDAL_POSITION
                || type == CanSensors.TYPE_BRAKE_PEDAL_POSITION
                || type == CanSensors.TYPE_STEERING_ANGLE
                || type == CanSensors.TYPE_ENGINE_POWER;
    }

    private void registerAllCanSensors() {
        if (sensorManager == null) return;

        // Limpiar suscripciones previas antes de re-registrar (evita pérdida de RPM en relanzamientos del HAL Ygomi)
        try {
            sensorManager.unregisterListener(this);
        } catch (Exception ignored) {}

        boolean[] seen = new boolean[CanSensors.COUNT];
        try {
            List<Sensor> all = sensorManager.getSensorList(Sensor.TYPE_ALL);
            if (all != null) {
                for (int i = 0; i < all.size(); i++) {
                    Sensor s = all.get(i);
                    if (s == null) continue;
                    int type = s.getType();
                    if (type < CanSensors.TYPE_MIN || type > CanSensors.TYPE_MAX) continue;
                    int idx = CanSensors.idx(type);
                    if (seen[idx]) continue;
                    seen[idx] = true;
                    int rate = isFastSensor(type)
                            ? SensorManager.SENSOR_DELAY_GAME
                            : SensorManager.SENSOR_DELAY_NORMAL;
                    try {
                        boolean ok = sensorManager.registerListener(this, s, rate);
                        canSensors.markRegistered(type, ok);
                    } catch (Exception e) {
                        canSensors.markRegistered(type, false);
                    }
                }
            }
        } catch (Exception ignored) {}

        // Respaldo con getDefaultSensor para cualquier tipo 12..53 no listado por getSensorList
        for (int type = CanSensors.TYPE_MIN; type <= CanSensors.TYPE_MAX; type++) {
            int idx = CanSensors.idx(type);
            if (seen[idx]) continue;
            try {
                Sensor s = sensorManager.getDefaultSensor(type);
                if (s != null) {
                    int rate = isFastSensor(type)
                            ? SensorManager.SENSOR_DELAY_GAME
                            : SensorManager.SENSOR_DELAY_NORMAL;
                    boolean ok = sensorManager.registerListener(this, s, rate);
                    canSensors.markRegistered(type, ok);
                } else {
                    canSensors.markRegistered(type, false);
                }
            } catch (Exception e) {
                canSensors.markRegistered(type, false);
            }
        }
    }

    private void resubscribeRpmSensor() {
        if (sensorManager == null) return;
        try {
            Sensor rpm = sensorManager.getDefaultSensor(CanSensors.TYPE_ENGINE_RPM);
            if (rpm != null) {
                try { sensorManager.unregisterListener(this, rpm); } catch (Exception ignored) {}
                boolean ok = sensorManager.registerListener(this, rpm, SensorManager.SENSOR_DELAY_GAME);
                canSensors.markRegistered(CanSensors.TYPE_ENGINE_RPM, ok);
            }
        } catch (Exception ignored) {}
    }

    private void registerIviLocation() {
        if (locationManager == null) return;
        gpsHasPrevFix = false;
        gpsPrevFixMs = 0L;
        gpsLastMoveMs = 0L;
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
                locationManager.requestLocationUpdates(chosen, 500L, 0f, this);
                Location last = locationManager.getLastKnownLocation(chosen);
                if (last != null) {
                    applyLocation(last, true);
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
        applyLocation(loc, false);
    }

    private void applyLocation(Location loc, boolean isLastKnown) {
        if (loc == null) return;
        double lat = loc.getLatitude();
        double lon = loc.getLongitude();
        boolean validCoords = Math.abs(lat) > 0.0001 || Math.abs(lon) > 0.0001;

        canSensors.hasGps = true;
        canSensors.gpsLat = lat;
        canSensors.gpsLon = lon;
        canSensors.gpsBearing = loc.getBearing();
        if (!isLastKnown) {
            canSensors.gpsFixCount++;
        }

        long nowMs = SystemClock.elapsedRealtime();
        if (loc.hasSpeed() && loc.getSpeed() >= 0f) {
            canSensors.gpsSpeedKmh = loc.getSpeed() * 3.6f;
            canSensors.gpsSpeedDerived = false;
            gpsLastMoveMs = nowMs;
        } else if (!isLastKnown && validCoords) {
            canSensors.gpsSpeedDerived = true;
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
                        canSensors.gpsSpeedKmh = 0f;
                        gpsPrevLat = lat;
                        gpsPrevLon = lon;
                        gpsPrevFixMs = nowMs;
                    }
                    // Si aún no pasan 2.5s, conservamos gpsPrevFixMs para evitar que polls
                    // duplicados de navi_ps (1 Hz) dividan dtMs a la mitad y dupliquen la velocidad.
                } else {
                    if (dtMs >= 300L && dtMs <= 5000L) {
                        float rawKmh = (distM / (dtMs / 1000.0f)) * 3.6f;
                        if (rawKmh <= 280.0f) {
                            if (rawKmh < 1.5f) {
                                canSensors.gpsSpeedKmh = 0f;
                            } else if (canSensors.gpsSpeedKmh < 1.0f) {
                                canSensors.gpsSpeedKmh = rawKmh;
                            } else {
                                canSensors.gpsSpeedKmh = canSensors.gpsSpeedKmh * 0.45f + rawKmh * 0.55f;
                            }
                        }
                    }
                    gpsPrevLat = lat;
                    gpsPrevLon = lon;
                    gpsPrevFixMs = nowMs;
                    gpsLastMoveMs = nowMs;
                }
            }
        }
    }

    @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
    @Override public void onProviderEnabled(String provider) {}
    @Override public void onProviderDisabled(String provider) {}

    @Override
    public void onToggleDemo() {
        boolean next = !canSensors.isDemoMode();
        canSensors.setDemoMode(next);
        rawDataView.updateButtonLabels(next, getThemeLabel());
        updateTopStatus();
        if (currentTab == TAB_RAW_DATA) {
            rawDataView.refreshData(canSensors);
        }
    }

    @Override
    public void onCycleTheme() {
        themeMode = (themeMode + 1) % 3;
        rawDataView.updateButtonLabels(canSensors.isDemoMode(), getThemeLabel());
        if (themeMode == THEME_NIGHT) effectiveNight = true;
        else if (themeMode == THEME_DAY) effectiveNight = false;
        applyThemeToAll();
    }
}
