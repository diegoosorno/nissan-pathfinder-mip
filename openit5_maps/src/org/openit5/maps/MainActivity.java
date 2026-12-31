package org.openit5.maps;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * OpenIT5 Maps v1.0 — Offline moving-map navigator for Nissan & Infiniti IT Gen 5 (API 10).
 * Reads .mbtiles, offline POIs, and .gpx tracks directly from FAT32 USB with zero map data
 * copied into /data.
 */
public final class MainActivity extends Activity implements
        SensorEventListener,
        LocationListener,
        MapCanvasView.MapInteractionListener {

    // Palette: Timeless Japanese Futurism
    private static final int COL_CYAN       = Color.rgb(56, 212, 255);
    private static final int COL_COPPER     = Color.rgb(232, 126, 58);
    private static final int COL_GREEN      = Color.rgb(52, 214, 142);
    private static final int COL_RED        = Color.rgb(236, 66, 58);
    private static final int COL_AMBER      = Color.rgb(255, 198, 66);

    private static final int DRAWER_SEARCH  = 0;
    private static final int DRAWER_FAV     = 1;
    private static final int DRAWER_GPX     = 2;
    private static final int DRAWER_MAPS    = 3;

    // Preference keys
    private static final String KEY_THEME        = "theme_mode";
    private static final String KEY_NIGHT_FILTER = "night_filter_mode";
    private static final String KEY_AUTO_ZOOM    = "auto_zoom";
    private static final String KEY_USE_MILES    = "use_miles";
    private static final String KEY_HEADING_UP   = "heading_up";
    private static final String KEY_LAST_MAP     = "last_map_path";
    private static final String KEY_LAST_LAT     = "last_lat";
    private static final String KEY_LAST_LON     = "last_lon";
    private static final String KEY_LAST_ZOOM    = "last_zoom";

    private static final String[] SEARCH_CAT_IDS = new String[] {
        PoiDatabase.CAT_ALL,
        PoiDatabase.CAT_CITY,
        PoiDatabase.CAT_FUEL,
        PoiDatabase.CAT_FOOD,
        PoiDatabase.CAT_PARKING,
        PoiDatabase.CAT_MEDICAL
    };

    private final Handler uiHandler = new Handler();
    private final VehicleState vehicleState = new VehicleState();
    private final GpxManager.TrackRecorder recorder = new GpxManager.TrackRecorder();
    private final SimpleDateFormat clockFmt = new SimpleDateFormat("HH:mm", Locale.US);

    private SharedPreferences prefs;
    private SensorManager sensorManager;
    private LocationManager locationManager;
    private WaypointStore waypointStore;

    // State
    private int themeMode = VehicleState.THEME_AUTO;
    private boolean effectiveNight = true;
    private boolean autoZoom = false;
    private boolean useMiles = false;
    private int currentDrawerTab = DRAWER_SEARCH;
    private boolean drawerOpen = false;
    private String searchCategory = PoiDatabase.CAT_ALL;

    private UsbMapScanner.ScanResult lastScan = new UsbMapScanner.ScanResult();
    private MbtilesReader activeMap = null;
    private final List<GpxManager.GpxTrack> gpxTracks = new ArrayList<GpxManager.GpxTrack>();
    private boolean scanningUsb = false;
    private int tickCounter = 0;

    // Active target & dropped pin
    private boolean hasTarget = false;
    private double targetLat = 0.0;
    private double targetLon = 0.0;
    private String targetName = "";

    private boolean hasPin = false;
    private double pinLat = 0.0;
    private double pinLon = 0.0;
    private String pinName = "";

    // Views
    private MapCanvasView mapView;
    private LinearLayout hudTopLeft;
    private TextView tvSpeed;
    private TextView tvSpeedUnit;
    private TextView tvGear;
    private TextView tvHudSub;

    private LinearLayout centerPill;
    private GuidanceArrowView arrowView;
    private TextView tvCenterTitle;
    private TextView tvCenterSub;
    private Button btnCenterAction;

    private LinearLayout hudTopRight;
    private Button btnCompass;
    private Button btnTheme;
    private Button btnMenu;

    private LinearLayout rightControls;
    private Button btnZoomIn;
    private TextView tvZoomBadge;
    private Button btnZoomOut;
    private Button btnRecenter;
    private Button btnQuickFav;

    private LinearLayout bottomLeftStrip;
    private View dotUsbMap;
    private TextView tvBottomStatus;

    private LinearLayout pinBar;
    private TextView tvPinTitle;
    private TextView tvPinSub;
    private Button btnPinGuide;
    private Button btnPinFav;
    private Button btnPinClose;

    private LinearLayout drawerRoot;
    private final TextView[] drawerTabLabels = new TextView[4];
    private final View[] drawerTabLines = new View[4];
    private Button btnDrawerClose;
    private final View[] drawerPages = new View[4];

    // Search tab views
    private EditText etSearch;
    private Button btnSearchGo;
    private Button btnSearchClear;
    private final Button[] catButtons = new Button[SEARCH_CAT_IDS.length];
    private LinearLayout searchResultsBox;

    // Favorites tab views
    private Button btnFavAddHere;
    private Button btnFavExport;
    private LinearLayout favListBox;

    // GPX tab views
    private Button btnGpxRec;
    private Button btnGpxRescan;
    private TextView tvGpxRecInfo;
    private LinearLayout gpxListBox;

    // Maps tab views
    private Button btnMapsRescan;
    private LinearLayout mapsListBox;
    private Button btnSetNightFilter;
    private Button btnSetAutoZoom;
    private Button btnSetUnits;
    private Button btnSetDemo;
    private TextView tvDiag;

    private boolean mediaReceiverRegistered = false;
    private final BroadcastReceiver mediaReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            rescanUsbAsync(true);
        }
    };

    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            onTick();
            uiHandler.postDelayed(this, 200L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);

        I18n.sync(this);
        prefs = getSharedPreferences(WaypointStore.PREFS_NAME, Context.MODE_PRIVATE);
        waypointStore = new WaypointStore(this);
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);

        loadPrefs();
        syncUiNightMode(getResources() != null ? getResources().getConfiguration() : null);
        effectiveNight = vehicleState.isNightEffective(themeMode);

        buildUi();
        applyTheme();
        refreshLanguage();
        updateAllHud();

        mapView.setVehicleState(vehicleState);
        mapView.setWaypoints(waypointStore.getAll());
        mapView.setGpxTracks(gpxTracks);
        mapView.setRecorder(recorder);

        // Restore last camera position
        double lat = Double.longBitsToDouble(prefs.getLong(KEY_LAST_LAT, Double.doubleToLongBits(VehicleState.DEFAULT_LAT)));
        double lon = Double.longBitsToDouble(prefs.getLong(KEY_LAST_LON, Double.doubleToLongBits(VehicleState.DEFAULT_LON)));
        double z = Double.longBitsToDouble(prefs.getLong(KEY_LAST_ZOOM, Double.doubleToLongBits(13.0)));
        mapView.centerOn(lat, lon, z);

        // Scan FAT32 USB for .mbtiles, .pois.db, and .gpx on startup
        rescanUsbAsync(true);
    }

    private void loadPrefs() {
        themeMode = prefs.getInt(KEY_THEME, VehicleState.THEME_AUTO);
        autoZoom = prefs.getBoolean(KEY_AUTO_ZOOM, false);
        useMiles = prefs.getBoolean(KEY_USE_MILES, false);
    }

    private void savePrefs() {
        SharedPreferences.Editor ed = prefs.edit();
        ed.putInt(KEY_THEME, themeMode);
        ed.putInt(KEY_NIGHT_FILTER, mapView != null ? mapView.getNightFilterMode() : MapCanvasView.NIGHT_FILTER_AUTO);
        ed.putBoolean(KEY_AUTO_ZOOM, autoZoom);
        ed.putBoolean(KEY_USE_MILES, useMiles);
        ed.putBoolean(KEY_HEADING_UP, mapView != null && mapView.isHeadingUp());
        if (activeMap != null) {
            ed.putString(KEY_LAST_MAP, activeMap.getPath());
        }
        if (mapView != null) {
            ed.putLong(KEY_LAST_LAT, Double.doubleToRawLongBits(mapView.getCenterLat()));
            ed.putLong(KEY_LAST_LON, Double.doubleToRawLongBits(mapView.getCenterLon()));
            ed.putLong(KEY_LAST_ZOOM, Double.doubleToRawLongBits(mapView.getZoom()));
        }
        ed.commit();
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);

        // 1. Full-screen 800x480 moving-map Canvas
        mapView = new MapCanvasView(this, uiHandler, this);
        mapView.setNightFilterMode(prefs.getInt(KEY_NIGHT_FILTER, MapCanvasView.NIGHT_FILTER_AUTO));
        mapView.setUseMiles(useMiles);
        mapView.setHeadingUp(prefs.getBoolean(KEY_HEADING_UP, false));
        root.addView(mapView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.FILL_PARENT, FrameLayout.LayoutParams.FILL_PARENT));

        // 2. Top-Left HUD Card (Speed, Gear, GPS/DTE)
        hudTopLeft = new LinearLayout(this);
        hudTopLeft.setOrientation(LinearLayout.VERTICAL);
        hudTopLeft.setPadding(12, 6, 12, 6);

        LinearLayout speedRow = new LinearLayout(this);
        speedRow.setOrientation(LinearLayout.HORIZONTAL);
        speedRow.setGravity(Gravity.BOTTOM);

        tvSpeed = new TextView(this);
        tvSpeed.setText("0");
        tvSpeed.setTextSize(30f);
        tvSpeed.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        tvSpeed.setIncludeFontPadding(false);
        speedRow.addView(tvSpeed, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout unitGearCol = new LinearLayout(this);
        unitGearCol.setOrientation(LinearLayout.VERTICAL);
        unitGearCol.setPadding(6, 0, 0, 2);

        tvGear = new TextView(this);
        tvGear.setText("--");
        tvGear.setTextSize(12f);
        tvGear.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        tvGear.setGravity(Gravity.CENTER);
        tvGear.setPadding(5, 1, 5, 1);
        unitGearCol.addView(tvGear, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        tvSpeedUnit = new TextView(this);
        tvSpeedUnit.setText("km/h");
        tvSpeedUnit.setTextSize(10.5f);
        tvSpeedUnit.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        tvSpeedUnit.setPadding(0, 2, 0, 0);
        unitGearCol.addView(tvSpeedUnit, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        speedRow.addView(unitGearCol, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        hudTopLeft.addView(speedRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        tvHudSub = new TextView(this);
        tvHudSub.setTextSize(10f);
        tvHudSub.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        tvHudSub.setSingleLine(true);
        tvHudSub.setPadding(0, 2, 0, 0);
        hudTopLeft.addView(tvHudSub, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        FrameLayout.LayoutParams tlLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        tlLp.gravity = Gravity.TOP | Gravity.LEFT;
        tlLp.setMargins(10, 10, 0, 0);
        root.addView(hudTopLeft, tlLp);

        // 3. Top-Center Dynamic Guidance / GPX Recording Pill
        centerPill = new LinearLayout(this);
        centerPill.setOrientation(LinearLayout.HORIZONTAL);
        centerPill.setGravity(Gravity.CENTER_VERTICAL);
        centerPill.setPadding(8, 5, 6, 5);
        centerPill.setVisibility(View.GONE);

        arrowView = new GuidanceArrowView(this);
        centerPill.addView(arrowView, new LinearLayout.LayoutParams(28, 28));

        LinearLayout centerTextCol = new LinearLayout(this);
        centerTextCol.setOrientation(LinearLayout.VERTICAL);
        centerTextCol.setPadding(6, 0, 8, 0);

        tvCenterTitle = new TextView(this);
        tvCenterTitle.setTextSize(12f);
        tvCenterTitle.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        tvCenterTitle.setSingleLine(true);
        tvCenterTitle.setEllipsize(TextUtils.TruncateAt.END);
        centerTextCol.addView(tvCenterTitle, new LinearLayout.LayoutParams(190, LinearLayout.LayoutParams.WRAP_CONTENT));

        tvCenterSub = new TextView(this);
        tvCenterSub.setTextSize(10.5f);
        tvCenterSub.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        tvCenterSub.setSingleLine(true);
        centerTextCol.addView(tvCenterSub, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        centerPill.addView(centerTextCol, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        btnCenterAction = makeHudButton("X", 11.5f);
        btnCenterAction.setSingleLine(true);
        btnCenterAction.setPadding(2, 0, 2, 0);
        btnCenterAction.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (hasTarget) {
                    clearTarget();
                } else if (recorder.isRecording()) {
                    stopRecordingAndSave();
                }
            }
        });
        centerPill.addView(btnCenterAction, new LinearLayout.LayoutParams(44, 34));

        FrameLayout.LayoutParams tcLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        tcLp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        tcLp.setMargins(0, 10, 0, 0);
        root.addView(centerPill, tcLp);

        // 4. Top-Right Action Strip (Compass, Theme, Menu)
        hudTopRight = new LinearLayout(this);
        hudTopRight.setOrientation(LinearLayout.HORIZONTAL);
        hudTopRight.setGravity(Gravity.CENTER_VERTICAL);

        btnCompass = makeHudButton("N↑ 0", 11.5f);
        btnCompass.setSingleLine(true);
        btnCompass.setPadding(2, 0, 2, 0);
        btnCompass.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mapView.setHeadingUp(!mapView.isHeadingUp());
                savePrefs();
                updateCompassButton();
            }
        });
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(96, 42);
        cLp.setMargins(0, 0, 6, 0);
        hudTopRight.addView(btnCompass, cLp);

        btnTheme = makeHudButton("AUTO", 11f);
        btnTheme.setSingleLine(true);
        btnTheme.setPadding(2, 0, 2, 0);
        btnTheme.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                themeMode = (themeMode + 1) % 3;
                effectiveNight = vehicleState.isNightEffective(themeMode);
                savePrefs();
                applyTheme();
            }
        });
        LinearLayout.LayoutParams thLp = new LinearLayout.LayoutParams(76, 42);
        thLp.setMargins(0, 0, 6, 0);
        hudTopRight.addView(btnTheme, thLp);

        btnMenu = makeHudButton("MENU", 11.5f);
        btnMenu.setSingleLine(true);
        btnMenu.setPadding(2, 0, 2, 0);
        btnMenu.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleDrawer(!drawerOpen, currentDrawerTab);
            }
        });
        hudTopRight.addView(btnMenu, new LinearLayout.LayoutParams(78, 42));

        FrameLayout.LayoutParams trLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        trLp.gravity = Gravity.TOP | Gravity.RIGHT;
        trLp.setMargins(0, 10, 10, 0);
        root.addView(hudTopRight, trLp);

        // 5. Right-Edge Map Controls (+, Z, -, GPS, Quick Fav)
        rightControls = new LinearLayout(this);
        rightControls.setOrientation(LinearLayout.VERTICAL);
        rightControls.setGravity(Gravity.CENTER_HORIZONTAL);

        btnZoomIn = makeHudButton("+", 22f);
        btnZoomIn.setSingleLine(true);
        btnZoomIn.setPadding(0, 0, 0, 0);
        btnZoomIn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mapView.zoomBy(1.0);
            }
        });
        rightControls.addView(btnZoomIn, makeRightBtnLp(54, 48, 0));

        tvZoomBadge = new TextView(this);
        tvZoomBadge.setText("Z13");
        tvZoomBadge.setTextSize(10.5f);
        tvZoomBadge.setSingleLine(true);
        tvZoomBadge.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        tvZoomBadge.setGravity(Gravity.CENTER);
        rightControls.addView(tvZoomBadge, makeRightBtnLp(54, 26, 3));

        btnZoomOut = makeHudButton("-", 24f);
        btnZoomOut.setSingleLine(true);
        btnZoomOut.setPadding(0, 0, 0, 0);
        btnZoomOut.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mapView.zoomBy(-1.0);
            }
        });
        rightControls.addView(btnZoomOut, makeRightBtnLp(54, 48, 3));

        btnRecenter = makeHudButton("GPS", 11f);
        btnRecenter.setSingleLine(true);
        btnRecenter.setPadding(2, 0, 2, 0);
        btnRecenter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (vehicleState.hasPosition()) {
                    mapView.setFollowGps(true);
                    mapView.centerOn(vehicleState.getEffectiveLat(), vehicleState.getEffectiveLon(), 0.0);
                } else if (activeMap != null && activeMap.hasCenter) {
                    mapView.setFollowGps(false);
                    mapView.centerOn(activeMap.centerLat, activeMap.centerLon, activeMap.centerZoom);
                } else {
                    showToast(I18n.t("Esperando fix GPS...", "Waiting for GPS fix..."));
                }
            }
        });
        rightControls.addView(btnRecenter, makeRightBtnLp(54, 48, 10));

        btnQuickFav = makeHudButton("★", 18f);
        btnQuickFav.setSingleLine(true);
        btnQuickFav.setPadding(0, 0, 0, 0);
        btnQuickFav.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                double lat = vehicleState.hasPosition() ? vehicleState.getEffectiveLat() : mapView.getCenterLat();
                double lon = vehicleState.hasPosition() ? vehicleState.getEffectiveLon() : mapView.getCenterLon();
                promptSaveWaypoint(lat, lon, "");
            }
        });
        rightControls.addView(btnQuickFav, makeRightBtnLp(54, 48, 6));

        FrameLayout.LayoutParams rcLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        rcLp.gravity = Gravity.CENTER_VERTICAL | Gravity.RIGHT;
        rcLp.setMargins(0, 30, 10, 0);
        root.addView(rightControls, rcLp);

        // 6. Bottom-Left Status Strip (above canvas scale bar)
        bottomLeftStrip = new LinearLayout(this);
        bottomLeftStrip.setOrientation(LinearLayout.HORIZONTAL);
        bottomLeftStrip.setGravity(Gravity.CENTER_VERTICAL);
        bottomLeftStrip.setPadding(8, 4, 10, 4);

        dotUsbMap = new View(this);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(8, 8);
        dotLp.setMargins(0, 0, 6, 0);
        bottomLeftStrip.addView(dotUsbMap, dotLp);

        tvBottomStatus = new TextView(this);
        tvBottomStatus.setTextSize(10f);
        tvBottomStatus.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        tvBottomStatus.setSingleLine(true);
        bottomLeftStrip.addView(tvBottomStatus, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        FrameLayout.LayoutParams blLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        blLp.gravity = Gravity.BOTTOM | Gravity.LEFT;
        blLp.setMargins(10, 0, 0, 38);
        root.addView(bottomLeftStrip, blLp);

        // 7. Bottom-Center Dropped / Selected Pin Bar
        pinBar = new LinearLayout(this);
        pinBar.setOrientation(LinearLayout.HORIZONTAL);
        pinBar.setGravity(Gravity.CENTER_VERTICAL);
        pinBar.setPadding(12, 8, 10, 8);
        pinBar.setVisibility(View.GONE);

        LinearLayout pinTextCol = new LinearLayout(this);
        pinTextCol.setOrientation(LinearLayout.VERTICAL);
        pinTextCol.setPadding(0, 0, 10, 0);

        tvPinTitle = new TextView(this);
        tvPinTitle.setTextSize(12.5f);
        tvPinTitle.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        tvPinTitle.setSingleLine(true);
        tvPinTitle.setEllipsize(TextUtils.TruncateAt.END);
        pinTextCol.addView(tvPinTitle, new LinearLayout.LayoutParams(210, LinearLayout.LayoutParams.WRAP_CONTENT));

        tvPinSub = new TextView(this);
        tvPinSub.setTextSize(10f);
        tvPinSub.setTypeface(Typeface.MONOSPACE);
        tvPinSub.setSingleLine(true);
        pinTextCol.addView(tvPinSub, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        pinBar.addView(pinTextCol, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        btnPinGuide = makeActionBtn(I18n.t("IR", "GUIDE"), COL_COPPER, Color.WHITE);
        btnPinGuide.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (hasPin) {
                    setTarget(pinLat, pinLon, pinName.length() > 0 ? pinName : GeoMath.formatCoord(pinLat, pinLon));
                    hidePinBar();
                }
            }
        });
        pinBar.addView(btnPinGuide, makeRowBtnLp(74, 38, 4));

        btnPinFav = makeActionBtn(I18n.t("★ FAV", "★ FAV"), Color.rgb(22, 64, 92), Color.WHITE);
        btnPinFav.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (hasPin) {
                    promptSaveWaypoint(pinLat, pinLon, pinName);
                }
            }
        });
        pinBar.addView(btnPinFav, makeRowBtnLp(74, 38, 4));

        btnPinClose = makeActionBtn("X", Color.rgb(40, 50, 66), Color.WHITE);
        btnPinClose.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hidePinBar();
            }
        });
        pinBar.addView(btnPinClose, makeRowBtnLp(38, 38, 4));

        FrameLayout.LayoutParams pbLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        pbLp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        pbLp.setMargins(0, 0, 0, 12);
        root.addView(pinBar, pbLp);

        // 8. Retractable Right Slide-Over Drawer (390 px wide)
        buildDrawer(root);

        setContentView(root);
    }

    private void buildDrawer(FrameLayout root) {
        drawerRoot = new LinearLayout(this);
        drawerRoot.setOrientation(LinearLayout.VERTICAL);
        drawerRoot.setVisibility(View.GONE);
        drawerRoot.setClickable(true); // swallow touches behind drawer

        // Tab Header Bar
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(6, 4, 6, 0);

        String[] tabNames = new String[] {
            I18n.t("BUSCAR", "SEARCH"),
            "FAV",
            "GPX",
            I18n.t("MAPAS", "MAPS")
        };
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER);
            col.setClickable(true);
            col.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectDrawerTab(idx);
                }
            });

            TextView lbl = new TextView(this);
            lbl.setText(tabNames[i]);
            lbl.setTextSize(11.5f);
            lbl.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            lbl.setGravity(Gravity.CENTER);
            col.addView(lbl, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.FILL_PARENT, 0, 1.0f));

            View ul = new View(this);
            LinearLayout.LayoutParams ulLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.FILL_PARENT, 3);
            ulLp.setMargins(6, 0, 6, 0);
            col.addView(ul, ulLp);

            header.addView(col, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.FILL_PARENT, 1.0f));
            drawerTabLabels[i] = lbl;
            drawerTabLines[i] = ul;
        }

        btnDrawerClose = makeActionBtn("X", Color.rgb(42, 52, 68), Color.WHITE);
        btnDrawerClose.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleDrawer(false, currentDrawerTab);
            }
        });
        LinearLayout.LayoutParams clLp = new LinearLayout.LayoutParams(42, 34);
        clLp.setMargins(4, 0, 0, 3);
        header.addView(btnDrawerClose, clLp);

        drawerRoot.addView(header, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, 46));

        View divider = new View(this);
        divider.setBackgroundColor(Color.rgb(34, 52, 72));
        drawerRoot.addView(divider, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, 1));

        // Tab content container
        FrameLayout content = new FrameLayout(this);
        drawerPages[DRAWER_SEARCH] = buildSearchPage();
        drawerPages[DRAWER_FAV]    = buildFavPage();
        drawerPages[DRAWER_GPX]    = buildGpxPage();
        drawerPages[DRAWER_MAPS]   = buildMapsPage();

        for (int i = 0; i < 4; i++) {
            content.addView(drawerPages[i], new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.FILL_PARENT, FrameLayout.LayoutParams.FILL_PARENT));
        }
        drawerRoot.addView(content, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, 0, 1.0f));

        FrameLayout.LayoutParams drLp = new FrameLayout.LayoutParams(
                390, FrameLayout.LayoutParams.FILL_PARENT);
        drLp.gravity = Gravity.RIGHT;
        root.addView(drawerRoot, drLp);

        selectDrawerTab(DRAWER_SEARCH);
    }

    private View buildSearchPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(8, 8, 8, 8);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        etSearch = new EditText(this);
        etSearch.setSingleLine(true);
        etSearch.setTextSize(13f);
        etSearch.setHint(I18n.t("Ciudad, gasolinera, lugar...", "City, fuel, place..."));
        etSearch.setTextColor(Color.WHITE);
        etSearch.setHintTextColor(Color.rgb(120, 140, 162));
        etSearch.setBackgroundColor(Color.rgb(18, 26, 38));
        etSearch.setPadding(8, 4, 8, 4);
        etSearch.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        etSearch.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                runSearchAsync();
                hideKeyboard();
                return true;
            }
        });
        row.addView(etSearch, new LinearLayout.LayoutParams(0, 40, 1.0f));

        btnSearchGo = makeActionBtn(I18n.t("IR", "GO"), COL_COPPER, Color.WHITE);
        btnSearchGo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                runSearchAsync();
                hideKeyboard();
            }
        });
        row.addView(btnSearchGo, makeRowBtnLp(48, 40, 4));

        btnSearchClear = makeActionBtn("X", Color.rgb(36, 48, 64), Color.WHITE);
        btnSearchClear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                etSearch.setText("");
                searchCategory = PoiDatabase.CAT_ALL;
                styleCategoryChips();
                runSearchAsync();
            }
        });
        row.addView(btnSearchClear, makeRowBtnLp(38, 40, 4));

        page.addView(row, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // Category chips
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setPadding(0, 6, 0, 6);

        for (int i = 0; i < SEARCH_CAT_IDS.length; i++) {
            final String catId = SEARCH_CAT_IDS[i];
            Button b = makeActionBtn(getCategoryChipLabel(catId), Color.rgb(22, 32, 46), Color.WHITE);
            b.setTextSize(10f);
            b.setPadding(2, 2, 2, 2);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    searchCategory = catId;
                    styleCategoryChips();
                    runSearchAsync();
                }
            });
            catButtons[i] = b;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 32, 1.0f);
            lp.setMargins(2, 0, 2, 0);
            chipRow.addView(b, lp);
        }
        page.addView(chipRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        searchResultsBox = new LinearLayout(this);
        searchResultsBox.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(searchResultsBox, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        page.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, 0, 1.0f));

        styleCategoryChips();
        return page;
    }

    private View buildFavPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(8, 8, 8, 8);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setPadding(0, 0, 0, 6);

        btnFavAddHere = makeActionBtn(I18n.t("+ GUARDAR AQUÍ", "+ SAVE HERE"), COL_COPPER, Color.WHITE);
        btnFavAddHere.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                double lat = vehicleState.hasPosition() ? vehicleState.getEffectiveLat() : mapView.getCenterLat();
                double lon = vehicleState.hasPosition() ? vehicleState.getEffectiveLon() : mapView.getCenterLon();
                promptSaveWaypoint(lat, lon, "");
            }
        });
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, 38, 1.0f);
        l1.setMargins(0, 0, 4, 0);
        top.addView(btnFavAddHere, l1);

        btnFavExport = makeActionBtn(I18n.t("EXPORTAR GPX", "EXPORT GPX"), Color.rgb(22, 68, 96), Color.WHITE);
        btnFavExport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exportFavoritesGpx();
            }
        });
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0, 38, 1.0f);
        l2.setMargins(4, 0, 0, 0);
        top.addView(btnFavExport, l2);

        page.addView(top, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        favListBox = new LinearLayout(this);
        favListBox.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(favListBox, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        page.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, 0, 1.0f));
        return page;
    }

    private View buildGpxPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(8, 8, 8, 8);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setPadding(0, 0, 0, 6);

        btnGpxRec = makeActionBtn(I18n.t("* GRABAR RUTA", "* REC TRACK"), COL_RED, Color.WHITE);
        btnGpxRec.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (recorder.isRecording()) {
                    stopRecordingAndSave();
                } else {
                    recorder.start();
                    showToast(I18n.t("Grabación GPX iniciada", "GPX recording started"));
                    updateGpxRecUi();
                }
            }
        });
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, 38, 1.4f);
        l1.setMargins(0, 0, 4, 0);
        top.addView(btnGpxRec, l1);

        btnGpxRescan = makeActionBtn(I18n.t("RECARGAR", "RESCAN"), Color.rgb(22, 68, 96), Color.WHITE);
        btnGpxRescan.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                rescanUsbAsync(false);
            }
        });
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0, 38, 1.0f);
        l2.setMargins(4, 0, 0, 0);
        top.addView(btnGpxRescan, l2);

        page.addView(top, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        tvGpxRecInfo = new TextView(this);
        tvGpxRecInfo.setTextSize(10.5f);
        tvGpxRecInfo.setTypeface(Typeface.MONOSPACE);
        tvGpxRecInfo.setTextColor(Color.rgb(154, 186, 212));
        tvGpxRecInfo.setPadding(4, 0, 4, 6);
        page.addView(tvGpxRecInfo, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        gpxListBox = new LinearLayout(this);
        gpxListBox.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(gpxListBox, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        page.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, 0, 1.0f));
        return page;
    }

    private View buildMapsPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(8, 8, 8, 8);

        ScrollView scroll = new ScrollView(this);
        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);

        btnMapsRescan = makeActionBtn(I18n.t("ESCANEAR USB (.mbtiles)", "RESCAN USB (.mbtiles)"), COL_COPPER, Color.WHITE);
        btnMapsRescan.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                rescanUsbAsync(true);
            }
        });
        inner.addView(btnMapsRescan, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, 38));

        mapsListBox = new LinearLayout(this);
        mapsListBox.setOrientation(LinearLayout.VERTICAL);
        mapsListBox.setPadding(0, 6, 0, 8);
        inner.addView(mapsListBox, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // Settings grid (2x2)
        LinearLayout sRow1 = new LinearLayout(this);
        sRow1.setOrientation(LinearLayout.HORIZONTAL);
        sRow1.setPadding(0, 2, 0, 4);

        btnSetNightFilter = makeActionBtn("FILTER: AUTO", Color.rgb(24, 38, 54), Color.WHITE);
        btnSetNightFilter.setTextSize(10.5f);
        btnSetNightFilter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int next = (mapView.getNightFilterMode() + 1) % 3;
                mapView.setNightFilterMode(next);
                savePrefs();
                updateSettingsButtons();
            }
        });
        LinearLayout.LayoutParams s1 = new LinearLayout.LayoutParams(0, 36, 1.0f);
        s1.setMargins(0, 0, 3, 0);
        sRow1.addView(btnSetNightFilter, s1);

        btnSetAutoZoom = makeActionBtn("AUTO-ZOOM: OFF", Color.rgb(24, 38, 54), Color.WHITE);
        btnSetAutoZoom.setTextSize(10.5f);
        btnSetAutoZoom.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                autoZoom = !autoZoom;
                savePrefs();
                updateSettingsButtons();
            }
        });
        LinearLayout.LayoutParams s2 = new LinearLayout.LayoutParams(0, 36, 1.0f);
        s2.setMargins(3, 0, 0, 0);
        sRow1.addView(btnSetAutoZoom, s2);
        inner.addView(sRow1, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout sRow2 = new LinearLayout(this);
        sRow2.setOrientation(LinearLayout.HORIZONTAL);
        sRow2.setPadding(0, 0, 0, 8);

        btnSetUnits = makeActionBtn("UNITS: KM", Color.rgb(24, 38, 54), Color.WHITE);
        btnSetUnits.setTextSize(10.5f);
        btnSetUnits.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                useMiles = !useMiles;
                mapView.setUseMiles(useMiles);
                savePrefs();
                updateSettingsButtons();
                updateAllHud();
                renderFavoritesList();
                renderGpxList();
            }
        });
        LinearLayout.LayoutParams s3 = new LinearLayout.LayoutParams(0, 36, 1.0f);
        s3.setMargins(0, 0, 3, 0);
        sRow2.addView(btnSetUnits, s3);

        btnSetDemo = makeActionBtn("DEMO: OFF", Color.rgb(24, 38, 54), Color.WHITE);
        btnSetDemo.setTextSize(10.5f);
        btnSetDemo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean next = !vehicleState.isDemoMode();
                if (next && activeMap != null && activeMap.hasCenter) {
                    vehicleState.setDemoCenter(activeMap.centerLat, activeMap.centerLon);
                }
                vehicleState.setDemoMode(next);
                if (next) {
                    mapView.setFollowGps(true);
                    mapView.centerOn(vehicleState.getEffectiveLat(), vehicleState.getEffectiveLon(), 13.0);
                }
                updateSettingsButtons();
                updateAllHud();
            }
        });
        LinearLayout.LayoutParams s4 = new LinearLayout.LayoutParams(0, 36, 1.0f);
        s4.setMargins(3, 0, 0, 0);
        sRow2.addView(btnSetDemo, s4);
        inner.addView(sRow2, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        tvDiag = new TextView(this);
        tvDiag.setTextSize(10f);
        tvDiag.setTypeface(Typeface.MONOSPACE);
        tvDiag.setTextColor(Color.rgb(156, 184, 210));
        tvDiag.setBackgroundColor(Color.rgb(12, 18, 28));
        tvDiag.setPadding(8, 6, 8, 6);
        inner.addView(tvDiag, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        scroll.addView(inner, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        page.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, 0, 1.0f));
        return page;
    }

    private Button makeHudButton(String text, float textSp) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(textSp);
        b.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        b.setGravity(Gravity.CENTER);
        b.setPadding(4, 2, 4, 2);
        return b;
    }

    private Button makeActionBtn(String text, int bg, int fg) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(11.5f);
        b.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        b.setTextColor(fg);
        b.setBackgroundColor(bg);
        b.setGravity(Gravity.CENTER);
        b.setPadding(6, 2, 6, 2);
        return b;
    }

    private LinearLayout.LayoutParams makeRightBtnLp(int w, int h, int topMargin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, h);
        lp.setMargins(0, topMargin, 0, 0);
        return lp;
    }

    private LinearLayout.LayoutParams makeRowBtnLp(int w, int h, int leftMargin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, h);
        lp.setMargins(leftMargin, 0, 0, 0);
        return lp;
    }

    private GradientDrawable makeGlassBox(int fill, int stroke, float radius) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(radius);
        gd.setStroke(1, stroke);
        return gd;
    }

    private String getCategoryChipLabel(String catId) {
        if (PoiDatabase.CAT_ALL.equals(catId)) return I18n.t("TODO", "ALL");
        if (PoiDatabase.CAT_CITY.equals(catId)) return I18n.t("CIUD", "CITY");
        if (PoiDatabase.CAT_FUEL.equals(catId)) return I18n.t("GAS", "FUEL");
        if (PoiDatabase.CAT_FOOD.equals(catId)) return I18n.t("COM", "FOOD");
        if (PoiDatabase.CAT_PARKING.equals(catId)) return I18n.t("EST", "PARK");
        if (PoiDatabase.CAT_MEDICAL.equals(catId)) return I18n.t("MED", "MED");
        return catId;
    }

    private void styleCategoryChips() {
        for (int i = 0; i < SEARCH_CAT_IDS.length; i++) {
            boolean active = SEARCH_CAT_IDS[i].equals(searchCategory);
            catButtons[i].setBackgroundColor(active ? COL_COPPER : Color.rgb(22, 32, 46));
            catButtons[i].setTextColor(active ? Color.WHITE : Color.rgb(190, 210, 232));
        }
    }

    private void toggleDrawer(boolean open, int tab) {
        this.drawerOpen = open;
        drawerRoot.setVisibility(open ? View.VISIBLE : View.GONE);
        rightControls.setVisibility(open ? View.GONE : View.VISIBLE);
        if (open) {
            selectDrawerTab(tab);
        } else {
            hideKeyboard();
        }
        applyTheme();
    }

    private void selectDrawerTab(int idx) {
        this.currentDrawerTab = idx;
        for (int i = 0; i < 4; i++) {
            boolean active = (i == idx);
            drawerPages[i].setVisibility(active ? View.VISIBLE : View.GONE);
            drawerTabLabels[i].setTextColor(active ? Color.WHITE : Color.rgb(122, 146, 170));
            drawerTabLines[i].setBackgroundColor(active ? COL_COPPER : Color.TRANSPARENT);
        }
        if (idx == DRAWER_SEARCH && searchResultsBox.getChildCount() == 0) {
            runSearchAsync();
        } else if (idx == DRAWER_FAV) {
            renderFavoritesList();
        } else if (idx == DRAWER_GPX) {
            updateGpxRecUi();
            renderGpxList();
        } else if (idx == DRAWER_MAPS) {
            renderMapsList();
            updateSettingsButtons();
            updateDiagnostics();
        }
    }

    private void applyTheme() {
        int glassFill = effectiveNight ? Color.argb(218, 8, 13, 20) : Color.argb(236, 238, 244, 250);
        int glassStroke = effectiveNight ? Color.rgb(34, 58, 78) : Color.rgb(112, 138, 166);
        int mainText = effectiveNight ? Color.rgb(244, 248, 255) : Color.rgb(12, 22, 36);
        int subText = effectiveNight ? Color.rgb(154, 198, 224) : Color.rgb(22, 42, 64);
        int accentCyan = effectiveNight ? COL_CYAN : Color.rgb(0, 108, 152);
        int gearBg = effectiveNight ? Color.rgb(18, 30, 44) : Color.rgb(214, 228, 240);

        mapView.setNightMode(effectiveNight);

        hudTopLeft.setBackgroundDrawable(makeGlassBox(glassFill, glassStroke, 8f));
        tvSpeed.setTextColor(mainText);
        tvSpeedUnit.setTextColor(subText);
        tvGear.setBackgroundDrawable(makeGlassBox(gearBg, accentCyan, 4f));
        tvGear.setTextColor(accentCyan);
        tvHudSub.setTextColor(subText);

        centerPill.setBackgroundDrawable(makeGlassBox(glassFill, hasTarget ? COL_COPPER : COL_RED, 10f));
        tvCenterTitle.setTextColor(mainText);
        tvCenterSub.setTextColor(hasTarget ? COL_COPPER : COL_RED);
        btnCenterAction.setBackgroundDrawable(makeGlassBox(Color.rgb(32, 42, 56), glassStroke, 6f));
        btnCenterAction.setTextColor(Color.WHITE);

        btnCompass.setBackgroundDrawable(makeGlassBox(glassFill, glassStroke, 8f));
        btnCompass.setTextColor(mapView.isHeadingUp() ? accentCyan : mainText);

        btnTheme.setBackgroundDrawable(makeGlassBox(glassFill, glassStroke, 8f));
        btnTheme.setTextColor(mainText);
        if (themeMode == VehicleState.THEME_NIGHT) btnTheme.setText(I18n.t("NOCHE", "NIGHT"));
        else if (themeMode == VehicleState.THEME_DAY) btnTheme.setText(I18n.t("DIA", "DAY"));
        else btnTheme.setText("AUTO");

        btnMenu.setBackgroundDrawable(makeGlassBox(drawerOpen ? COL_COPPER : glassFill, drawerOpen ? COL_COPPER : glassStroke, 8f));
        btnMenu.setTextColor(drawerOpen ? Color.WHITE : mainText);

        Button[] rBtns = new Button[] { btnZoomIn, btnZoomOut, btnQuickFav };
        for (int i = 0; i < rBtns.length; i++) {
            rBtns[i].setBackgroundDrawable(makeGlassBox(glassFill, glassStroke, 8f));
            rBtns[i].setTextColor(mainText);
        }
        tvZoomBadge.setBackgroundDrawable(makeGlassBox(glassFill, glassStroke, 6f));
        tvZoomBadge.setTextColor(accentCyan);
        updateRecenterStyle();

        bottomLeftStrip.setBackgroundDrawable(makeGlassBox(glassFill, glassStroke, 6f));
        tvBottomStatus.setTextColor(subText);

        pinBar.setBackgroundDrawable(makeGlassBox(glassFill, accentCyan, 10f));
        tvPinTitle.setTextColor(mainText);
        tvPinSub.setTextColor(subText);

        drawerRoot.setBackgroundColor(Color.argb(240, 7, 11, 18));
        updateSettingsButtons();
        updateCompassButton();
    }

    private void updateRecenterStyle() {
        boolean following = mapView.isFollowGps();
        int glassFill = effectiveNight ? Color.argb(218, 8, 13, 20) : Color.argb(236, 238, 244, 250);
        int accentCyan = effectiveNight ? COL_CYAN : Color.rgb(0, 108, 152);
        btnRecenter.setBackgroundDrawable(makeGlassBox(
                following ? glassFill : COL_COPPER,
                following ? accentCyan : COL_COPPER,
                8f));
        btnRecenter.setTextColor(following ? accentCyan : Color.WHITE);
    }

    private void refreshLanguage() {
        btnMenu.setText("MENU");
        btnPinGuide.setText(I18n.t("IR", "GUIDE"));
        drawerTabLabels[0].setText(I18n.t("BUSCAR", "SEARCH"));
        drawerTabLabels[3].setText(I18n.t("MAPAS", "MAPS"));
        etSearch.setHint(I18n.t("Ciudad, gasolinera, lugar...", "City, fuel, place..."));
        btnSearchGo.setText(I18n.t("IR", "GO"));
        for (int i = 0; i < SEARCH_CAT_IDS.length; i++) {
            catButtons[i].setText(getCategoryChipLabel(SEARCH_CAT_IDS[i]));
        }
        btnFavAddHere.setText(I18n.t("+ GUARDAR AQUI", "+ SAVE HERE"));
        btnFavExport.setText(I18n.t("EXPORTAR GPX", "EXPORT GPX"));
        btnGpxRescan.setText(I18n.t("RECARGAR", "RESCAN"));
        btnMapsRescan.setText(I18n.t("ESCANEAR USB (.mbtiles)", "RESCAN USB (.mbtiles)"));
        updateGpxRecUi();
        updateSettingsButtons();
        updateCompassButton();
        updateAllHud();
    }

    private void updateSettingsButtons() {
        int nf = mapView.getNightFilterMode();
        String nfLbl = (nf == MapCanvasView.NIGHT_FILTER_ON)
                ? I18n.t("ON", "ON")
                : (nf == MapCanvasView.NIGHT_FILTER_OFF ? "OFF" : "AUTO");
        btnSetNightFilter.setText(I18n.t("FILTRO: ", "FILTER: ") + nfLbl);
        btnSetNightFilter.setBackgroundColor(nf == MapCanvasView.NIGHT_FILTER_ON ? COL_COPPER : Color.rgb(24, 38, 54));

        btnSetAutoZoom.setText("AUTO-ZOOM: " + (autoZoom ? "ON" : "OFF"));
        btnSetAutoZoom.setBackgroundColor(autoZoom ? Color.rgb(24, 96, 72) : Color.rgb(24, 38, 54));

        btnSetUnits.setText(I18n.t("UNIDADES: ", "UNITS: ") + (useMiles ? "MI" : "KM"));
        btnSetUnits.setBackgroundColor(Color.rgb(24, 38, 54));

        boolean demo = vehicleState.isDemoMode();
        btnSetDemo.setText("DEMO: " + (demo ? "ON" : "OFF"));
        btnSetDemo.setBackgroundColor(demo ? COL_COPPER : Color.rgb(24, 38, 54));
    }

    private void updateCompassButton() {
        float hdg = GeoMath.normalizeAngle360(vehicleState.getEffectiveBearing());
        String card = GeoMath.bearingToCardinal(hdg);
        String prefix = mapView.isHeadingUp() ? "HDG↑ " : "N↑ ";
        btnCompass.setText(prefix + card);
    }

    private void updateGpxRecUi() {
        if (recorder.isRecording()) {
            btnGpxRec.setText(I18n.t("STOP Y GUARDAR", "STOP & SAVE"));
            btnGpxRec.setBackgroundColor(COL_COPPER);
            tvGpxRecInfo.setText(String.format(Locale.US, "REC | %d pts | %s | %s",
                    recorder.getPointCount(),
                    GeoMath.formatDistance(recorder.getDistanceM(), useMiles),
                    GeoMath.formatDuration(recorder.getElapsedSec())));
        } else {
            btnGpxRec.setText(I18n.t("* GRABAR RUTA", "* REC TRACK"));
            btnGpxRec.setBackgroundColor(COL_RED);
            tvGpxRecInfo.setText(I18n.t(
                    "Listo para grabar .gpx (USB si permite escritura, si no local).",
                    "Ready to record .gpx (USB if writable, otherwise local)."));
        }
    }

    private void updateAllHud() {
        float speedKmh = vehicleState.getEffectiveSpeedKmh();
        tvSpeed.setText(GeoMath.formatSpeed(speedKmh, useMiles));
        tvSpeedUnit.setText(useMiles ? "mph" : "km/h");
        tvGear.setText(vehicleState.getGearText());

        String gpsTag;
        if (vehicleState.isDemoMode()) {
            gpsTag = "DEMO";
        } else if (vehicleState.hasGps) {
            gpsTag = "GPS OK";
        } else {
            gpsTag = I18n.t("SIN FIX", "NO FIX");
        }
        String dteStr = vehicleState.isDteValid()
                ? (" · DTE " + GeoMath.formatDistance(vehicleState.getEffectiveDteKm() * 1000.0, useMiles))
                : "";
        tvHudSub.setText(gpsTag + dteStr);

        tvZoomBadge.setText(String.format(Locale.US, "Z%.0f", mapView.getZoom()));
        updateCompassButton();

        // Top-center dynamic pill (active target takes priority, else live GPX recording)
        if (hasTarget) {
            centerPill.setVisibility(View.VISIBLE);
            centerPill.setBackgroundDrawable(makeGlassBox(
                    effectiveNight ? Color.argb(218, 8, 13, 20) : Color.argb(232, 238, 244, 250),
                    COL_COPPER, 10f));
            double refLat = vehicleState.hasPosition() ? vehicleState.getEffectiveLat() : mapView.getCenterLat();
            double refLon = vehicleState.hasPosition() ? vehicleState.getEffectiveLon() : mapView.getCenterLon();
            double distM = GeoMath.distanceMeters(refLat, refLon, targetLat, targetLon);
            float brg = GeoMath.bearingDegrees(refLat, refLon, targetLat, targetLon);
            float relBrg = mapView.isHeadingUp()
                    ? GeoMath.normalizeAngle360(brg - vehicleState.getEffectiveBearing())
                    : brg;
            arrowView.setAngleAndColor(relBrg, COL_COPPER);
            tvCenterTitle.setText(targetName);
            tvCenterSub.setTextColor(COL_COPPER);
            tvCenterSub.setText(GeoMath.formatDistance(distM, useMiles)
                    + " · ETA " + GeoMath.formatEta(distM, speedKmh)
                    + " · " + GeoMath.bearingToCardinal(brg));
            btnCenterAction.setText("X");
        } else if (recorder.isRecording()) {
            centerPill.setVisibility(View.VISIBLE);
            centerPill.setBackgroundDrawable(makeGlassBox(
                    effectiveNight ? Color.argb(218, 8, 13, 20) : Color.argb(232, 238, 244, 250),
                    COL_RED, 10f));
            arrowView.setAngleAndColor(0f, COL_RED);
            tvCenterTitle.setText(I18n.t("REC GPX", "REC GPX"));
            tvCenterSub.setTextColor(COL_RED);
            tvCenterSub.setText(GeoMath.formatDistance(recorder.getDistanceM(), useMiles)
                    + " · " + GeoMath.formatDuration(recorder.getElapsedSec()));
            btnCenterAction.setText("STOP");
        } else {
            centerPill.setVisibility(View.GONE);
        }

        // Bottom-left status strip
        String clock = clockFmt.format(new Date());
        if (activeMap != null && activeMap.isOpen()) {
            dotUsbMap.setBackgroundColor(COL_GREEN);
            double cLat = vehicleState.hasPosition() ? vehicleState.getEffectiveLat() : mapView.getCenterLat();
            double cLon = vehicleState.hasPosition() ? vehicleState.getEffectiveLon() : mapView.getCenterLon();
            String mapShort = activeMap.name.length() > 18 ? activeMap.name.substring(0, 17) + "..." : activeMap.name;
            tvBottomStatus.setText(mapShort + " · " + GeoMath.formatCoord(cLat, cLon) + " · " + clock);
        } else {
            dotUsbMap.setBackgroundColor(COL_AMBER);
            tvBottomStatus.setText(I18n.t("SIN MAPA USB (/openit5_maps/*.mbtiles) · ", "NO USB MAP (/openit5_maps/*.mbtiles) · ") + clock);
        }

        if (drawerOpen && currentDrawerTab == DRAWER_GPX) {
            updateGpxRecUi();
        }
    }

    private void onTick() {
        tickCounter++;
        if (vehicleState.isDemoMode()) {
            vehicleState.stepDemo(0.2f);
        }

        if (recorder.isRecording() && vehicleState.hasPosition()) {
            recorder.onFix(
                    vehicleState.getEffectiveLat(),
                    vehicleState.getEffectiveLon(),
                    vehicleState.gpsAltitudeM,
                    System.currentTimeMillis());
        }

        // Auto-zoom based on vehicle speed (when enabled and following GPS)
        if (autoZoom && mapView.isFollowGps() && vehicleState.hasPosition()) {
            float sp = vehicleState.getEffectiveSpeedKmh();
            double tz;
            if (sp < 25f) tz = 16.0;
            else if (sp < 55f) tz = 15.0;
            else if (sp < 90f) tz = 14.0;
            else tz = 13.0;
            mapView.setZoomTarget(tz);
        }

        boolean nightNow = vehicleState.isNightEffective(themeMode);
        if (nightNow != effectiveNight) {
            effectiveNight = nightNow;
            applyTheme();
        }

        mapView.syncWithVehicle();
        updateAllHud();

        // Periodically rescan USB every 5 seconds ONLY when no map is loaded yet
        if (activeMap == null && !scanningUsb && (tickCounter % 25 == 0)) {
            rescanUsbAsync(false);
        }
    }

    private void setTarget(double lat, double lon, String name) {
        hasTarget = true;
        targetLat = lat;
        targetLon = lon;
        targetName = name != null ? name : "";
        mapView.setTarget(true, lat, lon, targetName);
        updateAllHud();
        showToast(I18n.t("Destino: ", "Target: ") + targetName);
    }

    private void clearTarget() {
        hasTarget = false;
        targetName = "";
        mapView.setTarget(false, 0.0, 0.0, "");
        updateAllHud();
    }

    private void showPinBar(double lat, double lon, String name) {
        hasPin = true;
        pinLat = lat;
        pinLon = lon;
        pinName = (name != null && name.length() > 0) ? name : GeoMath.formatCoord(lat, lon);
        tvPinTitle.setText(pinName);
        double refLat = vehicleState.hasPosition() ? vehicleState.getEffectiveLat() : mapView.getCenterLat();
        double refLon = vehicleState.hasPosition() ? vehicleState.getEffectiveLon() : mapView.getCenterLon();
        double distM = GeoMath.distanceMeters(refLat, refLon, lat, lon);
        float brg = GeoMath.bearingDegrees(refLat, refLon, lat, lon);
        tvPinSub.setText(GeoMath.formatDistance(distM, useMiles) + " " + GeoMath.bearingToCardinal(brg)
                + " · " + GeoMath.formatCoord(lat, lon));
        pinBar.setVisibility(View.VISIBLE);
        mapView.setDroppedPin(true, lat, lon, pinName);
    }

    private void hidePinBar() {
        hasPin = false;
        pinBar.setVisibility(View.GONE);
        mapView.setDroppedPin(false, 0.0, 0.0, "");
    }

    private void promptSaveWaypoint(final double lat, final double lon, String suggestedName) {
        final EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(suggestedName != null ? suggestedName : "");
        input.setHint(I18n.t("Nombre del favorito", "Favorite name"));

        new AlertDialog.Builder(this)
                .setTitle(I18n.t("Guardar favorito", "Save favorite"))
                .setMessage(GeoMath.formatCoord(lat, lon))
                .setView(input)
                .setPositiveButton(I18n.t("Guardar", "Save"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String n = input.getText() != null ? input.getText().toString().trim() : "";
                        waypointStore.add(n, "fav", lat, lon);
                        mapView.setWaypoints(waypointStore.getAll());
                        renderFavoritesList();
                        showToast(I18n.t("Favorito guardado", "Favorite saved"));
                    }
                })
                .setNegativeButton(I18n.t("Cancelar", "Cancel"), null)
                .show();
    }

    private void exportFavoritesGpx() {
        File dir = UsbMapScanner.findWritableTracksDir(this);
        File out = new File(dir, "openit5_favorites.gpx");
        boolean ok = waypointStore.exportToGpx(out);
        if (ok) {
            showToast(I18n.t("Exportado: ", "Exported: ") + out.getAbsolutePath());
        } else {
            showToast(I18n.t("Error exportando GPX", "GPX export failed"));
        }
    }

    private void stopRecordingAndSave() {
        final File dir = UsbMapScanner.findWritableTracksDir(this);
        final File saved = recorder.stopAndSave(dir);
        updateGpxRecUi();
        updateAllHud();
        if (saved != null) {
            showToast(I18n.t("Ruta guardada: ", "Track saved: ") + saved.getAbsolutePath());
            rescanUsbAsync(false);
        } else {
            showToast(I18n.t("Se necesitan al menos 2 puntos GPS", "Need at least 2 GPS points"));
        }
    }

    private void rescanUsbAsync(final boolean autoOpenPreferred) {
        if (scanningUsb) return;
        scanningUsb = true;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final UsbMapScanner.ScanResult scan = UsbMapScanner.scan(MainActivity.this);
                final List<GpxManager.GpxTrack> parsedTracks = new ArrayList<GpxManager.GpxTrack>();
                int colorIdx = 0;
                for (int i = 0; i < scan.gpxFiles.size() && i < 30; i++) {
                    GpxManager.GpxTrack t = GpxManager.parseGpxFile(scan.gpxFiles.get(i), false, colorIdx++);
                    if (t != null) parsedTracks.add(t);
                }
                for (int i = 0; i < scan.localGpxFiles.size() && i < 30; i++) {
                    GpxManager.GpxTrack t = GpxManager.parseGpxFile(scan.localGpxFiles.get(i), true, colorIdx++);
                    if (t != null) parsedTracks.add(t);
                }

                uiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        scanningUsb = false;
                        lastScan = scan;
                        mergeGpxTracks(parsedTracks);

                        if (autoOpenPreferred) {
                            autoSelectMapPack(scan);
                        } else if (activeMap != null && !activeMap.getFile().exists()) {
                            closeActiveMap();
                        }
                        renderMapsList();
                        renderGpxList();
                        updateDiagnostics();
                        updateAllHud();
                    }
                });
            }
        }, "OpenIT5-UsbScan").start();
    }

    private void mergeGpxTracks(List<GpxManager.GpxTrack> fresh) {
        // Preserve visibility toggle for tracks that are still present
        for (int i = 0; i < fresh.size(); i++) {
            GpxManager.GpxTrack nt = fresh.get(i);
            for (int j = 0; j < gpxTracks.size(); j++) {
                GpxManager.GpxTrack ot = gpxTracks.get(j);
                if (ot.file.getAbsolutePath().equals(nt.file.getAbsolutePath())) {
                    nt.visible = ot.visible;
                    break;
                }
            }
        }
        gpxTracks.clear();
        gpxTracks.addAll(fresh);
        mapView.setGpxTracks(gpxTracks);
    }

    private void autoSelectMapPack(UsbMapScanner.ScanResult scan) {
        if (scan.mbtiles.isEmpty()) {
            return;
        }
        if (activeMap != null && activeMap.isOpen() && activeMap.getFile().exists()) {
            return;
        }
        String lastPath = prefs.getString(KEY_LAST_MAP, "");
        File chosen = scan.mbtiles.get(0).file;
        for (int i = 0; i < scan.mbtiles.size(); i++) {
            if (scan.mbtiles.get(i).file.getAbsolutePath().equals(lastPath)) {
                chosen = scan.mbtiles.get(i).file;
                break;
            }
        }
        openMapPack(chosen, !vehicleState.hasPosition());
    }

    private void openMapPack(File file, boolean jumpToCenter) {
        MbtilesReader next = MbtilesReader.open(file);
        if (next == null) {
            showToast(I18n.t("No se pudo abrir ", "Failed to open ") + file.getName());
            return;
        }
        MbtilesReader prev = activeMap;
        activeMap = next;
        mapView.setMapReader(next);
        if (prev != null) {
            prev.close();
        }
        if (vehicleState.isDemoMode() && next.hasCenter) {
            vehicleState.setDemoCenter(next.centerLat, next.centerLon);
        }
        if (jumpToCenter && next.hasCenter) {
            mapView.setFollowGps(false);
            mapView.centerOn(next.centerLat, next.centerLon, next.centerZoom);
        }
        savePrefs();
        renderMapsList();
        updateAllHud();
        showToast(I18n.t("Mapa: ", "Map: ") + next.name
                + (next.isVector ? " [VEC]" : "")
                + " (Z" + next.minZoom + "-" + next.maxZoom + ")");
    }

    private void closeActiveMap() {
        MbtilesReader prev = activeMap;
        activeMap = null;
        mapView.setMapReader(null);
        if (prev != null) {
            prev.close();
        }
    }

    private void runSearchAsync() {
        final String query = etSearch.getText() != null ? etSearch.getText().toString() : "";
        final String cat = searchCategory;
        final double refLat = vehicleState.hasPosition() ? vehicleState.getEffectiveLat() : mapView.getCenterLat();
        final double refLon = vehicleState.hasPosition() ? vehicleState.getEffectiveLon() : mapView.getCenterLon();
        final MbtilesReader mapRef = activeMap;
        final List<File> poiFiles = new ArrayList<File>(lastScan.poiDbs);

        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<PoiDatabase.PoiItem> results = PoiDatabase.search(
                        query, cat, refLat, refLon, mapRef, poiFiles, 40);
                uiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        renderSearchResults(results);
                    }
                });
            }
        }, "OpenIT5-Search").start();
    }

    private void renderSearchResults(List<PoiDatabase.PoiItem> items) {
        searchResultsBox.removeAllViews();
        if (items.isEmpty()) {
            searchResultsBox.addView(makeEmptyLabel(I18n.t("Sin resultados.", "No results found.")));
            return;
        }
        for (int i = 0; i < items.size(); i++) {
            final PoiDatabase.PoiItem p = items.get(i);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackgroundColor(Color.rgb(14, 22, 34));
            card.setPadding(8, 7, 8, 7);
            card.setClickable(true);
            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    toggleDrawer(false, currentDrawerTab);
                    mapView.setFollowGps(false);
                    double z = p.category.equals(PoiDatabase.CAT_CITY) ? 12.0 : 15.0;
                    mapView.centerOn(p.lat, p.lon, z);
                    showPinBar(p.lat, p.lon, p.name);
                }
            });

            LinearLayout txtCol = new LinearLayout(this);
            txtCol.setOrientation(LinearLayout.VERTICAL);

            TextView title = new TextView(this);
            title.setText(p.name);
            title.setTextSize(12.5f);
            title.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            title.setTextColor(Color.rgb(240, 246, 252));
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.END);
            txtCol.addView(title);

            TextView sub = new TextView(this);
            String extra = p.extra.length() > 0 ? (" · " + p.extra) : "";
            sub.setText(PoiDatabase.categoryLabel(p.category) + " [" + p.source + "]" + extra);
            sub.setTextSize(10f);
            sub.setTextColor(Color.rgb(138, 166, 194));
            sub.setSingleLine(true);
            sub.setEllipsize(TextUtils.TruncateAt.END);
            txtCol.addView(sub);

            card.addView(txtCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));

            TextView dist = new TextView(this);
            dist.setText(GeoMath.formatDistance(p.distanceMeters, useMiles) + "\n" + GeoMath.bearingToCardinal(p.bearingDeg));
            dist.setTextSize(10.5f);
            dist.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            dist.setTextColor(COL_CYAN);
            dist.setGravity(Gravity.RIGHT);
            dist.setPadding(6, 0, 0, 0);
            card.addView(dist, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, 5);
            searchResultsBox.addView(card, lp);
        }
    }

    private void renderFavoritesList() {
        favListBox.removeAllViews();
        List<WaypointStore.Waypoint> list = waypointStore.getAll();
        if (list.isEmpty()) {
            favListBox.addView(makeEmptyLabel(I18n.t(
                    "Sin favoritos aún.\nMantén pulsado el mapa o toca ★.",
                    "No favorites yet.\nLong-press the map or tap ★.")));
            return;
        }
        double refLat = vehicleState.hasPosition() ? vehicleState.getEffectiveLat() : mapView.getCenterLat();
        double refLon = vehicleState.hasPosition() ? vehicleState.getEffectiveLon() : mapView.getCenterLon();

        for (int i = 0; i < list.size(); i++) {
            final WaypointStore.Waypoint w = list.get(i);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundColor(Color.rgb(14, 22, 34));
            card.setPadding(8, 7, 8, 7);

            TextView title = new TextView(this);
            title.setText(w.name);
            title.setTextSize(12.5f);
            title.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            title.setTextColor(Color.rgb(240, 246, 252));
            title.setSingleLine(true);
            card.addView(title);

            double d = GeoMath.distanceMeters(refLat, refLon, w.lat, w.lon);
            TextView sub = new TextView(this);
            sub.setText(GeoMath.formatDistance(d, useMiles) + " · " + GeoMath.formatCoord(w.lat, w.lon));
            sub.setTextSize(10f);
            sub.setTypeface(Typeface.MONOSPACE);
            sub.setTextColor(Color.rgb(140, 170, 196));
            sub.setPadding(0, 1, 0, 4);
            card.addView(sub);

            LinearLayout btns = new LinearLayout(this);
            btns.setOrientation(LinearLayout.HORIZONTAL);

            Button bGuide = makeActionBtn(I18n.t("IR", "GUIDE"), COL_COPPER, Color.WHITE);
            bGuide.setTextSize(10.5f);
            bGuide.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setTarget(w.lat, w.lon, w.name);
                    toggleDrawer(false, currentDrawerTab);
                }
            });
            LinearLayout.LayoutParams bl1 = new LinearLayout.LayoutParams(0, 32, 1.0f);
            bl1.setMargins(0, 0, 3, 0);
            btns.addView(bGuide, bl1);

            Button bView = makeActionBtn(I18n.t("VER", "VIEW"), Color.rgb(22, 64, 92), Color.WHITE);
            bView.setTextSize(10.5f);
            bView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    mapView.setFollowGps(false);
                    mapView.centerOn(w.lat, w.lon, 15.0);
                    toggleDrawer(false, currentDrawerTab);
                    showPinBar(w.lat, w.lon, w.name);
                }
            });
            LinearLayout.LayoutParams bl2 = new LinearLayout.LayoutParams(0, 32, 1.0f);
            bl2.setMargins(3, 0, 3, 0);
            btns.addView(bView, bl2);

            Button bDel = makeActionBtn(I18n.t("BORRAR", "DEL"), Color.rgb(86, 30, 34), Color.WHITE);
            bDel.setTextSize(10.5f);
            bDel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    waypointStore.remove(w.id);
                    mapView.setWaypoints(waypointStore.getAll());
                    renderFavoritesList();
                }
            });
            LinearLayout.LayoutParams bl3 = new LinearLayout.LayoutParams(0, 32, 1.0f);
            bl3.setMargins(3, 0, 0, 0);
            btns.addView(bDel, bl3);

            card.addView(btns, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, 6);
            favListBox.addView(card, lp);
        }
    }

    private void renderGpxList() {
        gpxListBox.removeAllViews();
        if (gpxTracks.isEmpty()) {
            gpxListBox.addView(makeEmptyLabel(I18n.t(
                    "Sin rutas .gpx.\nCopia archivos a USB:/openit5_maps/gpx/",
                    "No .gpx tracks.\nCopy files to USB:/openit5_maps/gpx/")));
            return;
        }
        for (int i = 0; i < gpxTracks.size(); i++) {
            final GpxManager.GpxTrack t = gpxTracks.get(i);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundColor(Color.rgb(14, 22, 34));
            card.setPadding(8, 7, 8, 7);

            LinearLayout titleRow = new LinearLayout(this);
            titleRow.setOrientation(LinearLayout.HORIZONTAL);
            titleRow.setGravity(Gravity.CENTER_VERTICAL);

            View swatch = new View(this);
            swatch.setBackgroundColor(t.color);
            LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(10, 10);
            swLp.setMargins(0, 0, 6, 0);
            titleRow.addView(swatch, swLp);

            TextView title = new TextView(this);
            title.setText(t.name + (t.isLocal ? " [LOCAL]" : " [USB]"));
            title.setTextSize(12f);
            title.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            title.setTextColor(Color.rgb(240, 246, 252));
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.END);
            titleRow.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
            card.addView(titleRow);

            TextView sub = new TextView(this);
            sub.setText(GeoMath.formatDistance(t.distanceM, useMiles) + " · " + t.count + " pts");
            sub.setTextSize(10f);
            sub.setTypeface(Typeface.MONOSPACE);
            sub.setTextColor(Color.rgb(142, 170, 196));
            sub.setPadding(0, 1, 0, 4);
            card.addView(sub);

            LinearLayout btns = new LinearLayout(this);
            btns.setOrientation(LinearLayout.HORIZONTAL);

            Button bShow = makeActionBtn(
                    t.visible ? I18n.t("OCULTAR", "HIDE") : I18n.t("MOSTRAR", "SHOW"),
                    t.visible ? Color.rgb(26, 98, 72) : Color.rgb(28, 42, 58),
                    Color.WHITE);
            bShow.setTextSize(10.5f);
            bShow.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    t.visible = !t.visible;
                    mapView.invalidate();
                    renderGpxList();
                }
            });
            LinearLayout.LayoutParams bl1 = new LinearLayout.LayoutParams(0, 32, 1.0f);
            bl1.setMargins(0, 0, 3, 0);
            btns.addView(bShow, bl1);

            Button bFit = makeActionBtn(I18n.t("ENFOCAR", "FIT"), Color.rgb(22, 64, 92), Color.WHITE);
            bFit.setTextSize(10.5f);
            bFit.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    t.visible = true;
                    mapView.fitBounds(t.minLat, t.maxLat, t.minLon, t.maxLon);
                    toggleDrawer(false, currentDrawerTab);
                }
            });
            LinearLayout.LayoutParams bl2 = new LinearLayout.LayoutParams(0, 32, 1.0f);
            bl2.setMargins(3, 0, 3, 0);
            btns.addView(bFit, bl2);

            if (t.isLocal) {
                Button bDel = makeActionBtn(I18n.t("BORRAR", "DEL"), Color.rgb(86, 30, 34), Color.WHITE);
                bDel.setTextSize(10.5f);
                bDel.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (t.file.delete()) {
                            gpxTracks.remove(t);
                            mapView.invalidate();
                            renderGpxList();
                        }
                    }
                });
                LinearLayout.LayoutParams bl3 = new LinearLayout.LayoutParams(0, 32, 0.9f);
                bl3.setMargins(3, 0, 0, 0);
                btns.addView(bDel, bl3);
            }

            card.addView(btns, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, 6);
            gpxListBox.addView(card, lp);
        }
    }

    private void renderMapsList() {
        mapsListBox.removeAllViews();
        if (lastScan.mbtiles.isEmpty()) {
            mapsListBox.addView(makeEmptyLabel(I18n.t(
                    "No se encontraron archivos .mbtiles en USB.\nCopia tus mapas a /openit5_maps/ en FAT32.",
                    "No .mbtiles files found on USB.\nCopy map packs to /openit5_maps/ on FAT32.")));
            return;
        }
        String activePath = activeMap != null ? activeMap.getPath() : "";
        for (int i = 0; i < lastScan.mbtiles.size(); i++) {
            final UsbMapScanner.MapPackInfo mp = lastScan.mbtiles.get(i);
            final boolean isActive = mp.file.getAbsolutePath().equals(activePath);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackgroundColor(isActive ? Color.rgb(18, 42, 60) : Color.rgb(14, 22, 34));
            card.setPadding(8, 8, 8, 8);
            card.setClickable(true);
            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openMapPack(mp.file, !vehicleState.hasPosition());
                }
            });

            LinearLayout txtCol = new LinearLayout(this);
            txtCol.setOrientation(LinearLayout.VERTICAL);

            TextView title = new TextView(this);
            title.setText((isActive ? "* " : "") + mp.displayName);
            title.setTextSize(12.5f);
            title.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            title.setTextColor(isActive ? COL_CYAN : Color.rgb(240, 246, 252));
            title.setSingleLine(true);
            txtCol.addView(title);

            float mb = mp.sizeBytes / (1024f * 1024f);
            String extra = isActive && activeMap != null
                    ? ((activeMap.isVector ? " [VEC]" : " [RAS]")
                            + " · Z" + activeMap.minZoom + "-" + activeMap.maxZoom
                            + (activeMap.hasPoisTable ? " · POIs" : ""))
                    : "";
            TextView sub = new TextView(this);
            sub.setText(String.format(Locale.US, "%.1f MB%s · %s", mb, extra, mp.mountRoot));
            sub.setTextSize(10f);
            sub.setTypeface(Typeface.MONOSPACE);
            sub.setTextColor(Color.rgb(142, 170, 196));
            sub.setSingleLine(true);
            txtCol.addView(sub);

            card.addView(txtCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, 5);
            mapsListBox.addView(card, lp);
        }
    }

    private TextView makeEmptyLabel(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(11.5f);
        tv.setTextColor(Color.rgb(146, 170, 194));
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(12, 20, 12, 20);
        return tv;
    }

    private void updateDiagnostics() {
        StringBuilder sb = new StringBuilder();
        sb.append(lastScan.diagnostics).append("\n");
        sb.append("GPS: ").append(vehicleState.gpsProviderUsed)
                .append(" (fixes=").append(vehicleState.gpsFixCount).append(")\n");
        sb.append("CAN: ").append(vehicleState.canActiveCount).append(" active signals");
        if (activeMap != null) {
            sb.append("\nMap: ").append(activeMap.getPath());
        }
        tvDiag.setText(sb.toString());
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null && etSearch != null) {
                imm.hideSoftInputFromWindow(etSearch.getWindowToken(), 0);
            }
        } catch (Throwable ignored) {}
    }

    private void showToast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private void syncUiNightMode(Configuration cfg) {
        if (cfg == null) return;
        int mode = cfg.uiMode & Configuration.UI_MODE_NIGHT_MASK;
        if (mode == Configuration.UI_MODE_NIGHT_YES) vehicleState.uiNightMode = 2;
        else if (mode == Configuration.UI_MODE_NIGHT_NO) vehicleState.uiNightMode = 1;
        else vehicleState.uiNightMode = 0;
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        syncUiNightMode(newConfig);
        if (I18n.sync(this)) {
            refreshLanguage();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        I18n.sync(this);
        syncUiNightMode(getResources() != null ? getResources().getConfiguration() : null);
        registerCanSensors();
        registerIviLocation();
        if (!mediaReceiverRegistered) {
            try {
                IntentFilter f = new IntentFilter();
                f.addAction(Intent.ACTION_MEDIA_MOUNTED);
                f.addAction(Intent.ACTION_MEDIA_UNMOUNTED);
                f.addAction(Intent.ACTION_MEDIA_EJECT);
                f.addDataScheme("file");
                registerReceiver(mediaReceiver, f);
                mediaReceiverRegistered = true;
            } catch (Throwable ignored) {}
        }
        uiHandler.removeCallbacks(tickRunnable);
        uiHandler.post(tickRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        uiHandler.removeCallbacks(tickRunnable);
        savePrefs();
        if (mediaReceiverRegistered) {
            try { unregisterReceiver(mediaReceiver); } catch (Throwable ignored) {}
            mediaReceiverRegistered = false;
        }
        if (sensorManager != null) {
            try { sensorManager.unregisterListener(this); } catch (Throwable ignored) {}
        }
        if (locationManager != null) {
            try { locationManager.removeUpdates(this); } catch (Throwable ignored) {}
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mapView != null) {
            mapView.shutdown();
        }
        closeActiveMap();
    }

    @Override
    public void onBackPressed() {
        if (drawerOpen) {
            toggleDrawer(false, currentDrawerTab);
        } else if (hasPin) {
            hidePinBar();
        } else {
            super.onBackPressed();
        }
    }

    private void registerCanSensors() {
        if (sensorManager == null) return;
        int[] types = new int[] {
            VehicleState.TYPE_VEHICLE_SPEED,
            VehicleState.TYPE_DISTANCE_TO_EMPTY,
            VehicleState.TYPE_GEAR_POSITION,
            VehicleState.TYPE_STEERING_ANGLE,
            VehicleState.TYPE_ILLUMI,
            VehicleState.TYPE_FUEL_LOW,
            VehicleState.TYPE_IOP_ILL
        };
        for (int i = 0; i < types.length; i++) {
            try {
                Sensor s = sensorManager.getDefaultSensor(types[i]);
                if (s != null) {
                    int rate = (types[i] == VehicleState.TYPE_VEHICLE_SPEED || types[i] == VehicleState.TYPE_STEERING_ANGLE)
                            ? SensorManager.SENSOR_DELAY_GAME
                            : SensorManager.SENSOR_DELAY_NORMAL;
                    sensorManager.registerListener(this, s, rate);
                }
            } catch (Throwable ignored) {}
        }
    }

    private void registerIviLocation() {
        if (locationManager == null) return;
        vehicleState.resetGpsDerivative();
        try {
            List<String> providers = locationManager.getAllProviders();
            vehicleState.gpsAllProviders = (providers != null) ? providers.toString() : "[]";
            String chosen = null;
            if (providers != null && providers.contains("ivi")) {
                chosen = "ivi";
            } else if (providers != null && providers.contains(LocationManager.GPS_PROVIDER)) {
                chosen = LocationManager.GPS_PROVIDER;
            }
            if (chosen != null) {
                vehicleState.gpsProviderUsed = chosen;
                locationManager.requestLocationUpdates(chosen, 500L, 0f, this);
                Location last = locationManager.getLastKnownLocation(chosen);
                if (last != null) {
                    vehicleState.applyLocation(last, true);
                }
            } else {
                vehicleState.gpsProviderUsed = "unavailable";
            }
        } catch (Throwable t) {
            vehicleState.gpsProviderUsed = "err";
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.sensor == null || event.values == null || event.values.length == 0) return;
        vehicleState.onCanEvent(event.sensor.getType(), event.values[0]);
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    @Override
    public void onLocationChanged(Location loc) {
        vehicleState.applyLocation(loc, false);
    }

    @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
    @Override public void onProviderEnabled(String provider) {}
    @Override public void onProviderDisabled(String provider) {}

    // MapInteractionListener
    @Override
    public void onMapLongPress(double lat, double lon) {
        showPinBar(lat, lon, "");
    }

    @Override
    public void onFollowChanged(boolean following) {
        updateRecenterStyle();
    }

    @Override
    public void onZoomChanged(double zoom) {
        tvZoomBadge.setText(String.format(Locale.US, "Z%.0f", zoom));
    }

    /** Crisp rotated navigation arrow drawn inside the top-center guidance pill. */
    private static final class GuidanceArrowView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path arrow = new Path();
        private float angleDeg = 0f;
        private int color = COL_COPPER;

        GuidanceArrowView(Context ctx) {
            super(ctx);
            paint.setStyle(Paint.Style.FILL);
            arrow.moveTo(0f, -11f);
            arrow.lineTo(-8f, 9f);
            arrow.lineTo(0f, 4.5f);
            arrow.lineTo(8f, 9f);
            arrow.close();
        }

        void setAngleAndColor(float deg, int col) {
            if (Math.abs(this.angleDeg - deg) > 0.5f || this.color != col) {
                this.angleDeg = deg;
                this.color = col;
                invalidate();
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float cx = getWidth() * 0.5f;
            float cy = getHeight() * 0.5f;
            paint.setColor(color);
            if (color == COL_RED) {
                canvas.drawCircle(cx, cy, 7f, paint);
                return;
            }
            canvas.save();
            canvas.translate(cx, cy);
            canvas.rotate(angleDeg);
            canvas.drawPath(arrow, paint);
            canvas.restore();
        }
    }
}
