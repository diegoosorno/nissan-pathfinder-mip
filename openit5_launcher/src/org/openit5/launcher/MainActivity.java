package org.openit5.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * OpenIT5 Launcher v1.0 — Safe, reversible cockpit launcher for Nissan/Infiniti IT Gen 5 (API 10).
 *
 * Features:
 *  - Top bar: Vehicle clock, live CAN speed, TPMS status, Fuel Low badge, Companion BT dot, Home Config.
 *  - Left cockpit column: Now Playing mini-widget (:8088/api/media) + Vehicle Telemetry card.
 *  - Right app deck: 3 tabs (OPENIT5 | OEM / AUTO | ALL APPS) with 3x2 paged grid & long-press pinning.
 *  - Bottom dock: DASH | MAPS | MEDIA | STORE | APP GARAGE (1-tap return to OEM launcher).
 *  - .HomeAlias is disabled by default and toggled explicitly inside Home Config.
 */
public final class MainActivity extends Activity implements SensorEventListener {

    private static final int TAB_OPENIT5 = 0;
    private static final int TAB_OEM     = 1;
    private static final int TAB_ALL     = 2;
    private static final int PAGE_SIZE   = 6; // 3 cols x 2 rows

    // CAN sensor types
    private static final int TYPE_COOLANT  = 14;
    private static final int TYPE_SPEED    = 17;
    private static final int TYPE_DTE      = 18;
    private static final int TYPE_GEAR     = 22;
    private static final int TYPE_ILLUMI   = 27;
    private static final int TYPE_LOW_TIRE = 35;
    private static final int TYPE_TPMS_FR  = 36;
    private static final int TYPE_TPMS_FL  = 37;
    private static final int TYPE_TPMS_RR  = 38;
    private static final int TYPE_TPMS_RL  = 39;
    private static final int TYPE_FUEL_LOW = 44;

    private static final int[] CAN_TYPES = new int[]{
        TYPE_COOLANT, TYPE_SPEED, TYPE_DTE, TYPE_GEAR, TYPE_ILLUMI,
        TYPE_LOW_TIRE, TYPE_TPMS_FR, TYPE_TPMS_FL, TYPE_TPMS_RR, TYPE_TPMS_RL, TYPE_FUEL_LOW
    };

    private static final String BASE_URL = "http://192.168.0.3:8088";

    private Handler uiHandler;
    private ExecutorService netPool;
    private SensorManager sensorManager;

    private boolean active = false;
    private boolean nightDim = false;
    private boolean pkgReceiverRegistered = false;

    // Live CAN state
    private boolean hasSpeed, hasCoolant, hasDte, hasGear, hasFuelLow;
    private float speedKmh, coolantC, dteKm;
    private int gearRaw, lowTireMask;
    private float tpmsFl = -1f, tpmsFr = -1f, tpmsRl = -1f, tpmsRr = -1f;
    private boolean fuelLow = false;

    // Media mini-widget state
    private boolean btConnected = false;
    private boolean mediaPlaying = false;
    private String mediaTitle = "";
    private String mediaArtist = "";
    private boolean mediaPollInFlight = false;

    // Apps state
    private int currentTab = TAB_OPENIT5;
    private int currentPage = 0;
    private List<AppDiscovery.AppItem> allApps = new ArrayList<AppDiscovery.AppItem>();
    private List<AppDiscovery.AppItem> ecoApps = new ArrayList<AppDiscovery.AppItem>();

    // Dynamic UI references
    private LinearLayout rootLayout;
    private LinearLayout topBar;
    private LinearLayout leftCol;
    private LinearLayout dockBar;
    private TextView tvClock;
    private TextView tvSpeed;
    private TextView tvTpmsBadge;
    private TextView tvFuelBadge;
    private View btDot;
    private TextView btnHomeCfg;

    private LinearLayout mediaCard;
    private TextView tvMediaTitle;
    private TextView tvMediaArtist;
    private TextView btnMediaPlay;

    private LinearLayout telemCard;
    private TextView tvGear;
    private TextView tvCoolant;
    private TextView tvDte;
    private TextView tvTpmsMin;

    private final TextView[] tabBtns = new TextView[3];
    private LinearLayout gridHost;
    private TextView btnPrevPage;
    private TextView btnNextPage;
    private TextView tvPageInfo;

    private final BroadcastReceiver pkgReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            reloadApps();
        }
    };

    private final Runnable clockAndCanTask = new Runnable() {
        @Override
        public void run() {
            if (!active) return;
            updateTelemetryViews();
            uiHandler.postDelayed(this, 1500L);
        }
    };

    private final Runnable mediaPollTask = new Runnable() {
        @Override
        public void run() {
            if (!active) return;
            pollMediaMini();
            uiHandler.postDelayed(this, 4000L);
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
        uiHandler = new Handler(Looper.getMainLooper());
        netPool = Executors.newSingleThreadExecutor();
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);

        buildUi();
        reloadApps();
        updateTelemetryViews();
        updateMediaWidget();
        OemBridge.notifyHomeReady(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        I18n.sync(this);
        active = true;
        registerCanSensors();
        registerPkgReceiver();
        reloadApps();
        OemBridge.notifyHomeReady(this);

        uiHandler.removeCallbacks(clockAndCanTask);
        uiHandler.removeCallbacks(mediaPollTask);
        uiHandler.post(clockAndCanTask);
        uiHandler.post(mediaPollTask);
    }

    @Override
    protected void onPause() {
        super.onPause();
        active = false;
        uiHandler.removeCallbacks(clockAndCanTask);
        uiHandler.removeCallbacks(mediaPollTask);
        if (sensorManager != null) {
            try { sensorManager.unregisterListener(this); } catch (Exception ignored) {}
        }
        if (pkgReceiverRegistered) {
            try { unregisterReceiver(pkgReceiver); } catch (Exception ignored) {}
            pkgReceiverRegistered = false;
        }
    }

    @Override
    protected void onDestroy() {
        if (netPool != null) {
            netPool.shutdownNow();
            netPool = null;
        }
        super.onDestroy();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        I18n.sync(this);
        applyTheme();
        renderGrid();
    }

    // Palette helpers with CAN night dimming
    private int cBg()     { return nightDim ? 0xFF040609 : 0xFF05070B; }
    private int cBar()    { return nightDim ? 0xFF070A0F : 0xFF090E16; }
    private int cCard()   { return nightDim ? 0xFF0B1018 : 0xFF101824; }
    private int cLine()   { return nightDim ? 0xFF182430 : 0xFF223346; }
    private int cCyan()   { return nightDim ? 0xFF0084AA : 0xFF38D4FF; }
    private int cCopper() { return nightDim ? 0xFFB05F26 : 0xFFE87E3A; }
    private int cJade()   { return nightDim ? 0xFF208E65 : 0xFF34D399; }
    private int cRed()    { return nightDim ? 0xFFB03434 : 0xFFF87171; }
    private int cText()   { return nightDim ? 0xFFB8C7D6 : 0xFFF1F5F9; }
    private int cMuted()  { return nightDim ? 0xFF607488 : 0xFF8AA0B5; }

    private void buildUi() {
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);

        // ── Top Status Bar (50px) ───────────────────────────────────────────
        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(14, 0, 12, 0);

        tvClock = new TextView(this);
        tvClock.setTextSize(20f);
        tvClock.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        topBar.addView(tvClock);

        tvSpeed = makeBadge(12, 0);
        topBar.addView(tvSpeed);

        tvTpmsBadge = makeBadge(10, 0);
        topBar.addView(tvTpmsBadge);

        tvFuelBadge = makeBadge(10, 0);
        tvFuelBadge.setVisibility(View.GONE);
        topBar.addView(tvFuelBadge);

        View topSpacer = new View(this);
        topBar.addView(topSpacer, new LinearLayout.LayoutParams(0, 1, 1f));

        btDot = new View(this);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(10, 10);
        dotLp.rightMargin = 10;
        topBar.addView(btDot, dotLp);

        btnHomeCfg = new TextView(this);
        btnHomeCfg.setText("HOME / CFG");
        btnHomeCfg.setTextSize(12f);
        btnHomeCfg.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        btnHomeCfg.setGravity(Gravity.CENTER);
        btnHomeCfg.setPadding(14, 8, 14, 8);
        btnHomeCfg.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showHomeConfigDialog();
            }
        });
        topBar.addView(btnHomeCfg);

        rootLayout.addView(topBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 50));

        // Subtle horizon accent line
        View topLine = new View(this);
        GradientDrawable grad = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xFF38D4FF, 0xFFE87E3A, 0x00000000});
        topLine.setBackgroundDrawable(grad);
        rootLayout.addView(topLine, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 2));

        // ── Middle Cockpit Split ────────────────────────────────────────────
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.HORIZONTAL);
        mid.setPadding(10, 10, 10, 10);

        // Left Cockpit Column (220px)
        leftCol = new LinearLayout(this);
        leftCol.setOrientation(LinearLayout.VERTICAL);

        // Media Mini-Widget
        mediaCard = new LinearLayout(this);
        mediaCard.setOrientation(LinearLayout.VERTICAL);
        mediaCard.setPadding(12, 10, 12, 10);
        mediaCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AppDiscovery.launchByPackage(MainActivity.this, "org.openit5.media", "OpenIT5 Now Playing");
            }
        });

        TextView tvMediaHdr = new TextView(this);
        tvMediaHdr.setText("NOW PLAYING");
        tvMediaHdr.setTextSize(10f);
        tvMediaHdr.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvMediaHdr.setTextColor(cCopper());
        mediaCard.addView(tvMediaHdr);

        tvMediaTitle = new TextView(this);
        tvMediaTitle.setTextSize(15f);
        tvMediaTitle.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        tvMediaTitle.setSingleLine(true);
        tvMediaTitle.setEllipsize(TextUtils.TruncateAt.END);
        tvMediaTitle.setPadding(0, 6, 0, 2);
        mediaCard.addView(tvMediaTitle);

        tvMediaArtist = new TextView(this);
        tvMediaArtist.setTextSize(12f);
        tvMediaArtist.setSingleLine(true);
        tvMediaArtist.setEllipsize(TextUtils.TruncateAt.END);
        tvMediaArtist.setPadding(0, 0, 0, 10);
        mediaCard.addView(tvMediaArtist);

        LinearLayout mediaBtns = new LinearLayout(this);
        mediaBtns.setOrientation(LinearLayout.HORIZONTAL);
        btnMediaPlay = makeMiniBtn("PLAY");
        btnMediaPlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendQuickMediaCmd("play_pause");
            }
        });
        mediaBtns.addView(btnMediaPlay, new LinearLayout.LayoutParams(0, 42, 1f));

        View mGap = new View(this);
        mediaBtns.addView(mGap, new LinearLayout.LayoutParams(8, 1));

        TextView btnMediaNext = makeMiniBtn("NEXT ›");
        btnMediaNext.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendQuickMediaCmd("next");
            }
        });
        mediaBtns.addView(btnMediaNext, new LinearLayout.LayoutParams(0, 42, 1f));
        mediaCard.addView(mediaBtns);

        LinearLayout.LayoutParams mcLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        mcLp.bottomMargin = 10;
        leftCol.addView(mediaCard, mcLp);

        // Vehicle Telemetry Mini-Card
        telemCard = new LinearLayout(this);
        telemCard.setOrientation(LinearLayout.VERTICAL);
        telemCard.setPadding(12, 10, 12, 10);
        telemCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AppDiscovery.launchByPackage(MainActivity.this, "com.pathfinder.dashboardr52", "OpenIT5 Dash");
            }
        });

        TextView tvTelemHdr = new TextView(this);
        tvTelemHdr.setText(I18n.t("TELEMETRÍA CAN", "CAN TELEMETRY"));
        tvTelemHdr.setTextSize(10f);
        tvTelemHdr.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvTelemHdr.setTextColor(cCyan());
        telemCard.addView(tvTelemHdr);

        LinearLayout rowA = new LinearLayout(this);
        rowA.setOrientation(LinearLayout.HORIZONTAL);
        rowA.setPadding(0, 8, 0, 6);
        tvGear = makeTelemMetric(rowA, I18n.t("MARCHA", "GEAR"), "--");
        tvCoolant = makeTelemMetric(rowA, I18n.t("REFRIG.", "COOLANT"), "--");
        telemCard.addView(rowA);

        LinearLayout rowB = new LinearLayout(this);
        rowB.setOrientation(LinearLayout.HORIZONTAL);
        tvDte = makeTelemMetric(rowB, "DTE", "--");
        tvTpmsMin = makeTelemMetric(rowB, "TPMS MIN", "--");
        telemCard.addView(rowB);

        leftCol.addView(telemCard, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout.LayoutParams leftLp = new LinearLayout.LayoutParams(220, ViewGroup.LayoutParams.MATCH_PARENT);
        leftLp.rightMargin = 10;
        mid.addView(leftCol, leftLp);

        // ── Right App Deck ──────────────────────────────────────────────────
        LinearLayout rightCol = new LinearLayout(this);
        rightCol.setOrientation(LinearLayout.VERTICAL);

        // Tabs row
        LinearLayout tabRow = new LinearLayout(this);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] tabNames = {"OPENIT5", "OEM / AUTO", I18n.t("TODAS", "ALL APPS")};
        for (int i = 0; i < 3; i++) {
            final int tabIdx = i;
            TextView tv = new TextView(this);
            tv.setText(tabNames[i]);
            tv.setTextSize(12.5f);
            tv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            tv.setGravity(Gravity.CENTER);
            tv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    currentTab = tabIdx;
                    currentPage = 0;
                    applyTheme();
                    renderGrid();
                }
            });
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, 42, 1f);
            if (i < 2) tlp.rightMargin = 8;
            tabRow.addView(tv, tlp);
            tabBtns[i] = tv;
        }
        LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        trLp.bottomMargin = 8;
        rightCol.addView(tabRow, trLp);

        // 3x2 grid host
        gridHost = new LinearLayout(this);
        gridHost.setOrientation(LinearLayout.VERTICAL);
        rightCol.addView(gridHost, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Pagination row
        LinearLayout pageRow = new LinearLayout(this);
        pageRow.setOrientation(LinearLayout.HORIZONTAL);
        pageRow.setGravity(Gravity.CENTER_VERTICAL);
        pageRow.setPadding(0, 6, 0, 0);

        btnPrevPage = makeMiniBtn("◀  " + I18n.t("ANT", "PREV"));
        btnPrevPage.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (currentPage > 0) {
                    currentPage--;
                    renderGrid();
                }
            }
        });
        pageRow.addView(btnPrevPage, new LinearLayout.LayoutParams(120, 42));

        tvPageInfo = new TextView(this);
        tvPageInfo.setGravity(Gravity.CENTER);
        tvPageInfo.setTextSize(12f);
        tvPageInfo.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        pageRow.addView(tvPageInfo, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        btnNextPage = makeMiniBtn(I18n.t("SIG", "NEXT") + "  ▶");
        btnNextPage.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int maxPages = getPageCount();
                if (currentPage + 1 < maxPages) {
                    currentPage++;
                    renderGrid();
                }
            }
        });
        pageRow.addView(btnNextPage, new LinearLayout.LayoutParams(120, 42));
        rightCol.addView(pageRow);

        mid.addView(rightCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        rootLayout.addView(mid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // ── Bottom Quick Dock (60px) ────────────────────────────────────────
        dockBar = new LinearLayout(this);
        dockBar.setOrientation(LinearLayout.HORIZONTAL);
        dockBar.setPadding(10, 8, 10, 8);

        addDockButton("DASH", 0xFF38D4FF, new View.OnClickListener() {
            @Override public void onClick(View v) {
                AppDiscovery.launchByPackage(MainActivity.this, "com.pathfinder.dashboardr52", "OpenIT5 Dash");
            }
        });
        addDockButton("MAPS", 0xFF34D399, new View.OnClickListener() {
            @Override public void onClick(View v) {
                AppDiscovery.launchByPackage(MainActivity.this, "org.openit5.maps", "OpenIT5 Maps");
            }
        });
        addDockButton("MEDIA", 0xFFE87E3A, new View.OnClickListener() {
            @Override public void onClick(View v) {
                AppDiscovery.launchByPackage(MainActivity.this, "org.openit5.media", "OpenIT5 Now Playing");
            }
        });
        addDockButton("STORE", 0xFF38D4FF, new View.OnClickListener() {
            @Override public void onClick(View v) {
                AppDiscovery.launchByPackage(MainActivity.this, "org.openit5.store", "OpenIT5 Store");
            }
        });
        addDockButton("APP GARAGE", 0xFFE87E3A, new View.OnClickListener() {
            @Override public void onClick(View v) {
                OemBridge.openOemAppGarage(MainActivity.this);
            }
        });

        rootLayout.addView(dockBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 60));

        setContentView(rootLayout);
        applyTheme();
    }

    private void addDockButton(String label, int borderCol, View.OnClickListener listener) {
        TextView btn = new TextView(this);
        btn.setText(label);
        btn.setTextSize(12.5f);
        btn.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        btn.setGravity(Gravity.CENTER);
        btn.setTextColor(cText());
        boolean isOem = "APP GARAGE".equals(label);
        btn.setBackgroundDrawable(makeBox(isOem ? 0xFF331D10 : cCard(), borderCol, 10, 1));
        btn.setOnClickListener(listener);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        if (dockBar.getChildCount() > 0) lp.leftMargin = 8;
        dockBar.addView(btn, lp);
    }

    private TextView makeBadge(int leftMargin, int rightMargin) {
        TextView tv = new TextView(this);
        tv.setTextSize(11.5f);
        tv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tv.setPadding(10, 4, 10, 4);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = leftMargin;
        lp.rightMargin = rightMargin;
        tv.setLayoutParams(lp);
        return tv;
    }

    private TextView makeMiniBtn(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12f);
        tv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(cText());
        tv.setBackgroundDrawable(makeBox(0xFF0A111A, cLine(), 8, 1));
        return tv;
    }

    private TextView makeTelemMetric(LinearLayout row, String label, String val) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        TextView lbl = new TextView(this);
        lbl.setText(label);
        lbl.setTextSize(9.5f);
        lbl.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        lbl.setTextColor(cMuted());
        box.addView(lbl);

        TextView v = new TextView(this);
        v.setText(val);
        v.setTextSize(19f);
        v.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        v.setTextColor(cText());
        box.addView(v);

        row.addView(box, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return v;
    }

    private void applyTheme() {
        rootLayout.setBackgroundColor(cBg());
        topBar.setBackgroundColor(cBar());
        dockBar.setBackgroundColor(cBar());
        tvClock.setTextColor(cText());
        btnHomeCfg.setTextColor(cText());
        btnHomeCfg.setBackgroundDrawable(makeBox(cCard(), cCopper(), 8, 1));
        mediaCard.setBackgroundDrawable(makeBox(cCard(), cLine(), 12, 1));
        telemCard.setBackgroundDrawable(makeBox(cCard(), cLine(), 12, 1));
        tvMediaTitle.setTextColor(cText());
        tvMediaArtist.setTextColor(cMuted());
        tvPageInfo.setTextColor(cMuted());

        for (int i = 0; i < 3; i++) {
            boolean sel = (currentTab == i);
            tabBtns[i].setTextColor(sel ? cText() : cMuted());
            tabBtns[i].setBackgroundDrawable(makeBox(
                    sel ? (i == TAB_OEM ? 0xFF3A2212 : 0xFF103242) : cCard(),
                    sel ? (i == TAB_OEM ? cCopper() : cCyan()) : cLine(),
                    9, 1));
        }
        updateBtDot();
    }

    private void updateBtDot() {
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(btConnected ? cJade() : cRed());
        btDot.setBackgroundDrawable(dot);
    }

    private void updateTelemetryViews() {
        tvClock.setText(OemBridge.getVehicleClockText());

        if (hasSpeed) {
            tvSpeed.setText(Math.round(speedKmh) + " km/h");
            tvSpeed.setTextColor(cCyan());
            tvSpeed.setBackgroundDrawable(makeBox(0xFF0A111A, cLine(), 7, 1));
        } else {
            tvSpeed.setText("-- km/h");
            tvSpeed.setTextColor(cMuted());
            tvSpeed.setBackgroundDrawable(makeBox(0xFF0A111A, cLine(), 7, 1));
        }

        float minPsi = getMinTpmsPsi();
        boolean tpmsBad = (lowTireMask != 0) || (minPsi > 0f && minPsi < 28f);
        if (minPsi > 0f) {
            tvTpmsBadge.setText(tpmsBad ? ("TPMS " + String.format(Locale.US, "%.0f", minPsi)) : "TPMS OK");
            tvTpmsBadge.setTextColor(tpmsBad ? cRed() : cJade());
            tvTpmsBadge.setBackgroundDrawable(makeBox(0xFF0A111A, tpmsBad ? cRed() : cLine(), 7, 1));
        } else {
            tvTpmsBadge.setText("TPMS --");
            tvTpmsBadge.setTextColor(cMuted());
            tvTpmsBadge.setBackgroundDrawable(makeBox(0xFF0A111A, cLine(), 7, 1));
        }

        if (hasFuelLow && fuelLow) {
            tvFuelBadge.setVisibility(View.VISIBLE);
            tvFuelBadge.setText(I18n.t("RESERVA", "LOW FUEL"));
            tvFuelBadge.setTextColor(cBg());
            tvFuelBadge.setBackgroundDrawable(makeBox(cCopper(), cCopper(), 7, 1));
        } else {
            tvFuelBadge.setVisibility(View.GONE);
        }

        tvGear.setText(hasGear ? formatGear(gearRaw) : "--");
        tvCoolant.setText(hasCoolant ? (Math.round(coolantC) + "°C") : "--");
        tvCoolant.setTextColor(hasCoolant && coolantC > 103f ? cRed() : cText());
        tvDte.setText((hasDte && dteKm < 6000f && !fuelLow) ? (Math.round(dteKm) + " km") : "--");
        tvTpmsMin.setText(minPsi > 0f ? String.format(Locale.US, "%.1f", minPsi) : "--");
        tvTpmsMin.setTextColor(tpmsBad ? cRed() : cJade());
    }

    private void updateMediaWidget() {
        updateBtDot();
        if (!btConnected) {
            tvMediaTitle.setText(I18n.t("Sin Companion BT", "No BT Companion"));
            tvMediaArtist.setText(I18n.t("Abre para vincular", "Tap to open player"));
            btnMediaPlay.setText("OPEN");
        } else if (mediaTitle.length() > 0) {
            tvMediaTitle.setText(mediaTitle);
            tvMediaArtist.setText(mediaArtist.length() > 0 ? mediaArtist : (mediaPlaying ? "Playing" : "Paused"));
            btnMediaPlay.setText(mediaPlaying ? "PAUSE" : "PLAY");
        } else {
            tvMediaTitle.setText(I18n.t("Sin música activa", "Nothing playing"));
            tvMediaArtist.setText(I18n.t("Toca para controles", "Tap for controls"));
            btnMediaPlay.setText("PLAY");
        }
    }

    private void reloadApps() {
        allApps = AppDiscovery.queryAllApps(this);
        ecoApps = AppDiscovery.filterEcosystemAndPinned(allApps);
        int maxPages = getPageCount();
        if (currentPage >= maxPages) currentPage = Math.max(0, maxPages - 1);
        renderGrid();
    }

    private int getActiveItemCount() {
        if (currentTab == TAB_OPENIT5) return ecoApps.size();
        if (currentTab == TAB_OEM) return OemBridge.OEM_SCREENS.length;
        return allApps.size();
    }

    private int getPageCount() {
        int n = getActiveItemCount();
        return Math.max(1, (n + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    private void renderGrid() {
        gridHost.removeAllViews();
        int total = getActiveItemCount();
        int pages = getPageCount();
        int start = currentPage * PAGE_SIZE;

        tvPageInfo.setText((currentPage + 1) + " / " + pages);
        btnPrevPage.setAlpha(currentPage > 0 ? 1f : 0.4f);
        btnNextPage.setAlpha(currentPage + 1 < pages ? 1f : 0.4f);

        if (total == 0) {
            TextView empty = new TextView(this);
            empty.setText(I18n.t("No hay apps aquí. Mantén pulsado una app en TODAS para fijarla.",
                    "No apps here. Long-press any app in ALL APPS to pin it."));
            empty.setTextColor(cMuted());
            empty.setTextSize(14f);
            empty.setGravity(Gravity.CENTER);
            gridHost.addView(empty, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            return;
        }

        for (int row = 0; row < 2; row++) {
            LinearLayout rowLl = new LinearLayout(this);
            rowLl.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            if (row == 0) rlp.bottomMargin = 8;

            for (int col = 0; col < 3; col++) {
                int idx = start + row * 3 + col;
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                if (col < 2) clp.rightMargin = 8;

                if (idx < total) {
                    View tile = (currentTab == TAB_OEM)
                            ? buildOemTile(OemBridge.OEM_SCREENS[idx])
                            : buildAppTile(currentTab == TAB_OPENIT5 ? ecoApps.get(idx) : allApps.get(idx));
                    rowLl.addView(tile, clp);
                } else {
                    View spacer = new View(this);
                    rowLl.addView(spacer, clp);
                }
            }
            gridHost.addView(rowLl, rlp);
        }
    }

    private View buildAppTile(final AppDiscovery.AppItem item) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(8, 10, 8, 8);
        card.setBackgroundDrawable(makeBox(cCard(), item.isPinned ? cCopper() : (item.isOpenIt5 ? cCyan() : cLine()), 12, 1));

        ImageView iv = new ImageView(this);
        if (item.icon != null) {
            iv.setImageDrawable(item.icon);
        } else {
            iv.setImageResource(android.R.drawable.sym_def_app_icon);
        }
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(52, 52);
        ilp.bottomMargin = 8;
        card.addView(iv, ilp);

        TextView tv = new TextView(this);
        tv.setText(item.label);
        tv.setTextColor(cText());
        tv.setTextSize(12.5f);
        tv.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setMaxLines(2);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        card.addView(tv);

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AppDiscovery.launchPackageOrItem(MainActivity.this, item);
            }
        });
        card.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                boolean pinned = AppDiscovery.togglePinned(MainActivity.this, item.packageName);
                Toast.makeText(MainActivity.this,
                        (pinned ? I18n.t("Fijada: ", "Pinned: ") : I18n.t("Desfijada: ", "Unpinned: ")) + item.label,
                        Toast.LENGTH_SHORT).show();
                reloadApps();
                return true;
            }
        });
        return card;
    }

    private View buildOemTile(final OemBridge.OemScreen screen) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(8, 10, 8, 8);
        card.setBackgroundDrawable(makeBox(cCard(), cCopper(), 12, 1));

        TextView badge = new TextView(this);
        badge.setText(screen.tag);
        badge.setTextSize(18f);
        badge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        badge.setGravity(Gravity.CENTER);
        badge.setTextColor(cCopper());
        badge.setBackgroundDrawable(makeBox(0xFF28170D, cCopper(), 10, 1));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(68, 48);
        blp.bottomMargin = 8;
        card.addView(badge, blp);

        TextView tv = new TextView(this);
        tv.setText(screen.getLabel());
        tv.setTextColor(cText());
        tv.setTextSize(12.5f);
        tv.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        card.addView(tv);

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                OemBridge.openNativeScreen(MainActivity.this, screen.id);
            }
        });
        return card;
    }

    private void showHomeConfigDialog() {
        final boolean aliasOn = OemBridge.isHomeAliasEnabled(this);
        final String defHome = OemBridge.getCurrentDefaultHomePackage(this);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(20, 16, 20, 16);
        box.setBackgroundColor(cCard());

        TextView info = new TextView(this);
        info.setTextColor(cText());
        info.setTextSize(13f);
        info.setLineSpacing(4f, 1f);
        info.setText(I18n.t(
                "Estado Modo Home (.HomeAlias): " + (aliasOn ? "ACTIVO" : "DESACTIVADO (seguro)")
                + "\nHome predeterminado actual: " + defHome
                + "\n\nPuedes probar OpenIT5 Launcher como Home sin riesgo. "
                + "El botón APP GARAGE del dock siempre te regresa al launcher original.",
                "Home Mode (.HomeAlias): " + (aliasOn ? "ENABLED" : "DISABLED (safe)")
                + "\nCurrent default Home: " + defHome
                + "\n\nYou can safely test OpenIT5 Launcher as Home. "
                + "The APP GARAGE dock button always returns to the OEM launcher."));
        box.addView(info);

        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle(I18n.t("OpenIT5 Launcher · Modo Home", "OpenIT5 Launcher · Home Mode"))
                .setView(box)
                .setNegativeButton(I18n.t("Cerrar", "Close"), null)
                .create();

        addDialogButton(box,
                aliasOn ? I18n.t("DESACTIVAR MODO HOME (SEGURO)", "DISABLE HOME MODE (SAFE)")
                        : I18n.t("ACTIVAR MODO HOME", "ENABLE HOME MODE"),
                aliasOn ? cCopper() : cJade(),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        OemBridge.setHomeAliasEnabled(MainActivity.this, !aliasOn);
                        dlg.dismiss();
                        showHomeConfigDialog();
                    }
                });

        addDialogButton(box,
                I18n.t("ELEGIR LAUNCHER PREDETERMINADO", "CHOOSE DEFAULT LAUNCHER"),
                cCyan(),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                        OemBridge.promptHomeChooser(MainActivity.this);
                    }
                });

        addDialogButton(box,
                I18n.t("ABRIR APP GARAGE OEM", "OPEN OEM APP GARAGE"),
                cCopper(),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                        OemBridge.openOemAppGarage(MainActivity.this);
                    }
                });

        addDialogButton(box,
                I18n.t("AJUSTES ANDROID", "ANDROID SETTINGS"),
                cLine(),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dlg.dismiss();
                        OemBridge.openAndroidSettings(MainActivity.this);
                    }
                });

        dlg.show();
    }

    private void addDialogButton(LinearLayout parent, String text, int borderCol, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(cText());
        b.setTextSize(12.5f);
        b.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        b.setBackgroundDrawable(makeBox(0xFF0A111A, borderCol, 8, 1));
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 46);
        lp.topMargin = 10;
        parent.addView(b, lp);
    }

    private void pollMediaMini() {
        if (mediaPollInFlight || netPool == null || netPool.isShutdown()) return;
        mediaPollInFlight = true;
        netPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String json = httpGet(BASE_URL + "/api/media");
                    JSONObject obj = new JSONObject(json);
                    final boolean playing = obj.optBoolean("playing", false);
                    final String title = obj.optString("title", "");
                    final String artist = obj.optString("artist", "");
                    uiHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            btConnected = true;
                            mediaPlaying = playing;
                            mediaTitle = title;
                            mediaArtist = artist;
                            updateMediaWidget();
                        }
                    });
                } catch (Exception e) {
                    uiHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            btConnected = false;
                            mediaPlaying = false;
                            updateMediaWidget();
                        }
                    });
                } finally {
                    mediaPollInFlight = false;
                }
            }
        });
    }

    private void sendQuickMediaCmd(final String action) {
        if (netPool == null || netPool.isShutdown()) return;
        netPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String json = httpGet(BASE_URL + "/api/media/cmd?action=" + action);
                    JSONObject obj = new JSONObject(json);
                    final boolean playing = obj.optBoolean("playing", false);
                    final String title = obj.optString("title", "");
                    final String artist = obj.optString("artist", "");
                    uiHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            btConnected = true;
                            mediaPlaying = playing;
                            mediaTitle = title;
                            mediaArtist = artist;
                            updateMediaWidget();
                        }
                    });
                } catch (Exception ignored) {
                    uiHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            btConnected = false;
                            updateMediaWidget();
                        }
                    });
                }
            }
        });
    }

    private static String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = null;
        InputStream in = null;
        try {
            conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(2000);
            conn.setReadTimeout(3000);
            conn.setUseCaches(false);
            conn.setRequestProperty("Connection", "close");
            if (conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) {
                throw new Exception("HTTP " + conn.getResponseCode());
            }
            in = conn.getInputStream();
            ByteArrayOutputStream bos = new ByteArrayOutputStream(1024);
            byte[] buf = new byte[512];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return new String(bos.toByteArray(), "UTF-8");
        } finally {
            if (in != null) try { in.close(); } catch (Exception ignored) {}
            if (conn != null) try { conn.disconnect(); } catch (Exception ignored) {}
        }
    }

    private void registerCanSensors() {
        if (sensorManager == null) return;
        List<Sensor> all = null;
        try { all = sensorManager.getSensorList(Sensor.TYPE_ALL); } catch (Exception ignored) {}
        for (int t : CAN_TYPES) {
            try {
                Sensor s = sensorManager.getDefaultSensor(t);
                if (s == null && all != null) {
                    for (int i = 0; i < all.size(); i++) {
                        Sensor cand = all.get(i);
                        if (cand != null && cand.getType() == t) {
                            s = cand;
                            break;
                        }
                    }
                }
                if (s != null) {
                    sensorManager.registerListener(this, s, SensorManager.SENSOR_DELAY_NORMAL);
                }
            } catch (Exception ignored) {}
        }
    }

    private void registerPkgReceiver() {
        if (pkgReceiverRegistered) return;
        try {
            IntentFilter f1 = new IntentFilter();
            f1.addAction(Intent.ACTION_PACKAGE_ADDED);
            f1.addAction(Intent.ACTION_PACKAGE_REMOVED);
            f1.addAction(Intent.ACTION_PACKAGE_REPLACED);
            f1.addDataScheme("package");
            registerReceiver(pkgReceiver, f1);

            IntentFilter f2 = new IntentFilter("com.ygomi.action.PACKAGE_INSTALLED");
            registerReceiver(pkgReceiver, f2);
            pkgReceiverRegistered = true;
        } catch (Exception ignored) {}
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.sensor == null || event.values == null || event.values.length == 0) return;
        int t = event.sensor.getType();
        float v = event.values[0];
        switch (t) {
            case TYPE_COOLANT:  coolantC = v; hasCoolant = true; break;
            case TYPE_SPEED:    speedKmh = Math.max(0f, v); hasSpeed = true; break;
            case TYPE_DTE:      dteKm = v; hasDte = true; break;
            case TYPE_GEAR:     gearRaw = Math.round(v); hasGear = true; break;
            case TYPE_ILLUMI:
                boolean nd = Math.abs(v) >= 0.5f;
                if (nd != nightDim) {
                    nightDim = nd;
                    applyTheme();
                    renderGrid();
                }
                break;
            case TYPE_LOW_TIRE: lowTireMask = Math.round(v); break;
            case TYPE_TPMS_FL:  tpmsFl = v; break;
            case TYPE_TPMS_FR:  tpmsFr = v; break;
            case TYPE_TPMS_RL:  tpmsRl = v; break;
            case TYPE_TPMS_RR:  tpmsRr = v; break;
            case TYPE_FUEL_LOW: fuelLow = Math.abs(v) >= 0.5f; hasFuelLow = true; break;
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    private float getMinTpmsPsi() {
        float min = 999f;
        if (tpmsFl > 0f && tpmsFl < min) min = tpmsFl;
        if (tpmsFr > 0f && tpmsFr < min) min = tpmsFr;
        if (tpmsRl > 0f && tpmsRl < min) min = tpmsRl;
        if (tpmsRr > 0f && tpmsRr < min) min = tpmsRr;
        return min < 900f ? min : -1f;
    }

    private static String formatGear(int g) {
        switch (g) {
            case 1: return "P";
            case 2: return "R";
            case 3: return "N";
            case 4: return "D";
            case 5: return "S";
            case 6: return "L";
            default: return (g >= 16 && g <= 22) ? ("M" + (g - 15)) : String.valueOf(g);
        }
    }

    private static GradientDrawable makeBox(int fill, int stroke, int radius, int strokeW) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(radius);
        d.setStroke(strokeW, stroke);
        return d;
    }
}
